package me.whynbnb.dudu.ui.screens.ServerList

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import me.whynbnb.dudu.R
import me.whynbnb.dudu.data.db.AppDatabase
import me.whynbnb.dudu.data.repository.HostRepository
import me.whynbnb.dudu.data.repository.RecentConnectionRepository
import me.whynbnb.dudu.data.repository.ServerListPreferences
import me.whynbnb.dudu.data.repository.SettingsRepository
import me.whynbnb.dudu.data.repository.SshKeyRepository
import me.whynbnb.dudu.service.ssh.BatchCommandOutcome
import me.whynbnb.dudu.service.ssh.BatchCommandRunner
import me.whynbnb.dudu.service.ssh.SshJumpHost
import me.whynbnb.dudu.model.SshKey
import me.whynbnb.dudu.model.AuthMethod
import me.whynbnb.dudu.model.HostProfile
import me.whynbnb.dudu.model.Transport
import me.whynbnb.dudu.model.authPublicKeyOpenSsh
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class ServerListViewModel(
    application: Application,
) : AndroidViewModel(application) {
    private val db = AppDatabase.getInstance(application)
    private val hostRepository = HostRepository(db.hostProfileDao())
    private val recentRepository = RecentConnectionRepository.getInstance(application)
    private val sshKeyRepository = SshKeyRepository(db.sshKeyDao())
    private val serverListPreferences = ServerListPreferences(application)
    private val settingsRepository = SettingsRepository.getInstance(application)

    val hostOrders: StateFlow<Map<String, List<Long>>> = serverListPreferences.hostOrders
    val groupOrder: StateFlow<List<String>> = serverListPreferences.groupOrder
    val collapsedGroups: StateFlow<Set<String>> = serverListPreferences.collapsedGroups

    private val _batchRun = MutableStateFlow<BatchCommandRunState?>(null)
    val batchRun: StateFlow<BatchCommandRunState?> = _batchRun.asStateFlow()
    private var batchJob: Job? = null

    val keys: StateFlow<List<SshKey>> =
        sshKeyRepository.observeAll()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val searchQuery = MutableStateFlow("")

    val hosts: StateFlow<List<HostProfile>> = hostRepository.observeAll()
        .combine(searchQuery) { hosts, query ->
            val trimmed = query.trim()
            if (trimmed.isEmpty()) return@combine hosts
            hosts.filter { host ->
                host.name.contains(trimmed, ignoreCase = true) ||
                    host.host.contains(trimmed, ignoreCase = true) ||
                    host.username.contains(trimmed, ignoreCase = true)
            }
        }
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5_000),
            emptyList(),
        )

    val recentHosts: StateFlow<List<HostProfile>> =
        hostRepository.observeAll()
            .combine(recentRepository.hostIds) { hosts, recentIds ->
                val byId = hosts.associateBy { it.id }
                recentIds.mapNotNull { byId[it] }.take(5)
            }
            .stateIn(
                viewModelScope,
                SharingStarted.WhileSubscribed(5_000),
                emptyList(),
            )

    fun updateSearchQuery(value: String) {
        searchQuery.value = value
    }

    fun reorderHosts(sectionKey: String, orderedIds: List<Long>) {
        serverListPreferences.setHostOrder(sectionKey, orderedIds)
    }

    fun setGroupOrder(groups: List<String>) {
        serverListPreferences.setGroupOrder(groups)
    }

    fun setGroupCollapsed(groupKey: String, collapsed: Boolean) {
        serverListPreferences.setGroupCollapsed(groupKey, collapsed)
    }

    fun setPinned(id: Long, pinned: Boolean) {
        viewModelScope.launch { hostRepository.setPinned(id, pinned) }
    }

    fun setPinnedForHosts(ids: Collection<Long>, pinned: Boolean) {
        viewModelScope.launch {
            ids.forEach { id -> hostRepository.setPinned(id, pinned) }
        }
    }

    fun setGroupForHosts(ids: Collection<Long>, groupName: String) {
        val normalized = groupName.trim()
        viewModelScope.launch {
            ids.forEach { id ->
                val host = hostRepository.getById(id) ?: return@forEach
                if (host.groupName != normalized) {
                    hostRepository.upsert(host.copy(groupName = normalized))
                }
            }
        }
    }

    fun deleteServer(id: Long) {
        deleteServers(listOf(id))
    }

    fun deleteServers(ids: Collection<Long>) {
        viewModelScope.launch {
            ids.forEach { id ->
                val host = hostRepository.getById(id) ?: return@forEach
                hostRepository.delete(host)
                recentRepository.remove(id)
            }
        }
    }

    fun startBatchCommand(hostIds: Collection<Long>, command: String) {
        val trimmed = command.trim()
        if (trimmed.isEmpty() || hostIds.isEmpty()) return
        batchJob?.cancel()
        val app = getApplication<Application>()
        batchJob =
            viewModelScope.launch {
                val hosts = hostIds.mapNotNull { hostRepository.getById(it) }
                if (hosts.isEmpty()) return@launch
                _batchRun.value =
                    BatchCommandRunState(
                        command = trimmed,
                        results =
                            hosts.map {
                                BatchCommandHostResult(
                                    hostId = it.id,
                                    hostName = it.name,
                                    status = BatchCommandStatus.Pending,
                                )
                            },
                        isRunning = true,
                    )
                val ipv4Only = settingsRepository.ipv4Only.value
                hosts.forEachIndexed { index, host ->
                    updateBatchResult(index) { it.copy(status = BatchCommandStatus.Running) }
                    val outcome =
                        if (
                            host.transport == Transport.Plugin ||
                                host.transport == Transport.LocalShell
                        ) {
                            BatchCommandOutcome(
                                exitCode = null,
                                output = "",
                                error = app.getString(R.string.batch_command_unsupported),
                            )
                        } else {
                            withContext(Dispatchers.IO) {
                                val key = host.keyId?.let { sshKeyRepository.getById(it) }
                                val jump = resolveBatchJumpHost(host)
                                BatchCommandRunner.run(
                                    context = app,
                                    host = host,
                                    key = key,
                                    jumpHost = jump,
                                    command = trimmed,
                                    ipv4Only = ipv4Only,
                                )
                            }
                        }
                    val failed = outcome.error != null || (outcome.exitCode ?: 0) != 0
                    updateBatchResult(index) { item ->
                        item.copy(
                            status =
                                if (failed) BatchCommandStatus.Failed
                                else BatchCommandStatus.Done,
                            exitCode = outcome.exitCode,
                            output = outcome.output,
                            error = outcome.error,
                        )
                    }
                }
                _batchRun.update { it?.copy(isRunning = false) }
            }
    }

    fun clearBatchCommand() {
        batchJob?.cancel()
        batchJob = null
        _batchRun.value = null
    }

    private fun updateBatchResult(
        index: Int,
        transform: (BatchCommandHostResult) -> BatchCommandHostResult,
    ) {
        _batchRun.update { state ->
            state?.copy(
                results =
                    state.results.mapIndexed { i, item ->
                        if (i == index) transform(item) else item
                    }
            )
        }
    }

    private suspend fun resolveBatchJumpHost(host: HostProfile): SshJumpHost? {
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

    /**
     * Connects to an ad-hoc host. Matching saved hosts are reused; otherwise the
     * profile is saved with a derived name so the terminal can load its config.
     */
    suspend fun quickConnect(
        host: String,
        port: Int,
        username: String,
        password: String,
        keyId: Long? = null,
    ): Long? {
        val trimmedHost = host.trim()
        val trimmedUser = username.trim()
        if (trimmedHost.isEmpty() || trimmedUser.isEmpty()) return null
        val safePort = port.takeIf { it in 1..65535 } ?: 22
        val allHosts = hostRepository.getAll()
        val existing =
            allHosts.firstOrNull {
                it.host.equals(trimmedHost, ignoreCase = true) &&
                    it.port == safePort &&
                    it.username == trimmedUser &&
                    it.transport == me.whynbnb.dudu.model.Transport.SSH &&
                    (keyId == null || it.keyId == keyId)
            }
        if (existing != null) return existing.id
        val takenNames = allHosts.mapTo(HashSet()) { it.name }
        val baseName = "$trimmedUser@$trimmedHost"
        var candidate = baseName
        var suffix = 2
        while (candidate in takenNames) {
            candidate = "$baseName ($suffix)"
            suffix += 1
        }
        val selectedKey = keyId?.let { sshKeyRepository.getById(it) }
        val usesKey = selectedKey != null
        val id =
            hostRepository.upsert(
                HostProfile(
                    name = candidate,
                    host = trimmedHost,
                    port = safePort,
                    username = trimmedUser,
                    password = if (usesKey) "" else password,
                    keyId = selectedKey?.id,
                    keyPassphrase = selectedKey?.passphrase.orEmpty(),
                    authMethod =
                        when {
                            !usesKey -> AuthMethod.Password
                            selectedKey.passphrase.isNotBlank() -> AuthMethod.KeyWithPassphrase
                            else -> AuthMethod.Key
                        },
                )
            )
        recentRepository.record(id)
        return id
    }

    val search: StateFlow<String> = searchQuery.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        "",
    )

    companion object {
        fun factory(application: Application): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    if (modelClass.isAssignableFrom(ServerListViewModel::class.java)) {
                        @Suppress("UNCHECKED_CAST")
                        return ServerListViewModel(application) as T
                    }
                    throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
                }
            }
    }
}


enum class BatchCommandStatus {
    Pending,
    Running,
    Done,
    Failed,
}

data class BatchCommandHostResult(
    val hostId: Long,
    val hostName: String,
    val status: BatchCommandStatus,
    val exitCode: Int? = null,
    val output: String = "",
    val error: String? = null,
)

data class BatchCommandRunState(
    val command: String,
    val results: List<BatchCommandHostResult>,
    val isRunning: Boolean,
)
