package me.whynbnb.dudu.ui.screens.Terminal

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import me.whynbnb.dudu.R
import me.whynbnb.dudu.data.db.AppDatabase
import me.whynbnb.dudu.data.repository.HostRepository
import me.whynbnb.dudu.data.repository.RecentConnectionRepository
import me.whynbnb.dudu.data.repository.SettingsRepository
import me.whynbnb.dudu.data.repository.SshKeyRepository
import me.whynbnb.dudu.model.HostProfile
import me.whynbnb.dudu.model.MultiplexerOpenMode
import me.whynbnb.dudu.model.MultiplexerType
import me.whynbnb.dudu.model.Transport
import me.whynbnb.dudu.model.authPublicKeyOpenSsh
import me.whynbnb.dudu.plugin.PluginManager
import me.whynbnb.dudu.plugin.api.RemoteMultiplexerSession
import me.whynbnb.dudu.service.ssh.BatchCommandRunner
import me.whynbnb.dudu.service.ssh.HostEnvironmentPreferences
import me.whynbnb.dudu.service.ssh.SshJumpHost
import me.whynbnb.dudu.service.ssh.TailscaleStatusChecker
import me.whynbnb.dudu.service.terminal.HostKeyPrompt
import me.whynbnb.dudu.service.terminal.SessionState
import me.whynbnb.dudu.service.terminal.TabSession
import me.whynbnb.dudu.service.terminal.isClosedConnection
import me.whynbnb.dudu.service.terminal.TabSpec
import me.whynbnb.dudu.service.terminal.TerminalMouseAction
import me.whynbnb.dudu.service.terminal.TerminalMouseButton
import me.whynbnb.dudu.service.terminal.TerminalSessionRepository
import me.whynbnb.dudu.ui.screens.Files.ConnectionTab
import me.whynbnb.dudu.ui.screens.Files.FileBrowserEntry
import me.whynbnb.dudu.ui.screens.Files.FileBrowserUiState
import me.whynbnb.dudu.ui.screens.Files.FileEntryType
import me.whynbnb.dudu.ui.screens.Files.FileSort
import me.whynbnb.dudu.ui.screens.Files.UploadProgress
import me.whynbnb.dudu.ui.terminal.GhosttyKeyAction
import me.whynbnb.dudu.ui.terminal.TerminalSpecialKey
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext

@OptIn(ExperimentalCoroutinesApi::class)
class TerminalViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application
    private val tailscaleStatusChecker = TailscaleStatusChecker(application)
    private val sessionRepository = TerminalSessionRepository.getInstance(application)
    private val database = AppDatabase.getInstance(application)
    private val hostRepository = HostRepository(database.hostProfileDao())
    private val sshKeyRepository = SshKeyRepository(database.sshKeyDao())
    private val hostEnvironment = HostEnvironmentPreferences(application)
    private val settingsRepository = SettingsRepository.getInstance(application)
    private val recentConnections = RecentConnectionRepository.getInstance(application)
    private val plugins = PluginManager.getInstance(application)

    private sealed class PendingMultiplexerAction(open val spec: TabSpec) {
        data class Open(override val spec: TabSpec) : PendingMultiplexerAction(spec)
        data class Reconnect(val tabId: String, override val spec: TabSpec) : PendingMultiplexerAction(spec)
    }

    private val _multiplexerState = MutableStateFlow(MultiplexerUiState())
    val multiplexerState: StateFlow<MultiplexerUiState> = _multiplexerState.asStateFlow()
    private var pendingMultiplexerAction: PendingMultiplexerAction? = null
    private var multiplexerActionGeneration = 0L
    private var multiplexerSessionListGeneration = 0L
    private var multiplexerDuplicateInFlight = false

    private val _tailscaleActive = MutableStateFlow(tailscaleStatusChecker.isActive())
    val tailscaleActive: StateFlow<Boolean> = _tailscaleActive.asStateFlow()

    val tabs: StateFlow<List<TabSession>> = sessionRepository.tabs
    val activeTabId: StateFlow<String?> = sessionRepository.activeTabId
    val activeTab: StateFlow<TabSession?> = sessionRepository.activeTab
    val sessionState: StateFlow<SessionState> = sessionRepository.sessionState
    val agentAttention = sessionRepository.agentAttention
    val broadcastEnabled = sessionRepository.broadcastEnabled

    private val _gitReview = MutableStateFlow(GitReviewState())
    val gitReview: StateFlow<GitReviewState> = _gitReview.asStateFlow()

    /**
     * The session without its terminal snapshot. The snapshot changes on every frame of
     * output and every resize, so screen chrome that reads [sessionState] recomposed the
     * whole terminal screen per frame; only the viewport reads the snapshot itself.
     */
    val sessionChrome: StateFlow<SessionState> =
        sessionState
            .map { it.copy(snapshot = null) }
            .distinctUntilChanged()
            .stateIn(viewModelScope, SharingStarted.Eagerly, sessionState.value.copy(snapshot = null))

    /** Whether the terminal has drawn anything yet, without following each new snapshot. */
    val hasSnapshot: StateFlow<Boolean> =
        sessionState
            .map { it.snapshot != null }
            .distinctUntilChanged()
            .stateIn(viewModelScope, SharingStarted.Eagerly, sessionState.value.snapshot != null)
    val hostKeyPrompt: StateFlow<HostKeyPrompt?> = sessionRepository.hostKeyPrompt
    val recordingTabIds: StateFlow<Set<String>> = sessionRepository.recordingTabIds
    val hosts: StateFlow<List<HostProfile>> =
        hostRepository.observeAll().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val hostsLoaded: StateFlow<Boolean> =
        hosts.map { true }.stateIn(viewModelScope, SharingStarted.Eagerly, false)

    init {
        sessionRepository.attachClient()
    }

    private val _connectionTabByTab = MutableStateFlow<Map<String, ConnectionTab>>(emptyMap())
    private val _fileBrowserStateByTab =
        MutableStateFlow<Map<String, FileBrowserUiState>>(emptyMap())
    private val fileHomeByTab = ConcurrentHashMap<String, String>()
    // One in-flight job per tab for each operation; launching a new one cancels
    // the previous, so stale responses can never overwrite newer state.
    private val fileBrowserRefreshJobs = ConcurrentHashMap<String, Job>()
    private val fileBrowserResolverJobs = ConcurrentHashMap<String, Job>()

    val selectedTab: StateFlow<ConnectionTab> =
        combine(activeTabId, _connectionTabByTab) { id, map ->
                if (id == null) ConnectionTab.Terminal else map[id] ?: ConnectionTab.Terminal
            }
            .stateIn(viewModelScope, SharingStarted.Eagerly, ConnectionTab.Terminal)

    val fileBrowserState: StateFlow<FileBrowserUiState> =
        combine(activeTabId, _fileBrowserStateByTab) { id, map ->
                if (id == null) FileBrowserUiState() else map[id] ?: FileBrowserUiState()
            }
            .stateIn(viewModelScope, SharingStarted.Eagerly, FileBrowserUiState())

    private fun reconnectIfClosed(tab: TabSession) {
        if (!tab.sessionState.value.status.isClosedConnection()) return
        refreshTailscaleStatus()
        if (tab.spec.usesRuntimeMultiplexer) {
            initiateMultiplexerReconnect(tab)
        } else {
            sessionRepository.reconnectTab(tab)
        }
    }

    private fun selectAndResume(tab: TabSession, reconnectSelected: Boolean) {
        if (!reconnectSelected) reconnectIfClosed(tab)
    }

    fun selectTabForHost(hostId: Long?): TabSession? {
        val existing = sessionRepository.tabsForHost(hostId)
        if (existing.isEmpty()) return null
        val activeId = sessionRepository.activeTabId.value
        val target = existing.firstOrNull { it.id == activeId } ?: existing.last()
        val reconnected = sessionRepository.selectTab(target.id)
        selectAndResume(target, reconnected)
        return target
    }

    fun selectTabForTarget(hostId: Long, target: String): TabSession? {
        val existing = sessionRepository.tabsForHost(hostId).firstOrNull { it.target == target } ?: return null
        val reconnected = sessionRepository.selectTab(existing.id)
        selectAndResume(existing, reconnected)
        return existing
    }

    fun selectLocalShellTab(): TabSession? {
        val existing =
            sessionRepository.tabs.value.filter {
                it.spec.hostId == null && it.spec.transport == Transport.LocalShell
            }
        if (existing.isEmpty()) return null
        val activeId = sessionRepository.activeTabId.value
        val target = existing.firstOrNull { it.id == activeId } ?: existing.last()
        val reconnected = sessionRepository.selectTab(target.id)
        selectAndResume(target, reconnected)
        return target
    }

    fun openTab(spec: TabSpec): TabSession {
        refreshTailscaleStatus()
        return sessionRepository.openTab(spec)
    }

    data class PreparedTabOpen(
        val spec: TabSpec,
        val requiresVerification: Boolean,
    )

    suspend fun awaitTabsRestored() {
        sessionRepository.awaitTabsRestored()
    }

    suspend fun prepareTabOpenForHost(hostId: Long): PreparedTabOpen? {
        sessionRepository.awaitTabsRestored()
        val host = hostRepository.getById(hostId) ?: return null
        return prepareTabOpen(host)
    }

    suspend fun prepareTabOpen(host: HostProfile): PreparedTabOpen {
        sessionRepository.awaitTabsRestored()
        recentConnections.record(host.id)
        val key = host.keyId?.let { sshKeyRepository.getById(it) }
        val spec = TabSpec.fromHostProfile(
            host = host,
            multiplexers = plugins.multiplexers,
            publicKeyOpenSsh = key?.authPublicKeyOpenSsh().orEmpty(),
            privateKeyPem = key?.privateKeyPem.orEmpty(),
            keyPassphrase = host.keyPassphrase,
            jumpHost = resolveJumpHost(host),
        ).copy(
            multiplexerNewOnOpen =
                settingsRepository.multiplexerOpenModeForHost(host.id) == MultiplexerOpenMode.New,
            postConnectCommand =
                hostEnvironment.commandFor(host.id, host.postConnectCommand),
        )
        val requiresVerification =
            settingsRepository.requireAuthOnConnect.value || host.requireAuthOnConnect
        return PreparedTabOpen(spec = spec, requiresVerification = requiresVerification)
    }

    private suspend fun resolveJumpHost(host: HostProfile): SshJumpHost? {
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

    fun duplicateActiveTab(): TabSession? {
        val current = sessionRepository.activeTab.value ?: return null
        return duplicate(current)
    }

    fun duplicateTab(tabId: String): TabSession? {
        val tab = sessionRepository.tabs.value.firstOrNull { it.id == tabId } ?: return null
        return duplicate(tab)
    }

    private fun duplicate(tab: TabSession): TabSession? {
        if (tab.spec.usesRuntimeMultiplexer) {
            startMultiplexerDuplicate(tab.spec)
            return null
        }
        return openTab(sessionRepository.duplicateSpec(tab))
    }

    private fun startMultiplexerDuplicate(spec: TabSpec) {
        if (multiplexerDuplicateInFlight) return
        multiplexerDuplicateInFlight = true
        _multiplexerState.value =
            _multiplexerState.value.copy(
                duplicateLoading = true,
                preflightError = null,
            )
        val duplicateSpec = spec.copy(
            multiplexer = spec.multiplexer ?: MultiplexerType.Default,
            multiplexerSessionName = null,
            multiplexerCreateIfMissing = true,
            multiplexerNewOnOpen = true,
        )
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val result = runCatching { sessionRepository.resolveMultiplexerSessionName(duplicateSpec) }
                withContext(Dispatchers.Main) {
                    result.fold(
                        onSuccess = { name ->
                            openTab(
                                duplicateSpec.copy(
                                    multiplexerSessionName = name,
                                    multiplexerSessionAuto = true,
                                )
                            )
                        },
                        onFailure = { error ->
                            _multiplexerState.value = _multiplexerState.value.copy(
                                preflightError =
                                    error.message
                                        ?: app.getString(R.string.terminal_error_create_mux),
                            )
                        },
                    )
                }
            } finally {
                withContext(NonCancellable + Dispatchers.Main) {
                    multiplexerDuplicateInFlight = false
                    _multiplexerState.value = _multiplexerState.value.copy(duplicateLoading = false)
                }
            }
        }
    }

    fun initiateMultiplexerOpen(spec: TabSpec) {
        beginMultiplexerAction(PendingMultiplexerAction.Open(spec))
    }

    private fun initiateMultiplexerReconnect(tab: TabSession) {
        beginMultiplexerAction(PendingMultiplexerAction.Reconnect(tab.id, tab.spec))
    }

    private fun beginMultiplexerAction(action: PendingMultiplexerAction) {
        val preparedAction = when (action) {
            is PendingMultiplexerAction.Open -> action.copy(
                spec = action.spec.copy(multiplexer = action.spec.multiplexer ?: MultiplexerType.Default),
            )
            is PendingMultiplexerAction.Reconnect -> action.copy(
                spec = action.spec.copy(multiplexer = action.spec.multiplexer ?: MultiplexerType.Default),
            )
        }
        if (
            pendingMultiplexerAction == preparedAction &&
                _multiplexerState.value.preflightLoading
        ) {
            // Keep the original generation alive while its host-key prompt is awaiting a decision.
            return
        }
        val actionGeneration = ++multiplexerActionGeneration
        pendingMultiplexerAction = preparedAction
        val spec = preparedAction.spec
        val label = spec.multiplexer?.label ?: MultiplexerType.Default.label
        val reconnectRecovery = preparedAction is PendingMultiplexerAction.Reconnect
        if (spec.transport == Transport.Mosh) {
            _multiplexerState.value = MultiplexerUiState(
                preflightError =
                    app.getString(R.string.terminal_error_mosh_unsupported, label),
                reconnectRecovery = reconnectRecovery,
            )
            return
        }
        if (spec.multiplexer != null && plugins.multiplexers[spec.multiplexer.id] == null) {
            _multiplexerState.value = MultiplexerUiState(
                preflightError =
                    app.getString(
                        R.string.terminal_error_multiplexer_unsupported,
                        spec.multiplexer.label,
                    ),
                reconnectRecovery = reconnectRecovery,
            )
            return
        }
        _multiplexerState.value = MultiplexerUiState(
            preflightLoading = true,
            preflightHostLabel = spec.tabLabel,
            reconnectRecovery = reconnectRecovery,
        )
        viewModelScope.launch(Dispatchers.IO) {
            val result = runCatching {
                sessionRepository.resolveMultiplexerSessionName(
                    spec = spec,
                    reuseDetachedDuduSession =
                        (preparedAction is PendingMultiplexerAction.Open ||
                            preparedAction is PendingMultiplexerAction.Reconnect) &&
                            spec.multiplexerSessionName.isNullOrBlank(),
                )
            }
            withContext(Dispatchers.Main) {
                if (!isCurrentMultiplexerAction(actionGeneration, preparedAction)) return@withContext
                result.fold(
                    onSuccess = { sessionName ->
                        completeMultiplexerAction(actionGeneration, preparedAction, sessionName)
                    },
                    onFailure = { error ->
                        _multiplexerState.value = _multiplexerState.value.copy(
                            preflightLoading = false,
                            preflightHostLabel = null,
                            preflightError =
                                error.message
                                    ?: app.getString(R.string.terminal_error_prepare_mux),
                        )
                    },
                )
            }
        }
    }

    private fun isCurrentMultiplexerAction(actionGeneration: Long, action: PendingMultiplexerAction): Boolean =
        multiplexerActionGeneration == actionGeneration && pendingMultiplexerAction == action

    private fun completeMultiplexerAction(
        actionGeneration: Long,
        action: PendingMultiplexerAction,
        sessionName: String,
    ) {
        if (!isCurrentMultiplexerAction(actionGeneration, action)) return
        val nextSpec = action.spec.copy(
            multiplexer = action.spec.multiplexer ?: MultiplexerType.Default,
            multiplexerSessionName = sessionName,
            multiplexerCreateIfMissing = action.spec.multiplexerCreateIfMissing,
            multiplexerSessionAuto =
                if (action.spec.multiplexerSessionName.isNullOrBlank()) true
                else action.spec.multiplexerSessionAuto,
        )
        pendingMultiplexerAction = null
        _multiplexerState.value = MultiplexerUiState()
        when (action) {
            is PendingMultiplexerAction.Open -> openTab(nextSpec)
            is PendingMultiplexerAction.Reconnect -> {
                if (!reconnectTabWithSpec(action.tabId, nextSpec)) {
                    _multiplexerState.value = MultiplexerUiState(
                        preflightError = app.getString(R.string.terminal_error_session_gone),
                        reconnectRecovery = true,
                    )
                }
            }
        }
    }

    private fun reconnectTabWithSpec(tabId: String, spec: TabSpec): Boolean {
        val tab = sessionRepository.tabs.value.firstOrNull { it.id == tabId } ?: return false
        refreshTailscaleStatus()
        tab.spec = spec
        sessionRepository.reconnectTab(tab)
        return true
    }

    fun listMultiplexerSessionsForCurrentHost() {
        val tab = sessionRepository.activeTab.value ?: return
        val requestGeneration = ++multiplexerSessionListGeneration
        val sourceTabId = tab.id
        val sourceHostId = tab.spec.hostId
        val spec = tab.spec.copy(multiplexer = tab.spec.multiplexer ?: MultiplexerType.Default)
        _multiplexerState.value = _multiplexerState.value.copy(
            sessions = emptyList(),
            sessionsLoading = true,
            sessionsError = null,
            sessionsSourceTabId = sourceTabId,
            sessionsSourceHostId = sourceHostId,
        )
        viewModelScope.launch(Dispatchers.IO) {
            val result = runCatching { sessionRepository.listMultiplexerSessions(spec) }
            withContext(Dispatchers.Main) {
                val activeTab = sessionRepository.activeTab.value
                if (requestGeneration != multiplexerSessionListGeneration || activeTab?.id != sourceTabId) {
                    return@withContext
                }
                result.fold(
                    onSuccess = { sessions ->
                        _multiplexerState.value = _multiplexerState.value.copy(
                            sessions = sessions,
                            sessionsLoading = false,
                            sessionsError = null,
                            sessionsSourceTabId = sourceTabId,
                            sessionsSourceHostId = sourceHostId,
                        )
                    },
                    onFailure = { error ->
                        _multiplexerState.value = _multiplexerState.value.copy(
                            sessions = emptyList(),
                            sessionsLoading = false,
                            sessionsError =
                                error.message
                                    ?: app.getString(R.string.terminal_error_list_sessions),
                            sessionsSourceTabId = sourceTabId,
                            sessionsSourceHostId = sourceHostId,
                        )
                    },
                )
            }
        }
    }

    fun createNextMultiplexerSession() {
        val tab = sessionRepository.activeTab.value ?: return
        val nextSpec = tab.spec.copy(
            multiplexer = tab.spec.multiplexer ?: MultiplexerType.Default,
            multiplexerSessionName = null,
            multiplexerCreateIfMissing = true,
            multiplexerNewOnOpen = true,
        )
        viewModelScope.launch(Dispatchers.IO) {
            val result = runCatching { sessionRepository.resolveMultiplexerSessionName(nextSpec) }
            withContext(Dispatchers.Main) {
                result.fold(
                    onSuccess = { name ->
                        openTab(
                            nextSpec.copy(
                                multiplexerSessionName = name,
                                multiplexerSessionAuto = true,
                            )
                        )
                        listMultiplexerSessionsForCurrentHost()
                    },
                    onFailure = { error ->
                        _multiplexerState.value = _multiplexerState.value.copy(
                            sessionsError =
                                error.message
                                    ?: app.getString(R.string.terminal_error_create_mux),
                        )
                    },
                )
            }
        }
    }

    fun switchToMultiplexerSession(name: String, sourceTabId: String?) {
        val activeTab = sessionRepository.activeTab.value
        val state = _multiplexerState.value
        val activeHostId = activeTab?.spec?.hostId
        val sessionListMatchesTab = sourceTabId != null && state.sessionsSourceTabId == sourceTabId && activeTab?.id == sourceTabId
        val sessionListMatchesHost = activeHostId != null && state.sessionsSourceHostId == activeHostId
        if (activeTab == null || (!sessionListMatchesTab && !sessionListMatchesHost)) {
            _multiplexerState.value = state.copy(
                sessions = emptyList(),
                sessionsLoading = false,
                sessionsError = app.getString(R.string.terminal_error_session_list_stale),
                sessionsSourceTabId = activeTab?.id,
                sessionsSourceHostId = activeHostId,
            )
            return
        }
        sessionRepository.switchActiveMultiplexerSession(name)
    }

    fun retryPendingMultiplexerOpen() {
        val action = pendingMultiplexerAction ?: return
        beginMultiplexerAction(action)
    }

    fun connectPendingWithoutMultiplexer(): Boolean {
        val action = pendingMultiplexerAction ?: return false
        val plainSpec = action.spec.copy(
            multiplexer = null,
            multiplexerSessionName = null,
            multiplexerCreateIfMissing = true,
            multiplexerSessionAuto = false,
            multiplexerNewOnOpen = false,
        )
        _multiplexerState.value = MultiplexerUiState()
        pendingMultiplexerAction = null
        multiplexerActionGeneration += 1
        return when (action) {
            is PendingMultiplexerAction.Open -> {
                openTab(plainSpec)
                true
            }
            is PendingMultiplexerAction.Reconnect -> reconnectTabWithSpec(action.tabId, plainSpec)
        }
    }

    fun dismissMultiplexerRecovery(onBack: () -> Unit) {
        val shouldNavigateBack = pendingMultiplexerAction is PendingMultiplexerAction.Open
        _multiplexerState.value = MultiplexerUiState()
        pendingMultiplexerAction = null
        multiplexerActionGeneration += 1
        if (shouldNavigateBack) onBack()
    }

    fun renameTab(tabId: String, title: String?) = sessionRepository.setTabCustomTitle(tabId, title)

    fun setTabColor(tabId: String, tag: me.whynbnb.dudu.service.terminal.TabColorTag?) =
        sessionRepository.setTabColorTag(tabId, tag)

    fun setTabPinned(tabId: String, pinned: Boolean) =
        sessionRepository.setTabPinned(tabId, pinned)

    fun selectTab(id: String) {
        val tab = sessionRepository.tabs.value.firstOrNull { it.id == id } ?: return
        val reconnected = sessionRepository.selectTab(id)
        selectAndResume(tab, reconnected)
    }

    fun refreshTerminal() {
        sessionRepository.forceRefreshActive()
    }

    fun closeTab(id: String) {
        _connectionTabByTab.value = _connectionTabByTab.value - id
        _fileBrowserStateByTab.value = _fileBrowserStateByTab.value - id
        fileHomeByTab.remove(id)
        fileBrowserResolverJobs.remove(id)?.cancel()
        fileBrowserRefreshJobs.remove(id)?.cancel()
        sessionRepository.closeTab(id)
    }

    fun reconnect() {
        refreshTailscaleStatus()
        val tab = sessionRepository.activeTab.value ?: return
        if (tab.spec.usesRuntimeMultiplexer) {
            initiateMultiplexerReconnect(tab)
        } else {
            sessionRepository.reconnectActive()
        }
    }

    fun refreshGitReview() {
        val tab = activeTab.value
        val hostId = tab?.spec?.hostId
        if (
            tab == null ||
                hostId == null ||
                tab.spec.transport == Transport.LocalShell ||
                tab.spec.transport == Transport.Plugin
        ) {
            _gitReview.value = GitReviewState(error = app.getString(R.string.git_review_unsupported))
            return
        }
        val directory =
            tab.sessionState.value.pwd?.takeIf { it.isNotBlank() }
                ?: tab.engine.state.value.pwd?.takeIf { it.isNotBlank() }
                ?: "."
        _gitReview.value = _gitReview.value.copy(isLoading = true, error = null)
        viewModelScope.launch {
            val host = hostRepository.getById(hostId)
            if (host == null) {
                _gitReview.value = GitReviewState(error = app.getString(R.string.git_review_no_host))
                return@launch
            }
            val outcome =
                withContext(Dispatchers.IO) {
                    val key = host.keyId?.let { sshKeyRepository.getById(it) }
                    val jump = resolveJumpHost(host)
                    BatchCommandRunner.run(
                        context = app,
                        host = host,
                        key = key,
                        jumpHost = jump,
                        command = GitReviewParser.command(directory),
                        ipv4Only = settingsRepository.ipv4Only.value,
                        timeoutMs = 45_000L,
                    )
                }
            val parsed = GitReviewParser.parse(outcome.output)
            _gitReview.value =
                when {
                    outcome.error != null -> GitReviewState(error = outcome.error)
                    !parsed.isRepo ->
                        GitReviewState(
                            error =
                                outcome.output.trim().takeIf { it.isNotEmpty() }?.take(500)
                                    ?: app.getString(R.string.git_review_not_repo)
                        )
                    else ->
                        GitReviewState(
                            loaded = true,
                            branch = parsed.branch,
                            changes = parsed.changes,
                            diff = parsed.diff,
                        )
                }
        }
    }

    fun selectConnectionTab(tab: ConnectionTab) {
        val id = activeTabId.value ?: return
        _connectionTabByTab.value = _connectionTabByTab.value + (id to tab)
        if (tab == ConnectionTab.Files) {
            val state = _fileBrowserStateByTab.value[id]
            if (state == null || state.entries.isEmpty()) {
                resolveInitialFilePathAndRefresh(id)
            }
        }
    }

    private fun updateFileBrowserState(
        id: String,
        transform: (FileBrowserUiState) -> FileBrowserUiState,
    ) {
        _fileBrowserStateByTab.update { current ->
            val previous = current[id] ?: FileBrowserUiState()
            current + (id to transform(previous))
        }
    }

    private fun tabExists(tabId: String): Boolean = sessionRepository.tabs.value.any { it.id == tabId }

    private fun currentSessionPwd(tabId: String): String? =
        sessionRepository.tabs.value
            .firstOrNull { it.id == tabId }
            ?.sessionState
            ?.value
            ?.pwd
            ?.takeIf { it.isNotBlank() }

    private suspend fun resolveRealpath(tabId: String, path: String): String? =
        try {
            sessionRepository.sftpRealpath(tabId, path).takeIf { it.isNotBlank() }
        } catch (err: CancellationException) {
            throw err
        } catch (_: Exception) {
            null
        }

    private fun resolveInitialFilePathAndRefresh(tabId: String) {
        if (!tabExists(tabId)) return
        val pwd = currentSessionPwd(tabId)
        if (pwd != null) {
            updateFileBrowserState(tabId) { it.copy(currentPath = pwd, resolvedHomePath = pwd) }
            refreshFileBrowser(tabId)
            return
        }
        val cachedHome = fileHomeByTab[tabId]
        if (cachedHome != null) {
            updateFileBrowserState(tabId) { it.copy(currentPath = cachedHome) }
            refreshFileBrowser(tabId)
            return
        }
        fileBrowserResolverJobs.remove(tabId)?.cancel()
        val resolverJob =
            viewModelScope.launch(Dispatchers.IO) {
                val tabState = sessionRepository.tabs.value.firstOrNull { it.id == tabId }
                val fallback = tabState?.engine?.state?.value?.pwd?.takeIf { it.isNotBlank() } ?: "/"
                val resolved = resolveRealpath(tabId, ".") ?: resolveRealpath(tabId, "~")
                if (!isActive || !tabExists(tabId)) return@launch
                val home = resolved ?: fallback
                val initial = currentSessionPwd(tabId) ?: home
                fileHomeByTab[tabId] = home
                updateFileBrowserState(tabId) {
                    it.copy(currentPath = initial, resolvedHomePath = initial)
                }
                refreshFileBrowser(tabId)
            }
        fileBrowserResolverJobs[tabId] = resolverJob
        resolverJob.invokeOnCompletion { fileBrowserResolverJobs.remove(tabId, resolverJob) }
    }

    fun refreshFileBrowser() {
        val tabId = activeTabId.value ?: return
        refreshFileBrowser(tabId)
    }

    private fun refreshFileBrowser(tabId: String) {
        if (!tabExists(tabId)) return
        val pwd =
            sessionRepository.tabs.value
                .firstOrNull { it.id == tabId }
                ?.sessionState
                ?.value
                ?.pwd
                ?.takeIf { it.isNotBlank() } ?: "/"
        val targetPath = (_fileBrowserStateByTab.value[tabId]?.currentPath?.ifBlank { pwd }) ?: pwd
        fileBrowserRefreshJobs.remove(tabId)?.cancel()
        updateFileBrowserState(tabId) {
            it.copy(currentPath = targetPath, isLoading = true, error = null)
        }
        val refreshJob =
            viewModelScope.launch(Dispatchers.IO) {
                try {
                    val rows = sessionRepository.sftpListDirectory(tabId, targetPath)
                    if (!isActive) return@launch
                    val entries =
                        rows.filter { !it.substringBefore('\t').endsWith(SFTP_PARTIAL_SUFFIX) }
                            .map { row ->
                            val parts = row.split('\t')
                            val name = parts.getOrNull(0).orEmpty()
                            val kind = parts.getOrNull(1).orEmpty()
                            val size = parts.getOrNull(2)?.toLongOrNull()
                            val mtime = parts.getOrNull(3)?.toLongOrNull()
                            val normalizedBase = targetPath.trimEnd('/').ifEmpty { "/" }
                            val type =
                                when (kind) {
                                    "dir" -> FileEntryType.Directory
                                    "file" -> FileEntryType.File
                                    "link" -> FileEntryType.Symlink
                                    else -> FileEntryType.Other
                                }
                            FileBrowserEntry(
                                name = name,
                                path =
                                    if (normalizedBase == "/") "/$name"
                                    else "$normalizedBase/$name",
                                type = type,
                                sizeBytes = if (size == null || size <= 0L) null else size,
                                modifiedAtText = mtime?.takeIf { it > 0L }?.let { formatMtime(it) },
                                permissions = parts.getOrNull(4)?.toIntOrNull(),
                            )
                        }
                    val current = _fileBrowserStateByTab.value[tabId] ?: FileBrowserUiState()
                    val sortedEntries =
                        when (current.sort) {
                            FileSort.Name -> entries.sortedBy { it.name.lowercase() }
                            FileSort.Size -> entries.sortedByDescending { it.sizeBytes ?: -1L }
                            FileSort.Modified ->
                                entries.sortedByDescending { it.modifiedAtText ?: "" }
                        }
                    if (isActive && current.currentPath == targetPath) {
                        updateFileBrowserState(tabId) {
                            it.copy(entries = sortedEntries, isLoading = false, error = null)
                        }
                    }
                } catch (err: CancellationException) {
                    throw err
                } catch (err: Exception) {
                    val current = _fileBrowserStateByTab.value[tabId]
                    if (isActive && current?.currentPath == targetPath) {
                        updateFileBrowserState(tabId) {
                            it.copy(
                                isLoading = false,
                                error =
                                    err.message
                                        ?: app.getString(R.string.files_error_list_directory),
                            )
                        }
                    }
                }
            }
        fileBrowserRefreshJobs[tabId] = refreshJob
        refreshJob.invokeOnCompletion { fileBrowserRefreshJobs.remove(tabId, refreshJob) }
    }

    fun currentDirectory(tabId: String): String {
        val current = _fileBrowserStateByTab.value[tabId] ?: FileBrowserUiState()
        val base = current.currentPath.trim().trimEnd('/')
        return if (base.isEmpty()) "/" else base
    }

    suspend fun beginUpload(tabId: String, fileName: String): String {
        val base = currentDirectory(tabId)
        val targetPath = remoteChild(base, fileName)
        sessionRepository.sftpOpenWrite(tabId, targetPath)
        return targetPath
    }

    suspend fun beginUploadAt(tabId: String, targetPath: String, offset: Long) {
        sessionRepository.sftpOpenWriteAt(tabId, targetPath, offset)
    }

    suspend fun writeUploadChunk(tabId: String, data: ByteArray) {
        sessionRepository.sftpWriteChunk(tabId, data)
    }

    suspend fun finishUpload(tabId: String) {
        sessionRepository.sftpCloseWrite(tabId)
        withContext(Dispatchers.Main) { refreshFileBrowser(tabId) }
    }

    suspend fun closeUploadWrite(tabId: String) {
        sessionRepository.sftpCloseWrite(tabId)
    }

    suspend fun refreshFiles(tabId: String) {
        withContext(Dispatchers.Main) { refreshFileBrowser(tabId) }
    }

    suspend fun remoteFileSize(tabId: String, directory: String, name: String): Long? {
        val rows =
            try {
                sessionRepository.sftpListDirectory(tabId, directory)
            } catch (err: CancellationException) {
                throw err
            } catch (_: Exception) {
                return null
            }
        val row = rows.firstOrNull { it.substringBefore('\t') == name } ?: return null
        return row.split('\t').getOrNull(2)?.toLongOrNull()?.takeIf { it >= 0L }
    }

    suspend fun commitUpload(
        tabId: String,
        tempPath: String,
        finalPath: String,
        replaceExisting: Boolean,
    ) {
        if (replaceExisting) {
            val parent = finalPath.substringBeforeLast('/', "").ifBlank { "/" }
            val name = finalPath.substringAfterLast('/')
            val existing =
                runCatching { listRemoteEntries(tabId, parent) }.getOrNull()
                    ?.firstOrNull { it.name == name }
            if (existing != null) {
                deleteEntryRecursive(tabId, existing)
            }
        }
        sessionRepository.sftpRename(tabId, tempPath, finalPath)
        withContext(Dispatchers.Main) { refreshFileBrowser(tabId) }
    }

    suspend fun deleteRemotePath(tabId: String, path: String, isDirectory: Boolean) {
        val name = path.substringAfterLast('/').ifBlank { path }
        deleteEntryRecursive(
            tabId,
            FileBrowserEntry(
                name = name,
                path = path,
                type = if (isDirectory) FileEntryType.Directory else FileEntryType.File,
            ),
        )
        withContext(Dispatchers.Main) { refreshFileBrowser(tabId) }
    }

    suspend fun abortUpload(tabId: String, targetPath: String) {
        withContext(NonCancellable) {
            runCatching { sessionRepository.sftpCloseWrite(tabId) }
            runCatching { sessionRepository.sftpDelete(tabId, targetPath, false) }
        }
        withContext(Dispatchers.Main) { refreshFileBrowser(tabId) }
    }

    fun setUploadProgress(tabId: String, progress: UploadProgress?) {
        updateFileBrowserState(tabId) { it.copy(uploadProgress = progress) }
    }

    private fun remoteChild(parent: String, name: String): String {
        val base = parent.trim().trimEnd('/').ifEmpty { "/" }
        return if (base == "/") "/$name" else "$base/$name"
    }

    private fun normalizeRemoteDir(path: String): String {
        val trimmed = path.trim()
        if (trimmed.isEmpty()) return "/"
        val absolute = if (trimmed.startsWith("/")) trimmed else "/$trimmed"
        return absolute.trimEnd('/').ifEmpty { "/" }
    }

    suspend fun ensureRemoteDirectory(tabId: String, path: String) {
        try {
            sessionRepository.sftpMkdir(tabId, path)
        } catch (err: CancellationException) {
            throw err
        } catch (first: Exception) {
            try {
                sessionRepository.sftpListDirectory(tabId, path)
            } catch (err: CancellationException) {
                throw err
            } catch (_: Exception) {
                throw first
            }
        }
    }

    private fun parseListedEntries(parent: String, rows: List<String>): List<FileBrowserEntry> =
        rows.mapNotNull { row ->
            val parts = row.split('\t')
            val name = parts.getOrNull(0).orEmpty()
            if (name.isEmpty() || name == "." || name == "..") return@mapNotNull null
            val type =
                when (parts.getOrNull(1)) {
                    "dir" -> FileEntryType.Directory
                    "file" -> FileEntryType.File
                    "link" -> FileEntryType.Symlink
                    else -> FileEntryType.Other
                }
            val size = parts.getOrNull(2)?.toLongOrNull()
            val mtime = parts.getOrNull(3)?.toLongOrNull()
            FileBrowserEntry(
                name = name,
                path = remoteChild(parent, name),
                type = type,
                sizeBytes = if (size == null || size <= 0L) null else size,
                modifiedAtText = mtime?.takeIf { it > 0L }?.let { formatMtime(it) },
                permissions = parts.getOrNull(4)?.toIntOrNull(),
            )
        }

    private suspend fun copyRemoteFile(
        tabId: String,
        sourcePath: String,
        targetPath: String,
        displayName: String,
        fileIndex: Int,
        totalFiles: Int,
        onProgress: (UploadProgress) -> Unit,
    ) {
        sessionRepository.sftpOpenRead(tabId, sourcePath)
        try {
            sessionRepository.sftpOpenWrite(tabId, targetPath)
            var written = 0L
            var lastReported = 0L
            var closed = false
            try {
                while (true) {
                    currentCoroutineContext().ensureActive()
                    val chunk = sessionRepository.sftpReadChunk(tabId, 32768)
                    if (chunk.isEmpty()) break
                    sessionRepository.sftpWriteChunk(tabId, chunk)
                    written += chunk.size
                    if (written - lastReported >= 262144) {
                        lastReported = written
                        onProgress(
                            UploadProgress(
                                fileName = displayName,
                                bytesWritten = written,
                                totalBytes = 0,
                                fileIndex = fileIndex,
                                totalFiles = totalFiles,
                            )
                        )
                    }
                }
                sessionRepository.sftpCloseWrite(tabId)
                closed = true
            } catch (err: Throwable) {
                if (!closed) {
                    withContext(NonCancellable) {
                        runCatching { sessionRepository.sftpCloseWrite(tabId) }
                        runCatching { sessionRepository.sftpDelete(tabId, targetPath, false) }
                    }
                }
                throw err
            }
        } finally {
            withContext(NonCancellable) { runCatching { sessionRepository.sftpCloseRead(tabId) } }
        }
    }

    private suspend fun copyEntryRecursive(
        tabId: String,
        entry: FileBrowserEntry,
        destinationDir: String,
        fileIndex: Int,
        totalFiles: Int,
        onProgress: (UploadProgress) -> Unit,
    ) {
        currentCoroutineContext().ensureActive()
        val target = remoteChild(destinationDir, entry.name)
        val sourceRoot = entry.path.trimEnd('/')
        if (entry.type == FileEntryType.Directory) {
            if (
                destinationDir == sourceRoot ||
                    destinationDir.startsWith("$sourceRoot/")
            ) {
                throw IllegalStateException(
                    app.getString(R.string.files_invalid_destination)
                )
            }
            ensureRemoteDirectory(tabId, target)
            val rows = sessionRepository.sftpListDirectory(tabId, entry.path)
            parseListedEntries(entry.path, rows).forEach { child ->
                copyEntryRecursive(tabId, child, target, fileIndex, totalFiles, onProgress)
            }
        } else {
            if (target == entry.path) {
                throw IllegalStateException(
                    app.getString(R.string.files_invalid_destination)
                )
            }
            copyRemoteFile(
                tabId = tabId,
                sourcePath = entry.path,
                targetPath = target,
                displayName = entry.name,
                fileIndex = fileIndex,
                totalFiles = totalFiles,
                onProgress = onProgress,
            )
        }
    }

    suspend fun copyEntries(
        tabId: String,
        entries: List<FileBrowserEntry>,
        destinationDir: String,
        onProgress: (UploadProgress) -> Unit = {},
    ) {
        if (entries.isEmpty()) return
        val dest = normalizeRemoteDir(destinationDir)
        entries.forEachIndexed { index, entry ->
            copyEntryRecursive(tabId, entry, dest, index, entries.size, onProgress)
        }
        withContext(Dispatchers.Main) { refreshFileBrowser(tabId) }
    }

    suspend fun moveEntries(
        tabId: String,
        entries: List<FileBrowserEntry>,
        destinationDir: String,
        onProgress: (UploadProgress) -> Unit = {},
    ) {
        if (entries.isEmpty()) return
        val dest = normalizeRemoteDir(destinationDir)
        entries.forEachIndexed { index, entry ->
            currentCoroutineContext().ensureActive()
            val target = remoteChild(dest, entry.name)
            if (entry.type == FileEntryType.Directory) {
                val sourceRoot = entry.path.trimEnd('/')
                if (dest == sourceRoot || dest.startsWith("$sourceRoot/")) {
                    throw IllegalStateException(
                        app.getString(R.string.files_invalid_destination)
                    )
                }
            }
            if (target != entry.path) {
                sessionRepository.sftpRename(tabId, entry.path, target)
            }
            onProgress(
                UploadProgress(
                    fileName = entry.name,
                    bytesWritten = 0,
                    totalBytes = 0,
                    fileIndex = index,
                    totalFiles = entries.size,
                )
            )
        }
        withContext(Dispatchers.Main) { refreshFileBrowser(tabId) }
    }

    private suspend fun deleteEntryRecursive(tabId: String, entry: FileBrowserEntry) {
        currentCoroutineContext().ensureActive()
        if (entry.type == FileEntryType.Directory) {
            val rows =
                try {
                    sessionRepository.sftpListDirectory(tabId, entry.path)
                } catch (err: CancellationException) {
                    throw err
                } catch (_: Exception) {
                    emptyList()
                }
            parseListedEntries(entry.path, rows).forEach { child ->
                deleteEntryRecursive(tabId, child)
            }
            sessionRepository.sftpDelete(tabId, entry.path, true)
        } else {
            sessionRepository.sftpDelete(tabId, entry.path, false)
        }
    }

    suspend fun deleteEntries(tabId: String, entries: List<FileBrowserEntry>) {
        if (entries.isEmpty()) return
        entries.forEach { entry -> deleteEntryRecursive(tabId, entry) }
        withContext(Dispatchers.Main) { refreshFileBrowser(tabId) }
    }

    fun goUpDirectory() {
        val tabId = activeTabId.value ?: return
        val current = _fileBrowserStateByTab.value[tabId]?.currentPath ?: return
        val parent = current.substringBeforeLast('/', "").ifBlank { "/" }
        openPath(parent)
    }

    fun openPath(path: String) {
        val tabId = activeTabId.value ?: return
        updateFileBrowserState(tabId) { it.copy(currentPath = path) }
        refreshFileBrowser()
    }

    fun selectFileSort(sort: FileSort) {
        val tabId = activeTabId.value ?: return
        updateFileBrowserState(tabId) { it.copy(sort = sort) }
        refreshFileBrowser()
    }

    suspend fun deleteFile(tabId: String, entry: FileBrowserEntry) {
        sessionRepository.sftpDelete(tabId, entry.path, entry.type == FileEntryType.Directory)
        withContext(Dispatchers.Main) { refreshFileBrowser() }
    }

    suspend fun renameFile(tabId: String, entry: FileBrowserEntry, newName: String) {
        val parent = entry.path.substringBeforeLast('/', "").ifBlank { "/" }
        val target =
            if (parent == "/") "/$newName" else "${parent.trimEnd('/')}/$newName"
        sessionRepository.sftpRename(tabId, entry.path, target)
        withContext(Dispatchers.Main) { refreshFileBrowser() }
    }

    suspend fun createFolder(tabId: String, name: String) {
        val current = _fileBrowserStateByTab.value[tabId]?.currentPath.orEmpty().trimEnd('/')
        val base = if (current.isEmpty()) "/" else current
        val target = if (base == "/") "/$name" else "$base/$name"
        sessionRepository.sftpMkdir(tabId, target)
        withContext(Dispatchers.Main) { refreshFileBrowser() }
    }

    suspend fun createFile(tabId: String, name: String) {
        val current = _fileBrowserStateByTab.value[tabId]?.currentPath.orEmpty().trimEnd('/')
        val base = if (current.isEmpty()) "/" else current
        val target = if (base == "/") "/$name" else "$base/$name"
        sessionRepository.sftpOpenWrite(tabId, target)
        sessionRepository.sftpCloseWrite(tabId)
        withContext(Dispatchers.Main) { refreshFileBrowser() }
    }

    suspend fun chmodFile(tabId: String, entry: FileBrowserEntry, mode: Int) {
        sessionRepository.sftpChmod(tabId, entry.path, mode)
        withContext(Dispatchers.Main) { refreshFileBrowser() }
    }

    suspend fun writeRemoteFile(tabId: String, path: String, bytes: ByteArray) {
        sessionRepository.sftpOpenWrite(tabId, path)
        try {
            var offset = 0
            while (offset < bytes.size) {
                val end = minOf(offset + 32768, bytes.size)
                sessionRepository.sftpWriteChunk(tabId, bytes.copyOfRange(offset, end))
                offset = end
            }
        } finally {
            runCatching { sessionRepository.sftpCloseWrite(tabId) }
        }
        withContext(Dispatchers.Main) { refreshFileBrowser() }
    }

    /** Uploads an attachment to the active session's current working directory. */
    suspend fun uploadAttachmentToActiveTab(bytes: ByteArray, fileName: String): String? =
        sessionRepository.uploadAttachmentToActiveTab(bytes, fileName)

    fun quotedRemotePath(path: String): String = "'" + path.replace("'", "'\\''") + "'"

    suspend fun readFile(tabId: String, entry: FileBrowserEntry, maxBytes: Int): ByteArray {
        return sessionRepository.sftpReadFile(tabId, entry.path, maxBytes)
    }

    suspend fun listRemoteEntries(tabId: String, path: String): List<FileBrowserEntry> {
        val rows = sessionRepository.sftpListDirectory(tabId, path)
        return parseListedEntries(path, rows)
    }

    suspend fun openDownload(tabId: String, path: String) {
        sessionRepository.sftpOpenRead(tabId, path)
    }

    suspend fun openDownloadAt(tabId: String, path: String, offset: Long) {
        sessionRepository.sftpOpenReadAt(tabId, path, offset)
    }

    suspend fun readDownloadChunk(tabId: String, maxBytes: Int = 32768): ByteArray =
        sessionRepository.sftpReadChunk(tabId, maxBytes)

    suspend fun closeDownload(tabId: String) {
        sessionRepository.sftpCloseRead(tabId)
    }

    private fun formatMtime(epochSeconds: Long): String {
        val formatter = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US)
        return formatter.format(Date(epochSeconds * 1000L))
    }

    fun startTranscript(tabId: String): java.io.File? {
        val tab = sessionRepository.tabs.value.firstOrNull { it.id == tabId } ?: return null
        val dir = java.io.File(app.cacheDir, "transcripts").apply { mkdirs() }
        val stamp = SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(Date())
        val hostPart =
            (tab.spec.displayName.ifBlank { tab.spec.host }.ifBlank { "session" })
                .replace(Regex("[^A-Za-z0-9._-]+"), "_")
                .take(40)
        val file = java.io.File(dir, "$hostPart-$stamp.log")
        val started = sessionRepository.startTranscript(tabId, file)
        return file.takeIf { started }
    }

    fun stopTranscript(tabId: String): java.io.File? = sessionRepository.stopTranscript(tabId)

    fun refreshTailscaleStatus() {
        _tailscaleActive.value = tailscaleStatusChecker.isActive()
    }

    fun onCanvasSizeChanged(
        cols: Int,
        rows: Int,
        cellWidth: Int,
        cellHeight: Int,
        screenWidth: Int,
        screenHeight: Int,
    ) {
        sessionRepository.resize(cols, rows, cellWidth, cellHeight, screenWidth, screenHeight)
    }

    /** A tap on the terminal: lets a shared transport hand the terminal back to this device. */
    fun onTerminalTap() {
        sessionRepository.onUserInteraction()
    }

    fun onScroll(delta: Int, x: Float, y: Float) {
        sessionRepository.scroll(delta, x, y)
    }

    suspend fun searchScrollback(query: String): List<TerminalSearchMatch> {
        val raw = sessionRepository.searchText(query) ?: return emptyList()
        if (raw.isEmpty()) return emptyList()
        val count = raw[0].coerceAtLeast(0)
        val matches = ArrayList<TerminalSearchMatch>(count)
        var i = 1
        while (i + 2 < raw.size) {
            matches.add(
                TerminalSearchMatch(
                    startCell = raw[i],
                    endCell = raw[i + 1],
                    row = raw[i + 2],
                )
            )
            i += 3
        }
        return matches
    }

    suspend fun scrollToSearchRow(row: Int): Int = sessionRepository.scrollViewportToRow(row)

    fun onPrimaryMouseClick(x: Float, y: Float) {
        sendPrimaryMouseEvent(TerminalMouseAction.Press, x, y, anyButtonPressed = false, trackLastCell = false)
        sendPrimaryMouseEvent(TerminalMouseAction.Release, x, y, anyButtonPressed = false, trackLastCell = false)
    }

    fun onAppSelectionDrag(action: Int, x: Float, y: Float) {
        sendPrimaryMouseEvent(
            action = action,
            x = x,
            y = y,
            anyButtonPressed = action != TerminalMouseAction.Release,
            trackLastCell = true,
        )
    }

    private fun sendPrimaryMouseEvent(
        action: Int,
        x: Float,
        y: Float,
        anyButtonPressed: Boolean,
        trackLastCell: Boolean,
    ) {
        sessionRepository.sendMouseEvent(
            action = action,
            button = TerminalMouseButton.Left,
            mods = 0,
            x = x,
            y = y,
            anyButtonPressed = anyButtonPressed,
            trackLastCell = trackLastCell,
        )
    }

    fun onHardwareKey(key: Int, codepoint: Int, mods: Int, action: Int, charCode: Int = 0) {
        val hasNonTextModifier = mods and ((1 shl 1) or (1 shl 2) or (1 shl 3)) != 0
        val isRelease = action == GhosttyKeyAction.Release
        if (!isRelease) {
            sessionRepository.scrollToActive()
        }
        val effectiveCodepoint = if (charCode > 0) charCode else codepoint

        val utf8 =
            if (effectiveCodepoint > 0 && !hasNonTextModifier && !isRelease) effectiveCodepoint.toChar().toString()
            else null
        sessionRepository.writeKey(key, effectiveCodepoint, mods, action, utf8)
    }

    fun onTextInput(text: String) {
        sessionRepository.scrollToActive()
        sessionRepository.writeText(text)
    }

    fun onSpecialKeyInput(key: TerminalSpecialKey, mods: Int) {
        sessionRepository.scrollToActive()
        sessionRepository.writeKey(key.engineKey, 0, mods, GhosttyKeyAction.Press)
        sessionRepository.writeKey(key.engineKey, 0, mods, GhosttyKeyAction.Release)
    }

    fun onPasteText(text: String) {
        if (text.isEmpty()) return
        sessionRepository.scrollToActive()
        sessionRepository.writePaste(text)
    }

    fun writeTextToTab(tabId: String, text: String) {
        sessionRepository.writeTextToTab(tabId, text)
    }

    fun setBroadcastEnabled(enabled: Boolean) {
        sessionRepository.setBroadcastEnabled(enabled)
    }

    fun onFocusChanged(focused: Boolean) {
        sessionRepository.sendFocusEvent(focused)
    }

    fun onColorSchemeChanged(isDark: Boolean) {
        sessionRepository.setColorScheme(isDark)
    }

    fun onDefaultColorsChanged(
        fg: IntArray?,
        bg: IntArray?,
        cursor: IntArray?,
        palette: ByteArray?,
    ) {
        sessionRepository.setDefaultColors(fg, bg, cursor, palette)
    }

    fun onHostKeyDecision(accepted: Boolean) {
        sessionRepository.respondToHostKey(accepted)
    }

    override fun onCleared() {
        sessionRepository.detachClient()
    }

    companion object {
        fun factory(application: Application): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    if (modelClass.isAssignableFrom(TerminalViewModel::class.java)) {
                        @Suppress("UNCHECKED_CAST")
                        return TerminalViewModel(application) as T
                    }
                    throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
                }
            }
    }
}

data class MultiplexerUiState(
    val preflightError: String? = null,
    val preflightLoading: Boolean = false,
    val preflightHostLabel: String? = null,
    val duplicateLoading: Boolean = false,
    val sessions: List<RemoteMultiplexerSession> = emptyList(),
    val sessionsLoading: Boolean = false,
    val sessionsError: String? = null,
    val sessionsSourceTabId: String? = null,
    val sessionsSourceHostId: Long? = null,
    val reconnectRecovery: Boolean = false,
)
