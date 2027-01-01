package me.whynbnb.dudu.ui.screens.AddServer

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import me.whynbnb.dudu.R
import me.whynbnb.dudu.data.db.AppDatabase
import me.whynbnb.dudu.data.repository.HostAppearancePreferences
import me.whynbnb.dudu.data.repository.HostColorTag
import me.whynbnb.dudu.data.repository.HostDisplayStyle
import me.whynbnb.dudu.data.repository.HostRepository
import me.whynbnb.dudu.data.repository.KeyGenerationResult
import me.whynbnb.dudu.data.repository.SettingsRepository
import me.whynbnb.dudu.data.repository.SshKeyRepository
import me.whynbnb.dudu.model.AuthMethod
import me.whynbnb.dudu.model.HostProfile
import me.whynbnb.dudu.model.MultiplexerOpenMode
import me.whynbnb.dudu.model.MultiplexerType
import me.whynbnb.dudu.model.PortForward
import me.whynbnb.dudu.model.SshKey
import me.whynbnb.dudu.model.Transport
import me.whynbnb.dudu.model.authPublicKeyOpenSsh
import me.whynbnb.dudu.plugin.PluginManager
import me.whynbnb.dudu.plugin.api.MultiplexerProvider
import me.whynbnb.dudu.plugin.api.TransportProvider
import java.net.URI
import me.whynbnb.dudu.service.ssh.HostEnvironmentPreferences
import me.whynbnb.dudu.service.ssh.HostKeyCheck
import me.whynbnb.dudu.service.ssh.HostKeyPolicy
import me.whynbnb.dudu.service.ssh.HostKeyStore
import me.whynbnb.dudu.service.ssh.NativeSshService
import me.whynbnb.dudu.service.ssh.SshJumpHost
import me.whynbnb.dudu.service.tailnet.TailnetManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class AddServerViewModel(
    application: Application,
    private val hostId: Long?,
    private val copyFromHostId: Long? = null,
    private val initialHost: String? = null,
    private val initialUsername: String? = null,
    private val initialPort: Int? = null,
) : AndroidViewModel(application) {
    companion object {
        fun factory(
            application: Application,
            hostId: Long?,
            copyFromHostId: Long? = null,
            initialHost: String? = null,
            initialUsername: String? = null,
            initialPort: Int? = null,
        ): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    if (modelClass.isAssignableFrom(AddServerViewModel::class.java)) {
                        @Suppress("UNCHECKED_CAST")
                        return AddServerViewModel(
                            application,
                            hostId,
                            copyFromHostId,
                            initialHost,
                            initialUsername,
                            initialPort,
                        ) as T
                    }
                    throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
                }
            }
    }

    private val db = AppDatabase.getInstance(application)
    private val hostRepository = HostRepository(db.hostProfileDao())
    private val plugins = PluginManager.getInstance(application)
    private val settingsRepository = SettingsRepository.getInstance(application)

    val transportProviders: StateFlow<List<TransportProvider>> = plugins.transports.items

    val multiplexerProviders: StateFlow<List<MultiplexerProvider>> = plugins.multiplexers.items

    fun transportProvider(form: AddServerForm): TransportProvider? = plugins.transports[form.transportId]
    private val sshKeyRepository = SshKeyRepository(db.sshKeyDao())
    private val hostEnvironment = HostEnvironmentPreferences(application)
    private val hostAppearance = HostAppearancePreferences(application)
    private val hostKeyStore =
        HostKeyStore(
            application.applicationContext.getSharedPreferences(
                HostKeyStore.PREFS_NAME,
                Application.MODE_PRIVATE,
            )
        )

    private val _form = MutableStateFlow(AddServerForm())
    val form: StateFlow<AddServerForm> = _form.asStateFlow()

    private val _testState = MutableStateFlow(ConnectionTestState())
    val testState: StateFlow<ConnectionTestState> = _testState.asStateFlow()

    private val _allKeys = MutableStateFlow<List<SshKey>>(emptyList())
    val keys: StateFlow<List<SshKey>> = _allKeys.asStateFlow()

    private val _jumpHostCandidates = MutableStateFlow<List<HostProfile>>(emptyList())
    val jumpHostCandidates: StateFlow<List<HostProfile>> = _jumpHostCandidates.asStateFlow()

    private val _groupNames = MutableStateFlow<List<String>>(emptyList())
    val groupNames: StateFlow<List<String>> = _groupNames.asStateFlow()

    private val _errorMessage = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val errorMessage: SharedFlow<String> = _errorMessage.asSharedFlow()

    init {
        viewModelScope.launch { sshKeyRepository.observeAll().collect { _allKeys.value = it } }
        viewModelScope.launch {
            hostRepository.observeAll().collect { hosts ->
                _jumpHostCandidates.value = hosts.filter { it.id != hostId }
                _groupNames.value =
                    hosts.map { it.groupName.trim() }
                        .filter { it.isNotEmpty() }
                        .distinct()
                        .sorted()
            }
        }
        if (hostId != null) {
            viewModelScope.launch {
                val profile = hostRepository.getById(hostId) ?: return@launch
                val style = hostAppearance.styleFor(profile.id)
                _form.value =
                    AddServerForm.fromProfile(profile, loadKey(profile)).copy(
                        multiplexerOpenMode = settingsRepository.multiplexerOpenModeForHost(profile.id),
                        environmentVariables = hostEnvironment.text(profile.id),
                        hostColorTag = style.colorTag,
                        production = style.production,
                    )
            }
        } else if (copyFromHostId != null) {
            viewModelScope.launch {
                val profile = hostRepository.getById(copyFromHostId) ?: return@launch
                val takenNames = hostRepository.observeAll().first().mapTo(HashSet()) { it.name }
                val copyLabel = getApplication<Application>().getString(R.string.add_server_copy_suffix)
                val style = hostAppearance.styleFor(profile.id)
                _form.value =
                    AddServerForm.copyOf(
                        profile,
                        loadKey(profile),
                        copyHostName(profile.name, copyLabel, takenNames),
                    ).copy(
                        multiplexerOpenMode = settingsRepository.multiplexerOpenModeForHost(profile.id),
                        environmentVariables = hostEnvironment.text(profile.id),
                        hostColorTag = style.colorTag,
                        production = style.production,
                    )
            }
        } else if (!initialHost.isNullOrBlank()) {
            val host = initialHost.trim()
            _form.value =
                _form.value.copy(
                    name = host,
                    host = host,
                    port = (initialPort ?: 22).coerceIn(1, 65535).toString(),
                    username = initialUsername?.trim().orEmpty().ifBlank { _form.value.username },
                )
        }
    }

    private suspend fun loadKey(profile: HostProfile): SshKey? =
        profile.keyId?.let { sshKeyRepository.getById(it) }

    fun updateName(name: String) {
        _form.value = _form.value.copy(name = name)
    }

    fun updateHost(host: String) {
        _form.value = _form.value.copy(host = host.filterNot { it.isWhitespace() })
    }

    fun updatePort(port: String) {
        _form.value = _form.value.copy(port = port)
    }

    fun updateUsername(username: String) {
        _form.value = _form.value.copy(username = username)
    }

    fun updatePassword(password: String) {
        _form.value = _form.value.copy(password = password)
    }

    fun updateKeyPassphrase(passphrase: String) {
        _form.value = _form.value.copy(keyPassphrase = passphrase)
    }

    fun updateGroupName(groupName: String) {
        _form.value = _form.value.copy(groupName = groupName)
    }

    fun selectStoredKey(keyId: Long?) {
        viewModelScope.launch {
            val selected =
                keyId?.let { id ->
                    keys.value.firstOrNull { it.id == id } ?: sshKeyRepository.getById(id)
                }
            val storedPassphrase = selected?.passphrase.orEmpty()
            _form.value =
                _form.value.copy(
                    keyId = keyId,
                    privateKeyPem = selected?.privateKeyPem ?: "",
                    publicKeyOpenSsh = selected?.authPublicKeyOpenSsh() ?: "",
                    keyPassphrase = storedPassphrase,
                    authMethod =
                        if (storedPassphrase.isNotBlank()) AuthMethod.KeyWithPassphrase
                        else _form.value.authMethod,
                )
        }
    }

    fun generateKey(nameHint: String = "") {
        viewModelScope.launch {
            val current = _form.value
            val baseName = if (nameHint.isNotBlank()) nameHint else current.name
            when (val result = sshKeyRepository.generate(baseName, current.keyPassphrase)) {
                is KeyGenerationResult.Success ->
                    _form.value =
                        _form.value.copy(
                            keyId = result.key.id,
                            privateKeyPem = result.key.privateKeyPem,
                            publicKeyOpenSsh = result.key.authPublicKeyOpenSsh(),
                        )
                KeyGenerationResult.Failed ->
                    _errorMessage.emit(getApplication<Application>().getString(R.string.add_server_key_generation_failed))
            }
        }
    }

    fun updateTransport(transport: Transport) {
        val current = _form.value
        val nextAuthMethod =
            when {
                transport == Transport.SSH && current.authMethod == AuthMethod.None ->
                    AuthMethod.Password
                else -> current.authMethod
            }
        _form.value =
            current.copy(
                transport = transport,
                transportId = null,
                authMethod = nextAuthMethod,
                multiplexer = current.multiplexer.takeIf { transport.hostsMultiplexer },
                jumpHostId = current.jumpHostId.takeIf { transport.supportsJumpHost },
            )
    }

    fun updateJumpHost(jumpHostId: Long?) {
        val current = _form.value
        _form.value =
            current.copy(
                jumpHostId = jumpHostId.takeIf { current.transport.supportsJumpHost },
            )
        _testState.value = ConnectionTestState()
    }

    fun selectPluginTransport(transportId: String) {
        val current = _form.value
        _form.value = current.copy(transport = Transport.Plugin, transportId = transportId, multiplexer = null)
        _testState.value = ConnectionTestState()
    }

    fun applyPairingCode(code: String): Boolean {
        val current = _form.value
        val address = transportProvider(current)?.addressFromPairingCode(code) ?: return false
        val hostName = runCatching { URI(address).host }.getOrNull()?.substringBefore('.').orEmpty()
        _form.value =
            current.copy(
                host = address,
                name = current.name.ifBlank { hostName },
            )
        _testState.value = ConnectionTestState()
        return true
    }

    fun savePortForward(index: Int?, forward: PortForward) {
        val forwards = _form.value.portForwards
        _form.value =
            _form.value.copy(
                portForwards =
                    if (index == null || index !in forwards.indices) {
                        forwards + forward
                    } else {
                        forwards.toMutableList().also { it[index] = forward }
                    },
            )
    }

    fun removePortForward(index: Int) {
        val forwards = _form.value.portForwards
        if (index !in forwards.indices) return
        _form.value = _form.value.copy(portForwards = forwards.filterIndexed { i, _ -> i != index })
    }

    fun updateAuthMethod(authMethod: AuthMethod) {
        val current = _form.value
        if (authMethod == AuthMethod.None) {
            _form.value =
                current.copy(transport = Transport.TailscaleSSH, authMethod = AuthMethod.None)
            return
        }
        _form.value = current.copy(authMethod = authMethod)
    }

    fun updateRequireAuthOnConnect(enabled: Boolean) {
        _form.value = _form.value.copy(requireAuthOnConnect = enabled)
    }

    fun updatePostConnectCommand(command: String) {
        _form.value = _form.value.copy(postConnectCommand = command)
    }

    fun updateEnvironmentVariables(value: String) {
        _form.value = _form.value.copy(environmentVariables = value)
    }

    fun updateHostColorTag(tag: HostColorTag) {
        _form.value = _form.value.copy(hostColorTag = tag)
    }

    fun updateHostProduction(production: Boolean) {
        _form.value = _form.value.copy(production = production)
    }

    fun updateMultiplexer(multiplexer: MultiplexerType?) {
        val current = _form.value
        _form.value =
            current.copy(
                multiplexer =
                    multiplexer?.takeIf { current.transport.hostsMultiplexer }
            )
    }

    fun updateMultiplexerOpenMode(mode: MultiplexerOpenMode) {
        _form.value = _form.value.copy(multiplexerOpenMode = mode)
    }

    fun testConnection() {
        val current = _form.value
        if (current.transport == Transport.Plugin) {
            testPluginConnection(current)
            return
        }
        val host = current.host.filterNot { it.isWhitespace() }
        if (host.isBlank()) return
        val username = current.username.trim()
        if (username.isBlank()) return
        _testState.value = ConnectionTestState(status = ConnectionTestStatus.Running)
        viewModelScope.launch {
            var hostKeyError: String? = null
            val result =
                withContext(Dispatchers.IO) {
                    runCatching {
                        val port = current.port.toIntOrNull() ?: 22
                        val policy = HostKeyPolicy { host, port, algorithm, keyBytes ->
                            when (
                                val result = hostKeyStore.check(host, port, algorithm, keyBytes)
                            ) {
                                is HostKeyCheck.Match -> true
                                is HostKeyCheck.Unknown -> {
                                    hostKeyError =
                                        getApplication<Application>()
                                            .getString(R.string.add_server_host_key_unverified)
                                    false
                                }
                                is HostKeyCheck.Changed -> {
                                    hostKeyError =
                                        getApplication<Application>()
                                            .getString(
                                                R.string.add_server_host_key_changed,
                                                result.previousFingerprint,
                                                result.fingerprint,
                                            )
                                    false
                                }
                            }
                        }
                        val jumpHost = resolveJumpHost(current.jumpHostId)
                        NativeSshService(
                            hostKeyPolicy = policy,
                            dialer = TailnetManager.getInstance(getApplication()).network,
                        ).use { nativeSsh ->
                            check(nativeSsh.isAvailable()) {
                                getApplication<Application>()
                                    .getString(R.string.add_server_native_ssh_unavailable)
                            }
                            nativeSsh.connect(
                                host = host,
                                port = port,
                                username = username,
                                authMethod = current.authMethod,
                                password =
                                    if (current.authMethod == AuthMethod.Password) current.password
                                    else "",
                                publicKeyOpenSsh = current.publicKeyOpenSsh,
                                privateKeyPem = current.privateKeyPem,
                                keyPassphrase = current.keyPassphrase,
                                jumpHost = jumpHost,
                            )
                        }
                    }
                }
            _testState.value =
                if (result.isSuccess) {
                    ConnectionTestState(
                        status = ConnectionTestStatus.Success,
                        message =
                            getApplication<Application>()
                                .getString(R.string.add_server_test_connected_message),
                    )
                } else {
                    ConnectionTestState(
                        status = ConnectionTestStatus.Error,
                        message =
                            hostKeyError
                                ?: result.exceptionOrNull()?.message
                                ?: getApplication<Application>()
                                    .getString(R.string.terminal_connection_failed),
                    )
                }
        }
    }

    private fun testPluginConnection(current: AddServerForm) {
        val provider = transportProvider(current) ?: return
        val address = provider.normalizeAddress(current.host) ?: return
        _testState.value = ConnectionTestState(status = ConnectionTestStatus.Running)
        viewModelScope.launch {
            val result = runCatching { provider.test(address) }
            _testState.value =
                result.fold(
                    onSuccess = { message ->
                        ConnectionTestState(status = ConnectionTestStatus.Success, message = message)
                    },
                    onFailure = { error ->
                        ConnectionTestState(
                            status = ConnectionTestStatus.Error,
                            message = error.message ?: "Connection failed",
                        )
                    },
                )
        }
    }

    fun save(onComplete: (Long) -> Unit) {
        val current = _form.value
        if (current.transport == Transport.Plugin) {
            savePluginHost(current, onComplete)
            return
        }
        val host = current.host.filterNot { it.isWhitespace() }
        val port = current.port.toIntOrNull() ?: 22
        if (!current.canSave(null) || host.isBlank()) return
        val username = current.username.trim()
        if (username.isBlank()) return

        viewModelScope.launch {
            val profile =
                HostProfile(
                    id = current.id ?: 0L,
                    name = current.name.trim(),
                    host = host,
                    port = port,
                    username = username,
                    password = current.password,
                    keyId = current.keyId,
                    keyPassphrase = current.keyPassphrase,
                    transport = current.transport,
                    authMethod = current.authMethod,
                    requireAuthOnConnect = current.requireAuthOnConnect,
                    postConnectCommand = current.postConnectCommand.trim().ifBlank { null },
                    multiplexer = current.multiplexer.takeIf { current.transport.hostsMultiplexer },
                    jumpHostId = current.jumpHostId.takeIf { current.transport.supportsJumpHost },
                    portForwards = current.portForwards,
                    groupName = current.groupName.trim(),
                    pinned = current.pinned,
                )
            val savedId = hostRepository.upsert(profile)
            hostEnvironment.setText(savedId, current.environmentVariables)
            hostAppearance.setStyle(
                savedId,
                HostDisplayStyle(
                    colorTag = current.hostColorTag,
                    production = current.production,
                ),
            )
            settingsRepository.setMultiplexerOpenModeForHost(savedId, current.multiplexerOpenMode)
            onComplete(current.id ?: savedId)
        }
    }

    private suspend fun resolveJumpHost(jumpHostId: Long?): SshJumpHost? {
        var nextId = jumpHostId ?: return null
        val chain = mutableListOf<HostProfile>()
        val visited = mutableSetOf<Long>()
        while (visited.add(nextId) && chain.size < 8) {
            val jump = hostRepository.getById(nextId) ?: break
            chain.add(jump)
            nextId = jump.jumpHostId ?: break
        }
        if (chain.isEmpty()) throw IllegalStateException("Jump host no longer exists")
        var host: SshJumpHost? = null
        for (profile in chain.asReversed()) {
            val key = profile.keyId?.let { sshKeyRepository.getById(it) }
            host = SshJumpHost.fromHostProfile(profile, key, host)
        }
        return host
    }

    private fun savePluginHost(current: AddServerForm, onComplete: (Long) -> Unit) {
        val provider = transportProvider(current)
        if (!current.canSave(provider)) return
        val address = provider?.normalizeAddress(current.host) ?: return
        viewModelScope.launch {
            val savedId = hostRepository.upsert(
                HostProfile(
                    id = current.id ?: 0L,
                    name = current.name.trim(),
                    host = address,
                    port = 0,
                    username = "",
                    transport = Transport.Plugin,
                    authMethod = AuthMethod.None,
                    requireAuthOnConnect = current.requireAuthOnConnect,
                    transportId = current.transportId,
                    groupName = current.groupName.trim(),
                    pinned = current.pinned,
                ),
            )
            onComplete(current.id ?: savedId)
        }
    }
}

fun copyHostName(name: String, copyLabel: String, takenNames: Set<String>): String {
    val base = "${name.trim()} $copyLabel".trim()
    if (base !in takenNames) return base
    return generateSequence(2) { it + 1 }.map { "$base $it" }.first { it !in takenNames }
}

data class AddServerForm(
    val id: Long? = null,
    val name: String = "",
    val host: String = "",
    val port: String = "22",
    val username: String = "",
    val password: String = "",
    val keyId: Long? = null,
    val privateKeyPem: String = "",
    val publicKeyOpenSsh: String = "",
    val keyPassphrase: String = "",
    val transport: Transport = Transport.SSH,
    val authMethod: AuthMethod = AuthMethod.Password,
    val requireAuthOnConnect: Boolean = false,
    val postConnectCommand: String = "",
    val environmentVariables: String = "",
    val hostColorTag: HostColorTag = HostColorTag.None,
    val production: Boolean = false,
    val multiplexer: MultiplexerType? = null,
    val multiplexerOpenMode: MultiplexerOpenMode = MultiplexerOpenMode.Reuse,
    val jumpHostId: Long? = null,
    val portForwards: List<PortForward> = emptyList(),
    val transportId: String? = null,
    val groupName: String = "",
    val pinned: Boolean = false,
) {
    companion object {
        fun fromProfile(profile: HostProfile, key: SshKey?): AddServerForm =
            AddServerForm(
                id = profile.id,
                name = profile.name,
                host = profile.host,
                port = profile.port.toString(),
                username = profile.username,
                password = profile.password,
                keyId = profile.keyId,
                privateKeyPem = key?.privateKeyPem ?: "",
                publicKeyOpenSsh = key?.authPublicKeyOpenSsh() ?: "",
                keyPassphrase = profile.keyPassphrase,
                transport = profile.transport,
                authMethod = profile.authMethod,
                requireAuthOnConnect = profile.requireAuthOnConnect,
                postConnectCommand = profile.postConnectCommand.orEmpty(),
                multiplexer = profile.multiplexer,
                jumpHostId = profile.jumpHostId,
                portForwards = profile.portForwards,
                transportId = profile.transportId,
                groupName = profile.groupName,
                pinned = profile.pinned,
            )

        fun copyOf(profile: HostProfile, key: SshKey?, name: String): AddServerForm =
            fromProfile(profile, key).copy(id = null, name = name)
    }
}

fun AddServerForm.canSave(transportProvider: TransportProvider?): Boolean {
    if (transport == Transport.Plugin) return name.isNotBlank() && transportProvider?.normalizeAddress(host) != null
    if (name.isBlank() || host.isBlank() || username.isBlank()) return false
    return when (authMethod) {
        AuthMethod.Key,
        AuthMethod.KeyWithPassphrase -> keyId != null && privateKeyPem.isNotBlank()
        else -> true
    }
}

enum class ConnectionTestStatus {
    Idle,
    Running,
    Success,
    Error,
}

data class ConnectionTestState(
    val status: ConnectionTestStatus = ConnectionTestStatus.Idle,
    val message: String? = null,
)
