package me.whynbnb.dudu.service.terminal

import android.app.Application
import android.content.ClipData
import android.content.ClipboardManager
import me.whynbnb.dudu.data.db.AppDatabase
import me.whynbnb.dudu.data.repository.HostRepository
import me.whynbnb.dudu.data.repository.ClipboardHistoryRepository
import me.whynbnb.dudu.data.repository.SettingsRepository
import me.whynbnb.dudu.service.clipboard.ClipboardAutoClear
import me.whynbnb.dudu.data.repository.SshKeyRepository
import me.whynbnb.dudu.model.HostProfile
import me.whynbnb.dudu.model.MultiplexerType
import me.whynbnb.dudu.model.Transport
import me.whynbnb.dudu.model.authPublicKeyOpenSsh
import me.whynbnb.dudu.plugin.PluginManager
import me.whynbnb.dudu.plugin.api.BrowserGroup
import me.whynbnb.dudu.plugin.api.HostBrowserState
import me.whynbnb.dudu.plugin.api.ProgramState
import me.whynbnb.dudu.plugin.api.ProgramStatus
import me.whynbnb.dudu.plugin.api.RemoteMultiplexerSession
import me.whynbnb.dudu.service.ssh.HostKeyStore
import me.whynbnb.dudu.service.ssh.NativeSshService
import me.whynbnb.dudu.service.ssh.SshJumpHost
import me.whynbnb.dudu.service.ssh.TailscaleStatusChecker
import me.whynbnb.dudu.service.tailnet.TailnetManager
import java.io.File
import java.util.UUID
import kotlinx.coroutines.CompletableDeferred

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull

@OptIn(ExperimentalCoroutinesApi::class)
class TerminalSessionRepository private constructor(application: Application) {
    private sealed interface PreflightAttempt<out T> {
        data class Completed<T>(val value: T) : PreflightAttempt<T>

        data class HostKeyVerificationRequired(
            val verification: PreflightHostKeyVerification,
        ) : PreflightAttempt<Nothing>
    }

    private data class PreflightHostKeyVerification(
        val prompt: HostKeyPrompt,
        val keyBytes: ByteArray,
    )

    private val appContext = application.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val hostKeyStore =
        HostKeyStore(appContext.getSharedPreferences(HostKeyStore.PREFS_NAME, Application.MODE_PRIVATE))
    private val tailscaleStatusChecker = TailscaleStatusChecker(appContext)
    private val clipboard = appContext.getSystemService(ClipboardManager::class.java)
    private val settingsRepository = SettingsRepository.getInstance(appContext)
    private val clipboardHistoryRepository = ClipboardHistoryRepository.getInstance(appContext)
    private val tailnet = TailnetManager.getInstance(appContext)
    private val plugins = PluginManager.getInstance(appContext)
    private val hostRepository = HostRepository(AppDatabase.getInstance(appContext).hostProfileDao())
    private val sshKeyRepository = SshKeyRepository(AppDatabase.getInstance(appContext).sshKeyDao())
    private val hostEnvironment = me.whynbnb.dudu.service.ssh.HostEnvironmentPreferences(appContext)
    private val restoreDone = CompletableDeferred<Unit>()
    private val portForwards =
        PortForwardManager(
            scope = scope,
            hostKeyStore = hostKeyStore,
            loadForwards = { hostId -> hostRepository.getById(hostId)?.portForwards.orEmpty() },
            newService = { NativeSshService(hostKeyPolicy = it, dialer = tailnet.network) },
        )
    val portForwardStatus: StateFlow<Map<Long, PortForwardStatus>> = portForwards.status

    private fun publishTerminalClipboard(tabId: String, text: String) {
        if (!canPublishTerminalClipboard(tabId)) return
        ClipboardAutoClear.setPrimaryClip(appContext, "terminal clipboard", text)
        clipboardHistoryRepository.record(text)
    }

    private fun canPublishTerminalClipboard(tabId: String): Boolean {
        if (!settingsRepository.remoteClipboardWriteEnabled.value) return false
        return attachedClients > 0 && _activeTabId.value == tabId
    }

    private val _tabs = MutableStateFlow<List<TabSession>>(emptyList())
    val tabs: StateFlow<List<TabSession>> = _tabs.asStateFlow()

    private val _activeTabId = MutableStateFlow<String?>(null)
    val activeTabId: StateFlow<String?> = _activeTabId.asStateFlow()

    private val _tabToShow = MutableStateFlow<TabSession?>(null)
    val tabToShow: StateFlow<TabSession?> = _tabToShow.asStateFlow()

    private val _recordingTabIds = MutableStateFlow<Set<String>>(emptySet())
    val recordingTabIds: StateFlow<Set<String>> = _recordingTabIds.asStateFlow()

    val activeTab: StateFlow<TabSession?> =
        combine(_tabs, _activeTabId) { tabs, id -> tabs.firstOrNull { it.id == id } }
            .stateIn(scope, SharingStarted.Eagerly, null)

    val sessionState: StateFlow<SessionState> =
        activeTab
            .flatMapLatest { tab -> tab?.sessionState ?: flowOf(SessionState()) }
            .stateIn(scope, SharingStarted.Eagerly, SessionState())

    private val _preflightHostKeyPrompt = MutableStateFlow<HostKeyPrompt?>(null)
    private val preflightMutex = Mutex()
    private var preflightEngine: TerminalSessionEngine? = null
    @Volatile private var preflightHostKeyDecision: CompletableDeferred<Boolean>? = null
    @Volatile private var preflightGeneration = 0L

    private val activeHostKeyPrompt: StateFlow<HostKeyPrompt?> =
        activeTab
            .flatMapLatest { tab -> tab?.hostKeyPrompt ?: flowOf(null) }
            .stateIn(scope, SharingStarted.Eagerly, null)

    val hostKeyPrompt: StateFlow<HostKeyPrompt?> =
        combine(_preflightHostKeyPrompt, activeHostKeyPrompt) { preflight, active -> preflight ?: active }
            .stateIn(scope, SharingStarted.Eagerly, null)

    val connectedHostIds: StateFlow<Set<Long>> =
        _tabs
            .flatMapLatest { tabs ->
                if (tabs.isEmpty()) {
                    flowOf(emptyList())
                } else {
                    combine(tabs.map { tab -> tab.statusUpdates().map { status -> tab to status } }) {
                        it.toList()
                    }
                }
            }
            .map { pairs ->
                pairs
                    .asSequence()
                    .filter { (_, status) -> status.isAlive() }
                    .mapNotNull { (tab, _) -> tab.spec.hostId }
                    .toSet()
            }
            .stateIn(scope, SharingStarted.Eagerly, emptySet())

    private var attachedClients = 0
    private var foregroundServiceRunning = false
    private var foregroundNotificationLabel: String? = null
    private var browserWatch: Pair<Long, Job>? = null
    private var mirroredGroup: MirrorKey? = null
    private val programStatusNotifier = ProgramStatusNotifier(appContext)
    private val programStates = mutableMapOf<String, Pair<String, ProgramState>?>()
    private val desktopNotificationStates = mutableMapOf<String, Long?>()
    private val _agentAttention = MutableStateFlow<List<AgentAttentionItem>>(emptyList())
    val agentAttention: StateFlow<List<AgentAttentionItem>> = _agentAttention.asStateFlow()
    private val _broadcastEnabled = MutableStateFlow(false)
    val broadcastEnabled: StateFlow<Boolean> = _broadcastEnabled.asStateFlow()
    private var visible = false

    private val forwardingSpecs: Flow<Map<Long, TabSpec>> =
        _tabs
            .flatMapLatest { tabs ->
                if (tabs.isEmpty()) {
                    flowOf(emptyList())
                } else {
                    combine(tabs.map { tab -> tab.statusUpdates().map { status -> tab to status } }) {
                        it.toList()
                    }
                }
            }
            .map(::forwardingSpecsFor)

    init {
        scope.launch { restoreTabsFromDisk() }
        scope.launch {
            combine(_tabs, _activeTabId) { tabs, activeId -> tabs to activeId }
                .collect { (tabs, activeId) ->
                    if (!restoreDone.isCompleted) return@collect
                    if (!settingsRepository.restoreTabsEnabled.value) return@collect
                    persistSessionTabs(tabs, activeId)
                }
        }
        scope.launch { activeTab.collect(::followBrowserGroup) }
        scope.launch {
            _activeTabId.collect { id ->
                if (id != null) {
                    programStatusNotifier.cancel(id)
                    programStatusNotifier.cancelDesktop(id)
                }
            }
        }
        scope.launch {
            _tabs
                .flatMapLatest { tabs ->
                    if (tabs.isEmpty()) {
                        flowOf(emptyList())
                    } else {
                        combine(tabs.map { tab -> tab.programStatusUpdates().map { status -> tab to status } }) {
                            it.toList()
                        }
                    }
                }
                .collect(::notifyProgramStatus)
        }
        scope.launch {
            _tabs
                .flatMapLatest { tabs ->
                    if (tabs.isEmpty()) {
                        flowOf(emptyList())
                    } else {
                        combine(
                            tabs.map { tab ->
                                tab.desktopNotificationUpdates().map { notification ->
                                    tab to notification
                                }
                            }
                        ) {
                            it.toList()
                        }
                    }
                }
                .collect(::notifyDesktopNotifications)
        }
        scope.launch {
            forwardingSpecs
                .distinctUntilChanged { old, new -> old.keys == new.keys }
                .collect { portForwards.sync(it) }
        }
        scope.launch {
        combine(_tabs, _activeTabId) { tabs, _ -> tabs }
            .flatMapLatest { tabs ->
                if (tabs.isEmpty()) {
                    flowOf(emptyList())
                } else {
                    combine(tabs.map { tab -> tab.statusUpdates() }) { it.toList() }
                }
            }
            .collect { statuses ->
                val anyAlive = statuses.any { it.isAlive() }
                val label = if (anyAlive) currentNotificationLabel() else null
                if (anyAlive && (!foregroundServiceRunning || foregroundNotificationLabel != label)) {
                    SessionForegroundService.start(appContext, label ?: "Active session")
                    foregroundServiceRunning = true
                    foregroundNotificationLabel = label
                } else if (!anyAlive && foregroundServiceRunning) {
                    SessionForegroundService.stop(appContext)
                    foregroundServiceRunning = false
                    foregroundNotificationLabel = null
                }
            }
    }
    }

    fun attachClient() {
        attachedClients += 1
        _activeTabId.value?.let { id ->
            programStatusNotifier.cancel(id)
            programStatusNotifier.cancelDesktop(id)
        }
    }

    fun setVisible(isVisible: Boolean) {
        visible = isVisible
        if (isVisible && attachedClients > 0) {
            _activeTabId.value?.let { id ->
                programStatusNotifier.cancel(id)
                programStatusNotifier.cancelDesktop(id)
            }
        }
    }

    fun showTab(id: String) {
        val tab = _tabs.value.firstOrNull { it.id == id } ?: return
        selectTab(id)
        _tabToShow.value = tab
    }

    fun tabShown() {
        _tabToShow.value = null
    }

    fun detachClient() {
        attachedClients = (attachedClients - 1).coerceAtLeast(0)
    }

    // Session state changes on every frame of terminal output; these watchers only
    // care whether a tab is alive, so follow its status alone.
    private fun TabSession.statusUpdates(): Flow<SessionStatus> = sessionState.map { it.status }.distinctUntilChanged()

    private fun TabSession.programStatusUpdates(): Flow<ProgramStatus?> =
        programStatus.distinctUntilChanged { old, new -> old?.identity() == new?.identity() }

    private fun ProgramStatus.identity(): Pair<String, ProgramState> = id to state

    private fun TabSession.desktopNotificationUpdates(): Flow<DesktopNotification?> =
        sessionState
            .map { it.desktopNotification }
            .distinctUntilChanged { old, new -> old?.id == new?.id }

    private fun notifyDesktopNotifications(
        tabs: List<Pair<TabSession, DesktopNotification?>>
    ) {
        val open = tabs.map { it.first.id }.toSet()
        (desktopNotificationStates.keys - open).forEach { id ->
            desktopNotificationStates.remove(id)
            programStatusNotifier.cancelDesktop(id)
        }
        for ((tab, notification) in tabs) {
            val previous = desktopNotificationStates.put(tab.id, notification?.id)
            if (previous == notification?.id) continue
            if (notification == null) {
                programStatusNotifier.cancelDesktop(tab.id)
                continue
            }
            if (visible && attachedClients > 0 && _activeTabId.value == tab.id) continue
            programStatusNotifier.notifyDesktop(
                tab.id,
                tab.notificationTitle(),
                notification.title,
                notification.body,
            )
        }
    }

    private fun notifyProgramStatus(tabs: List<Pair<TabSession, ProgramStatus?>>) {
        val open = tabs.map { it.first.id }.toSet()
        (programStates.keys - open).forEach { id ->
            programStates.remove(id)
            programStatusNotifier.cancel(id)
        }
        _agentAttention.value =
            tabs.mapNotNull { (tab, status) ->
                    if (status == null || status.state == ProgramState.Idle) null
                    else
                        AgentAttentionItem(
                            tabId = tab.id,
                            label = tab.notificationTitle(),
                            hostLabel = tab.spec.tabLabel,
                            status = status,
                        )
                }
                .sortedWith(
                    compareByDescending<AgentAttentionItem> { it.status.state.urgency }
                        .thenBy { it.label.lowercase() }
                )
        for ((tab, status) in tabs) {
            val previous = programStates.put(tab.id, status?.identity())
            if (status?.identity() == previous) continue
            if (status == null || status.state == ProgramState.Working || status.state == ProgramState.Idle) {
                programStatusNotifier.cancel(tab.id)
                continue
            }
            if (visible && attachedClients > 0 && _activeTabId.value == tab.id) continue
            programStatusNotifier.notify(tab.id, tab.notificationTitle(), status)
        }
    }

    private fun TabSession.notificationTitle(): String {
        val host = spec.tabLabel
        val pane = titleOverride.value?.takeIf { it.isNotBlank() && it != host } ?: return host
        return "$pane · $host"
    }

    private fun SessionStatus.isAlive(): Boolean =
        this == SessionStatus.Connecting || this == SessionStatus.Connected || this == SessionStatus.Reconnecting

    private fun currentNotificationLabel(): String {
        val tabs = _tabs.value
        if (tabs.isEmpty()) return "Active session"
        val active = tabs.firstOrNull { it.id == _activeTabId.value } ?: tabs.first()
        if (tabs.size == 1) return active.spec.notificationLabel
        return "${tabs.size} sessions  ·  ${active.spec.notificationLabel}"
    }

    fun tabsForHost(hostId: Long?): List<TabSession> =
        _tabs.value.filter { it.spec.hostId == hostId }

    fun openMultiplexerSessionNamesForHost(
        hostId: Long?,
        multiplexer: MultiplexerType,
    ): List<String> = tabsForHost(hostId)
        .filter { it.spec.multiplexer == multiplexer }
        .mapNotNull { it.spec.multiplexerSessionName }

    suspend fun resolveMultiplexerSessionName(
        spec: TabSpec,
        reuseDetachedDuduSession: Boolean = false,
    ): String = withPreflightEngine { engine ->
        engine.resolveMultiplexerSessionName(
            spec = spec,
            localSessionNames = openMultiplexerSessionNamesForHost(
                hostId = spec.hostId,
                multiplexer = spec.multiplexer ?: MultiplexerType.Default,
            ),
            reuseDetachedDuduSession = reuseDetachedDuduSession,
        )
    }

    suspend fun listMultiplexerSessions(spec: TabSpec): List<RemoteMultiplexerSession> =
        withPreflightEngine { engine -> engine.listMultiplexerSessions(spec) }

    private suspend fun <T> withPreflightEngine(block: suspend (TerminalSessionEngine) -> T): T {
        val generation = preflightGeneration
        return preflightMutex.withLock { runPreflightWithHostKeyRetries(generation, block) }
    }

    private suspend fun <T> runPreflightWithHostKeyRetries(
        generation: Long,
        block: suspend (TerminalSessionEngine) -> T,
    ): T {
        while (true) {
            when (val attempt = runPreflightAttempt(block)) {
                is PreflightAttempt.Completed -> return attempt.value
                is PreflightAttempt.HostKeyVerificationRequired -> {
                    if (!awaitPreflightHostKeyDecision(generation, attempt.verification)) {
                        throw IllegalStateException("Host key rejected")
                    }
                    ensurePreflightCurrent(generation)
                    val prompt = attempt.verification.prompt
                    hostKeyStore.saveKey(
                        prompt.host,
                        prompt.port,
                        prompt.algorithm,
                        attempt.verification.keyBytes,
                    )
                }
            }
        }
    }

    private fun ensurePreflightCurrent(generation: Long) {
        check(preflightGeneration == generation) { "Disconnected while preparing the connection" }
    }

    private suspend fun <T> runPreflightAttempt(
        block: suspend (TerminalSessionEngine) -> T,
    ): PreflightAttempt<T> {
        var verification: PreflightHostKeyVerification? = null
        val engine =
            TerminalSessionEngine(
                {},
                scope,
                newLocalShellService(),
                hostKeyStore,
                tailscaleStatusChecker,
                plugins.multiplexers,
                plugins.transports,
                tailnet.network,
                onHostKeyVerificationRequired = { prompt, keyBytes ->
                    verification = PreflightHostKeyVerification(prompt, keyBytes)
                },
                scrollbackLines = { settingsRepository.terminalScrollbackLines.value },
            )
        preflightEngine = engine
        return try {
            PreflightAttempt.Completed(block(engine))
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            verification?.let { PreflightAttempt.HostKeyVerificationRequired(it) } ?: throw error
        } finally {
            // A preflight key check must not retain a live libssh2 session while the
            // user is deciding whether to trust the key.
            if (preflightEngine === engine) {
                preflightEngine = null
            }
            engine.dispose()
        }
    }

    private suspend fun awaitPreflightHostKeyDecision(
        generation: Long,
        verification: PreflightHostKeyVerification,
    ): Boolean {
        val decision = CompletableDeferred<Boolean>()
        preflightHostKeyDecision = decision
        return try {
            ensurePreflightCurrent(generation)
            _preflightHostKeyPrompt.value = verification.prompt
            decision.await()
        } finally {
            if (preflightHostKeyDecision === decision) {
                preflightHostKeyDecision = null
            }
            _preflightHostKeyPrompt.value = null
        }
    }

    suspend fun awaitTabsRestored() {
        restoreDone.await()
    }

    private fun createEngine(tabId: String): TerminalSessionEngine =
        TerminalSessionEngine(
            { text -> publishTerminalClipboard(tabId, text) },
            scope,
            newLocalShellService(),
            hostKeyStore,
            tailscaleStatusChecker,
            plugins.multiplexers,
            plugins.transports,
            tailnet.network,
            autoReconnectEnabled = { settingsRepository.autoReconnectEnabled.value },
            scrollbackLines = { settingsRepository.terminalScrollbackLines.value },
            ipv4Only = { settingsRepository.ipv4Only.value },
            reconnectMaxAttempts = { settingsRepository.reconnectMaxAttempts.value },
            keepaliveSeconds = { settingsRepository.sshKeepaliveSeconds.value },
        )

    private fun persistSessionTabs(tabs: List<TabSession>, activeId: String?) {
        val snapshot =
            SavedSessionSnapshot(
                activeId = activeId,
                tabs = tabs.map(TabSessionPersistence::descriptorOf),
            )
        TabSessionPersistence.save(appContext, snapshot)
    }

    private suspend fun resolveJumpHostFor(host: HostProfile): SshJumpHost? {
        val chain = mutableListOf<HostProfile>()
        val visited = mutableSetOf(host.id)
        var nextId = host.jumpHostId
        while (nextId != null && visited.add(nextId) && chain.size < 8) {
            val jump = hostRepository.getById(nextId) ?: break
            chain.add(jump)
            nextId = jump.jumpHostId
        }
        if (chain.isEmpty()) return null
        var resolved: SshJumpHost? = null
        for (profile in chain.asReversed()) {
            val key = profile.keyId?.let { sshKeyRepository.getById(it) }
            resolved = SshJumpHost.fromHostProfile(profile, key, resolved)
        }
        return resolved
    }

    private suspend fun buildRestoredSpec(original: SavedTabDescriptor): TabSpec? {
        val saved = TabSessionPersistence.migrateForRestore(original)
        val transport =
            Transport.entries.find { it.name == saved.transport } ?: return null
        if (transport == Transport.LocalShell) {
            return TabSpec(displayName = saved.displayName, transport = Transport.LocalShell)
        }
        val hostId = saved.hostId ?: return null
        val host = hostRepository.getById(hostId) ?: return null
        val key = host.keyId?.let { sshKeyRepository.getById(it) }
        val base =
            TabSpec.fromHostProfile(
                host = host,
                multiplexers = plugins.multiplexers,
                publicKeyOpenSsh = key?.authPublicKeyOpenSsh().orEmpty(),
                privateKeyPem = key?.privateKeyPem.orEmpty(),
                keyPassphrase = host.keyPassphrase,
                jumpHost = resolveJumpHostFor(host),
            )
        val savedMux = saved.multiplexer?.let(MultiplexerType::fromPersistedValue)
        val multiplexer =
            savedMux?.takeIf { base.transport.hostsMultiplexer && plugins.multiplexers[it.id] != null }
                ?: base.multiplexer
        val transportTarget =
            saved.transportTarget?.let {
                TransportTarget(it, saved.transportTargetCreates)
            }
        return base.copy(
            multiplexer = multiplexer,
            multiplexerSessionName = saved.multiplexerSessionName,
            multiplexerCreateIfMissing = saved.multiplexerCreateIfMissing,
            multiplexerSessionAuto = saved.multiplexerSessionAuto ?: false,
            multiplexerNewOnOpen =
                settingsRepository.multiplexerOpenModeForHost(host.id) ==
                    me.whynbnb.dudu.model.MultiplexerOpenMode.New,
            transportTarget = transportTarget,
            postConnectCommand =
                hostEnvironment.commandFor(host.id, host.postConnectCommand),
        )
    }

    private suspend fun restoreTabsFromDisk() {
        try {
            if (!settingsRepository.restoreTabsEnabled.value) {
                TabSessionPersistence.clear(appContext)
                return
            }
            val snapshot = TabSessionPersistence.load(appContext)
            if (snapshot.tabs.isEmpty()) return
            val restored = mutableListOf<TabSession>()
            val usedIds = mutableSetOf<String>()
            var restoredActiveId: String? = null
            snapshot.tabs.forEach { saved ->
                val spec = buildRestoredSpec(saved) ?: return@forEach
                val id =
                    saved.id.takeIf { it.isNotBlank() && usedIds.add(it) }
                        ?: UUID.randomUUID().toString().also(usedIds::add)
                val tab = TabSession(id, spec, createEngine(id))
                tab.customTitle.value = saved.customTitle?.takeIf { it.isNotBlank() }
                tab.colorTag.value =
                    saved.colorTag?.let { name -> TabColorTag.entries.firstOrNull { it.name == name } }
                tab.pinned.value = saved.pinned
                restored.add(tab)
                if (saved.id == snapshot.activeId) restoredActiveId = id
            }
            if (restored.isNotEmpty()) {
                val ordered = restored.filter { it.pinned.value } + restored.filterNot { it.pinned.value }
                _tabs.value = ordered
                _activeTabId.value = restoredActiveId ?: ordered.last().id
            }
        } finally {
            restoreDone.complete(Unit)
            if (settingsRepository.restoreTabsEnabled.value) {
                persistSessionTabs(_tabs.value, _activeTabId.value)
            }
        }
    }

    fun openTab(spec: TabSpec, select: Boolean = true, connect: Boolean = true): TabSession {
        val id = UUID.randomUUID().toString()
        val engine = createEngine(id)
        val tab = TabSession(id, spec, engine)
        _tabs.value = _tabs.value + tab
        if (select) {
            activate(_activeTabId.value, next = tab)
            _activeTabId.value = id
        }
        if (connect) reconnectTab(tab)
        return tab
    }

    fun setTabCustomTitle(tabId: String, title: String?) {
        val tab = _tabs.value.firstOrNull { it.id == tabId } ?: return
        tab.customTitle.value = title?.trim()?.takeIf { it.isNotEmpty() }
        persistSessionTabs(_tabs.value, _activeTabId.value)
    }

    fun setTabColorTag(tabId: String, tag: TabColorTag?) {
        val tab = _tabs.value.firstOrNull { it.id == tabId } ?: return
        tab.colorTag.value = tag
        persistSessionTabs(_tabs.value, _activeTabId.value)
    }

    fun setTabPinned(tabId: String, pinned: Boolean) {
        val tab = _tabs.value.firstOrNull { it.id == tabId } ?: return
        tab.pinned.value = pinned
        val current = _tabs.value
        val reordered = current.filter { it.pinned.value } + current.filterNot { it.pinned.value }
        if (reordered.map { it.id } != current.map { it.id }) {
            _tabs.value = reordered
        }
        persistSessionTabs(_tabs.value, _activeTabId.value)
    }

    /** Selects a tab; returns true when an active-only transport was reconnected as part of selection. */
    fun selectTab(id: String): Boolean {
        val tab = _tabs.value.firstOrNull { it.id == id } ?: return false
        if (_activeTabId.value == id) return false
        activate(_activeTabId.value, next = tab)
        _activeTabId.value = id
        return reconnectIfReleased(tab)
    }

    private fun reconnectIfReleased(tab: TabSession): Boolean {
        if (tab.connectsOnlyWhileActive() && tab.sessionState.value.status == SessionStatus.Disconnected) {
            reconnectTab(tab)
            return true
        }
        return false
    }

    fun leaveHost(hostId: Long) {
        val tabs = tabsForHost(hostId)
        if (tabs.none { it.followsBrowserGroup() }) return
        closeTabs(tabs.mapTo(HashSet()) { it.id })
    }

    fun duplicateSpec(tab: TabSession): TabSpec {
        val provider = plugins.transports[tab.spec.transportId] ?: return tab.spec
        val target = provider.duplicateTarget(tab.engine.attachedTarget.value)
        return tab.spec.copy(transportTarget = target?.let { TransportTarget(it, creates = true) })
    }

    private fun arrangeHostTabs(hostId: Long, orderedIds: List<String>) {
        val current = _tabs.value
        val rank = orderedIds.withIndex().associate { it.value to it.index }
        val hostTabs = current.filter { it.spec.hostId == hostId }.sortedBy { rank[it.id] ?: Int.MAX_VALUE }
        if (hostTabs.map { it.id } == current.filter { it.spec.hostId == hostId }.map { it.id }) return
        val queue = ArrayDeque(hostTabs)
        _tabs.value = current.map { if (it.spec.hostId == hostId) queue.removeFirst() else it }
    }

    /**
     * Makes [next] the tab on screen. For transports that connect only while active,
     * the tabs on either side of it stay connected too, like the official Rex client,
     * so swiping to a neighbour shows it at once; tabs further away are released.
     * Only the active tab claims its terminal (see TransportConnection.setActive).
     */
    private fun activate(previousId: String?, next: TabSession) {
        _tabs.value.firstOrNull { it.id == previousId && it !== next }?.engine?.setActive(false)
        next.fitCanvas()
        next.engine.setActive(true)
        warmNeighbours(next)
    }

    private fun warmNeighbours(next: TabSession) {
        if (!next.connectsOnlyWhileActive()) return
        val hostTabs = tabsForHost(next.spec.hostId).filter { it.connectsOnlyWhileActive() }
        val index = hostTabs.indexOf(next)
        val warm = hostTabs.subList(maxOf(0, index - WARM_NEIGHBOURS), minOf(hostTabs.size, index + WARM_NEIGHBOURS + 1)).toSet()
        for (tab in hostTabs) {
            when {
                tab === next -> Unit
                tab in warm ->
                    if (tab.sessionState.value.status == SessionStatus.Disconnected) {
                        tab.fitCanvas()
                        reconnectIfReleased(tab)
                    }
                // A tab without a target would reopen a different pane, so it is never released.
                tab.target != null && tab.sessionState.value.status != SessionStatus.Disconnected -> tab.engine.disconnect()
            }
        }
    }

    private fun TabSession.connectsOnlyWhileActive(): Boolean =
        plugins.transports[spec.transportId]?.behavior?.activeTabOnly == true

    private fun TabSession.followsBrowserGroup(): Boolean =
        plugins.transports[spec.transportId]?.behavior?.tabsFollowBrowserGroup == true

    private fun followBrowserGroup(tab: TabSession?) {
        val hostId = tab?.spec?.hostId ?: return
        if (!tab.followsBrowserGroup()) return
        val factory = plugins.transports[tab.spec.transportId]?.hostBrowser ?: return
        if (browserWatch?.first == hostId && browserWatch?.second?.isActive == true) return
        browserWatch?.second?.cancel()
        val job =
            scope.launch {
                val browser = runCatching { factory.open(tab.spec.host) }.getOrNull() ?: return@launch
                try {
                    launch { runCatching { browser.start() } }
                    val watcher = coroutineContext[Job]
                    launch {
                        _tabs.first { tabs -> tabs.none { it.spec.hostId == hostId } }
                        watcher?.cancel()
                    }
                    val activeTarget =
                        activeTab.flatMapLatest { active ->
                            if (active?.spec?.hostId == hostId) active.engine.attachedTarget else flowOf(null)
                        }
                    combine(browser.state, activeTarget) { state, target -> state to target }
                        .collect { (state, target) ->
                            if (state !is HostBrowserState.Ready || target == null) return@collect
                            state.groups.firstOrNull { group -> group.items.any { it.target == target } }
                                ?.let { mirrorBrowserGroup(hostId, it) }
                        }
                } finally {
                    browser.close()
                }
            }
        browserWatch = hostId to job
    }

    private fun mirrorBrowserGroup(hostId: Long, group: BrowserGroup) {
        val hostTabs = tabsForHost(hostId)
        if (mirroredGroup == mirrorKey(hostId, group, hostTabs)) {
            val byTarget = hostTabs.associateBy { it.target }
            for (item in group.items) {
                val tab = byTarget[item.target] ?: continue
                tab.titleOverride.value = item.title
                tab.showHostStatus(item.status)
            }
            return
        }
        val template = hostTabs.firstOrNull()?.spec ?: return
        val activeId = _activeTabId.value
        val itemTargets = group.items.mapTo(HashSet()) { it.target }
        closeTabs(
            hostTabs
                .filter { tab -> tab.id != activeId && tab.target.let { it != null && it !in itemTargets } }
                .mapTo(HashSet()) { it.id },
        )
        val opening =
            hostTabs.any { tab ->
                tab.target == null &&
                    tab.sessionState.value.status.let { it == SessionStatus.Connecting || it == SessionStatus.Reconnecting }
            }
        val byTarget = hostTabs.filter { it.target != null }.associateBy { it.target }
        val ordered =
            group.items.mapNotNull { item ->
                val tab =
                    byTarget[item.target]
                        ?: if (opening) {
                            null
                        } else {
                            openTab(template.copy(transportTarget = TransportTarget(item.target)), select = false, connect = false)
                        }
                tab?.titleOverride?.value = item.title
                tab?.showHostStatus(item.status)
                tab
            }
        arrangeHostTabs(hostId, ordered.map { it.id })
        // The mirrored tabs appear after the opened one, so its neighbours exist only now.
        activeTab.value?.takeIf { it.spec.hostId == hostId }?.let(::warmNeighbours)
        mirroredGroup = mirrorKey(hostId, group, tabsForHost(hostId))
    }

    private fun mirrorKey(hostId: Long, group: BrowserGroup, hostTabs: List<TabSession>): MirrorKey =
        MirrorKey(hostId, group.items.map { it.target }, hostTabs.map { it.target })

    private data class MirrorKey(val hostId: Long, val itemTargets: List<String>, val tabTargets: List<String?>)

    fun startTranscript(tabId: String, file: File): Boolean {
        val tab = _tabs.value.firstOrNull { it.id == tabId } ?: return false
        val ok = tab.engine.startTranscript(file)
        if (ok) _recordingTabIds.value = _recordingTabIds.value + tabId
        return ok
    }

    fun stopTranscript(tabId: String): File? {
        val tab = _tabs.value.firstOrNull { it.id == tabId }
        _recordingTabIds.value = _recordingTabIds.value - tabId
        return tab?.engine?.stopTranscript()
    }

    fun closeTab(id: String) = closeTabs(setOf(id))

    private fun closeTabs(ids: Set<String>) {
        val closing = _tabs.value.filter { it.id in ids }
        if (closing.isEmpty()) return
        val remaining = _tabs.value.filterNot { it.id in ids }
        _tabs.value = remaining
        val active = closing.firstOrNull { it.id == _activeTabId.value }
        if (active != null) {
            val next = remaining.firstOrNull { it.spec.hostId == active.spec.hostId } ?: remaining.firstOrNull()
            next?.let { activate(previousId = null, next = it) }
            _activeTabId.value = next?.id
            next?.let(::reconnectIfReleased)
        }
        _recordingTabIds.value = _recordingTabIds.value - ids
        closing.forEach { it.engine.dispose() }
    }

    fun reconnectActive() {
        val tab = activeTab.value ?: return
        reconnectTab(tab)
    }

    fun forceRefreshActive() {
        activeEngine()?.forceRefresh()
    }

    fun switchActiveMultiplexerSession(sessionName: String): Boolean {
        val tab = activeTab.value ?: return false
        val type = tab.spec.multiplexer ?: MultiplexerType.Default
        plugins.multiplexers[type.id] ?: return false
        val updatedSpec = tab.spec.copy(
            multiplexer = type,
            multiplexerSessionName = sessionName,
            multiplexerCreateIfMissing = false,
        )
        tab.spec = updatedSpec
        reconnectTab(tab)
        return true
    }

    fun reconnectTab(tab: TabSession) {
        val spec = tab.spec
        tab.engine.connect(
            host = spec.host,
            port = spec.port,
            username = spec.username,
            password = spec.password,
            authMethod = spec.authMethod,
            publicKeyOpenSsh = spec.publicKeyOpenSsh,
            privateKeyPem = spec.privateKeyPem,
            keyPassphrase = spec.keyPassphrase,
            transport = spec.transport,
            sessionKey = sessionKeyFor(tab),
            postConnectCommand = spec.postConnectCommand,
            multiplexer = spec.multiplexer,
            multiplexerSessionName = spec.multiplexerSessionName,
            multiplexerCreateIfMissing = spec.multiplexerCreateIfMissing,
            jumpHost = spec.jumpHost,
            transportId = spec.transportId,
            transportTarget = spec.transportTarget?.value,
        )
    }

    fun disconnect() {
        preflightGeneration += 1
        preflightHostKeyDecision?.cancel()
        preflightHostKeyDecision = null
        preflightEngine?.dispose()
        preflightEngine = null
        _preflightHostKeyPrompt.value = null
        val tabs = _tabs.value
        _tabs.value = emptyList()
        _activeTabId.value = null
        tabs.forEach { it.engine.dispose() }
    }

    private fun activeEngine(): TerminalSessionEngine? = activeTab.value?.engine

    private fun sessionKeyFor(tab: TabSession): String =
        if (tab.spec.transport == Transport.LocalShell) {
            "local-shell:${tab.id}"
        } else {
            tab.spec.sessionKey
        }

    private fun newLocalShellService(): NativeLocalShellService =
        NativeLocalShellService(appContext.filesDir, appContext.cacheDir)

    private fun activeSftpEngine(): TerminalSessionEngine? =
        activeTab.value?.takeIf { it.spec.transport.supportsSftp }?.engine

    private fun sftpTab(tabId: String): TabSession? =
        _tabs.value.firstOrNull { it.id == tabId && it.spec.transport.supportsSftp }

    private fun sftpEngineForTab(tabId: String): TerminalSessionEngine? = sftpTab(tabId)?.engine

    private suspend fun <T> withSftpSession(
        tabId: String,
        operation: suspend (TerminalSessionEngine) -> T,
    ): T? {
        val tab = sftpTab(tabId) ?: return null
        awaitSessionReady(tab)
        return try {
            operation(tab.engine)
        } catch (err: CancellationException) {
            throw err
        } catch (err: Exception) {
            if (!awaitReconnectAfterFailure(tab)) throw err
            operation(tab.engine)
        }
    }

    private suspend fun awaitSessionReady(tab: TabSession) {
        val settled =
            withTimeoutOrNull(SFTP_RECONNECT_TIMEOUT_MS) {
                tab.sessionState.first {
                    it.status != SessionStatus.Connecting && it.status != SessionStatus.Reconnecting
                }
            } ?: throw IllegalStateException("Timed out waiting for the session to reconnect")
        if (settled.status != SessionStatus.Connected) {
            throw IllegalStateException(
                settled.error?.let { "Session is not connected: $it" } ?: "Session is not connected"
            )
        }
    }

    private suspend fun awaitReconnectAfterFailure(tab: TabSession): Boolean {
        withTimeoutOrNull(SFTP_DROP_DETECTION_MS) {
            tab.sessionState.first { it.status != SessionStatus.Connected }
        } ?: return false
        awaitSessionReady(tab)
        return true
    }

    fun resize(
        cols: Int,
        rows: Int,
        cellWidth: Int,
        cellHeight: Int,
        screenWidth: Int,
        screenHeight: Int,
    ) {
        canvasSize = CanvasSize(cols, rows, cellWidth, cellHeight, screenWidth, screenHeight)
        activeEngine()?.resize(cols, rows, cellWidth, cellHeight, screenWidth, screenHeight)
    }

    private data class CanvasSize(
        val cols: Int,
        val rows: Int,
        val cellWidth: Int,
        val cellHeight: Int,
        val screenWidth: Int,
        val screenHeight: Int,
    )

    // The canvas is shared by all tabs and only reports a change, so a tab that was
    // never on screen (a preloaded neighbour) gets the size from here.
    @Volatile private var canvasSize: CanvasSize? = null

    private fun TabSession.fitCanvas() {
        val size = canvasSize ?: return
        engine.resize(size.cols, size.rows, size.cellWidth, size.cellHeight, size.screenWidth, size.screenHeight)
    }

    fun scroll(delta: Int, x: Float, y: Float) {
        activeEngine()?.scroll(delta, x, y)
    }

    fun onUserInteraction() {
        activeEngine()?.onUserInteraction()
    }

    fun scrollToActive() {
        activeEngine()?.scrollToActive()
    }

    fun setBroadcastEnabled(enabled: Boolean) {
        _broadcastEnabled.value = enabled
    }

    private fun broadcastEngines(): List<TerminalSessionEngine> {
        if (!_broadcastEnabled.value) return emptyList()
        val active = activeTab.value ?: return emptyList()
        if (active.spec.transport == Transport.LocalShell) return emptyList()
        return _tabs.value
            .asSequence()
            .filter {
                it.id != active.id &&
                    it.spec.hostId == active.spec.hostId &&
                    it.spec.transport != Transport.LocalShell
            }
            .map { it.engine }
            .toList()
    }

    fun writeKey(key: Int, codepoint: Int, mods: Int, action: Int, utf8: String? = null) {
        activeEngine()?.writeKey(key, codepoint, mods, action, utf8)
        broadcastEngines().forEach { it.writeKey(key, codepoint, mods, action, utf8) }
    }

    fun writeText(text: String) {
        activeEngine()?.writeText(text)
        broadcastEngines().forEach { it.writeText(text) }
    }

    fun writePaste(text: String) {
        activeEngine()?.writePaste(text)
        broadcastEngines().forEach { it.writePaste(text) }
    }

    /** Sends raw terminal input to a specific tab, e.g. from notification actions. */
    fun writeTextToTab(tabId: String, text: String) {
        val tab = _tabs.value.firstOrNull { it.id == tabId } ?: return
        tab.engine.writeText(text)
    }

    /** Uploads a shared/attached file to the tab's current working directory over SFTP. */
    suspend fun uploadAttachmentToActiveTab(bytes: ByteArray, fileName: String): String? {
        val tabId = _activeTabId.value ?: return null
        return uploadAttachmentToTab(tabId, bytes, fileName)
    }

    suspend fun uploadAttachmentToTab(
        tabId: String,
        bytes: ByteArray,
        fileName: String,
    ): String? {
        val tab = _tabs.value.firstOrNull { it.id == tabId } ?: return null
        if (!tab.spec.transport.supportsSftp) return null
        val rawName = fileName.substringAfterLast('/').ifBlank { "attachment.bin" }
        val safeName =
            rawName
                .filterNot { it.isISOControl() || it == '/' || it == '\\' }
                .ifBlank { "attachment.bin" }
        val pwd =
            tab.sessionState.value.pwd?.takeIf { it.isNotBlank() }
                ?: tab.engine.state.value.pwd?.takeIf { it.isNotBlank() }
                ?: "/"
        val directory =
            if (pwd.startsWith("/")) pwd.trimEnd('/').ifEmpty { "/" }
            else "/" + pwd.trim('/').trimEnd('/')
        val target = if (directory == "/") "/$safeName" else "$directory/$safeName"
        sftpOpenWrite(tabId, target)
        try {
            var offset = 0
            while (offset < bytes.size) {
                val end = minOf(offset + 32768, bytes.size)
                sftpWriteChunk(tabId, bytes.copyOfRange(offset, end))
                offset = end
            }
        } finally {
            runCatching { sftpCloseWrite(tabId) }
        }
        return target
    }

    fun sendFocusEvent(focused: Boolean) {
        activeEngine()?.sendFocusEvent(focused)
    }

    fun sendMouseEvent(
        action: Int,
        button: Int,
        mods: Int,
        x: Float,
        y: Float,
        anyButtonPressed: Boolean,
        trackLastCell: Boolean,
    ) {
        activeEngine()?.sendMouseEvent(action, button, mods, x, y, anyButtonPressed, trackLastCell)
    }

    fun setColorScheme(isDark: Boolean) {
        _tabs.value.forEach { it.engine.setColorScheme(isDark) }
    }

    fun setDefaultColors(fg: IntArray?, bg: IntArray?, cursor: IntArray?, palette: ByteArray?) {
        _tabs.value.forEach { it.engine.setDefaultColors(fg, bg, cursor, palette) }
    }

    fun respondToHostKey(accepted: Boolean) {
        preflightHostKeyDecision?.let { decision ->
            decision.complete(accepted)
            return
        }
        activeEngine()?.respondToHostKey(accepted)
    }

    suspend fun sftpListDirectory(path: String): List<String> =
        activeSftpEngine()?.sftpListDirectory(path) ?: emptyList()

    suspend fun sftpListDirectory(tabId: String, path: String): List<String> =
        withSftpSession(tabId) { it.sftpListDirectory(path) } ?: emptyList()

    suspend fun sftpRealpath(path: String): String = activeSftpEngine()?.sftpRealpath(path) ?: "/"

    suspend fun sftpRealpath(tabId: String, path: String): String =
        withSftpSession(tabId) { it.sftpRealpath(path) } ?: "/"

    suspend fun sftpOpenWrite(path: String) {
        activeSftpEngine()?.sftpOpenWrite(path)
    }

    suspend fun sftpOpenWrite(tabId: String, path: String) {
        withSftpSession(tabId) { it.sftpOpenWrite(path) }
    }

    suspend fun sftpOpenWriteAt(tabId: String, path: String, offset: Long) {
        withSftpSession(tabId) { it.sftpOpenWriteAt(path, offset) }
    }

    suspend fun sftpWriteChunk(data: ByteArray): Int = activeSftpEngine()?.sftpWriteChunk(data) ?: 0

    suspend fun sftpWriteChunk(tabId: String, data: ByteArray): Int =
        sftpEngineForTab(tabId)?.sftpWriteChunk(data) ?: 0

    suspend fun sftpCloseWrite() {
        activeSftpEngine()?.sftpCloseWrite()
    }

    suspend fun sftpCloseWrite(tabId: String) {
        withSftpSession(tabId) { it.sftpCloseWrite() }
    }

    suspend fun sftpOpenRead(tabId: String, path: String) {
        withSftpSession(tabId) { it.sftpOpenRead(path) }
    }

    suspend fun sftpOpenReadAt(tabId: String, path: String, offset: Long) {
        withSftpSession(tabId) { it.sftpOpenReadAt(path, offset) }
    }

    suspend fun sftpReadChunk(tabId: String, maxBytes: Int = 32768): ByteArray =
        withSftpSession(tabId) { it.sftpReadChunk(maxBytes) } ?: ByteArray(0)

    suspend fun sftpCloseRead(tabId: String) {
        withSftpSession(tabId) { it.sftpCloseRead() }
    }

    suspend fun sftpReadFile(tabId: String, path: String, maxBytes: Int): ByteArray =
        withSftpSession(tabId) { it.sftpReadFile(path, maxBytes) } ?: ByteArray(0)

    suspend fun sftpDelete(tabId: String, path: String, isDirectory: Boolean) {
        withSftpSession(tabId) { it.sftpDelete(path, isDirectory) }
    }

    suspend fun sftpRename(tabId: String, oldPath: String, newPath: String) {
        withSftpSession(tabId) { it.sftpRename(oldPath, newPath) }
    }

    suspend fun sftpMkdir(tabId: String, path: String) {
        withSftpSession(tabId) { it.sftpMkdir(path) }
    }

    suspend fun sftpChmod(tabId: String, path: String, mode: Int) {
        withSftpSession(tabId) { it.sftpChmod(path, mode) }
    }

    suspend fun searchText(query: String): IntArray? = activeEngine()?.searchText(query)

    suspend fun scrollViewportToRow(row: Int): Int =
        activeEngine()?.scrollViewportToRow(row) ?: -1

    companion object {
        private const val SFTP_RECONNECT_TIMEOUT_MS = 20_000L
        // Tabs kept connected on each side of the active one for active-only transports.
        private const val WARM_NEIGHBOURS = 1
        private const val SFTP_DROP_DETECTION_MS = 1_000L

        @Volatile private var instance: TerminalSessionRepository? = null

        fun getInstance(application: Application): TerminalSessionRepository {
            return instance
                ?: synchronized(this) {
                    instance
                        ?: TerminalSessionRepository(application).also { created ->
                            instance = created
                        }
                }
        }
    }
}

internal fun forwardingSpecsFor(tabs: List<Pair<TabSession, SessionStatus>>): Map<Long, TabSpec> =
    tabs
        .asSequence()
        .filter { (tab, status) ->
            tab.spec.transport != Transport.LocalShell &&
                (status == SessionStatus.Connected || status == SessionStatus.Reconnecting)
        }
        .mapNotNull { (tab, _) -> tab.spec.hostId?.let { it to tab.spec } }
        .toMap()
