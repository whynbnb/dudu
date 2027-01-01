package me.whynbnb.dudu.ui.screens.ServerList

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import me.whynbnb.dudu.data.db.AppDatabase
import me.whynbnb.dudu.data.repository.HostRepository
import me.whynbnb.dudu.data.repository.RecentConnectionRepository
import me.whynbnb.dudu.data.repository.ServerListPreferences
import me.whynbnb.dudu.data.repository.SshKeyRepository
import me.whynbnb.dudu.model.SshKey
import me.whynbnb.dudu.model.AuthMethod
import me.whynbnb.dudu.model.HostProfile
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class ServerListViewModel(
    application: Application,
) : AndroidViewModel(application) {
    private val db = AppDatabase.getInstance(application)
    private val hostRepository = HostRepository(db.hostProfileDao())
    private val recentRepository = RecentConnectionRepository.getInstance(application)
    private val sshKeyRepository = SshKeyRepository(db.sshKeyDao())
    private val serverListPreferences = ServerListPreferences(application)

    val hostOrders: StateFlow<Map<String, List<Long>>> = serverListPreferences.hostOrders
    val groupOrder: StateFlow<List<String>> = serverListPreferences.groupOrder
    val collapsedGroups: StateFlow<Set<String>> = serverListPreferences.collapsedGroups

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
