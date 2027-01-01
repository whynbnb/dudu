package me.whynbnb.dudu.ui.screens.Keys

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.room.withTransaction
import me.whynbnb.dudu.R
import me.whynbnb.dudu.data.db.AppDatabase
import me.whynbnb.dudu.data.repository.HostRepository
import me.whynbnb.dudu.data.repository.CertificateResult
import me.whynbnb.dudu.data.repository.ImportResult
import me.whynbnb.dudu.data.repository.KeyGenerationResult
import me.whynbnb.dudu.data.repository.RenameResult
import me.whynbnb.dudu.data.repository.SettingsRepository
import me.whynbnb.dudu.data.repository.SshKeyRepository
import me.whynbnb.dudu.model.AuthMethod
import me.whynbnb.dudu.model.HostProfile
import me.whynbnb.dudu.model.SshKey
import me.whynbnb.dudu.model.Transport
import me.whynbnb.dudu.service.ssh.BatchCommandRunner
import me.whynbnb.dudu.service.ssh.KeyAuditReport
import me.whynbnb.dudu.service.ssh.PublicKeyInstallResult
import me.whynbnb.dudu.service.ssh.SshJumpHost
import me.whynbnb.dudu.service.ssh.SshKeyAudit
import me.whynbnb.dudu.service.ssh.SshPublicKeyInstaller
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class KeysViewModel(application: Application) : AndroidViewModel(application) {
    companion object {
        fun factory(application: Application): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    if (modelClass.isAssignableFrom(KeysViewModel::class.java)) {
                        @Suppress("UNCHECKED_CAST")
                        return KeysViewModel(application) as T
                    }
                    throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
                }
            }
    }

    private val db = AppDatabase.getInstance(application)
    private val sshKeyRepository = SshKeyRepository(db.sshKeyDao())
    private val hostRepository = HostRepository(db.hostProfileDao())
    private val settingsRepository = SettingsRepository.getInstance(application)

    val state: StateFlow<KeysUiState> =
        combine(
            sshKeyRepository.observeAll(),
            hostRepository.observeKeyUsageCounts(),
            hostRepository.observeAll(),
        ) { keys, usage, hosts ->
            val now = System.currentTimeMillis()
            KeysUiState(
                keys =
                    keys.map { key ->
                        KeyListItem(
                            key = key,
                            usedByServers = usage[key.id] ?: 0,
                            audit = SshKeyAudit.audit(key.publicKeyOpenSsh, key.createdAtEpochMs, now),
                        )
                    },
                hosts =
                    hosts.filter {
                        it.transport != Transport.LocalShell && it.transport != Transport.Plugin
                    },
            )
        }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000),
                initialValue = KeysUiState(),
            )

    private val _events = MutableSharedFlow<KeysEvent>(extraBufferCapacity = 8)
    val events = _events.asSharedFlow()

    fun generate(nameHint: String, passphrase: String = "") {
        viewModelScope.launch {
            when (val result = sshKeyRepository.generate(nameHint, passphrase)) {
                is KeyGenerationResult.Success ->
                    _events.emit(KeysEvent.Generated(result.key.name))
                KeyGenerationResult.Failed ->
                    _events.emit(
                        KeysEvent.GenerateFailed(
                            getApplication<Application>()
                                .getString(R.string.add_server_key_generation_failed)
                        )
                    )
            }
        }
    }

    fun import(nameHint: String, privateKeyPem: String, passphrase: String = "") {
        viewModelScope.launch {
            val event =
                when (val result = sshKeyRepository.import(nameHint, privateKeyPem, passphrase)) {
                    is ImportResult.Success ->
                        KeysEvent.Imported(result.key.name, result.publicKeyDerived)
                    ImportResult.Blank ->
                        KeysEvent.ImportFailed(
                            getApplication<Application>()
                                .getString(R.string.keys_error_paste_first)
                        )
                    ImportResult.NotAPrivateKey ->
                        KeysEvent.ImportFailed(
                            getApplication<Application>()
                                .getString(R.string.keys_error_not_a_private_key)
                        )
                    ImportResult.PpkEncrypted ->
                        KeysEvent.ImportFailed(
                            getApplication<Application>()
                                .getString(R.string.keys_error_ppk_encrypted)
                        )
                    ImportResult.PpkUnsupported ->
                        KeysEvent.ImportFailed(
                            getApplication<Application>()
                                .getString(R.string.keys_error_ppk_unsupported)
                        )
                }
            _events.emit(event)
        }
    }

    fun setCertificate(id: Long, certificate: String) {
        viewModelScope.launch {
            val event =
                when (sshKeyRepository.setCertificate(id, certificate)) {
                    CertificateResult.Success ->
                        KeysEvent.CertificateUpdated(certificate.isBlank())
                    CertificateResult.Invalid ->
                        KeysEvent.CertificateFailed(
                            getApplication<Application>()
                                .getString(R.string.keys_certificate_invalid)
                        )
                }
            _events.emit(event)
        }
    }

    fun rename(id: Long, newName: String) {
        viewModelScope.launch {
            val event =
                when (sshKeyRepository.rename(id, newName)) {
                    RenameResult.Success -> KeysEvent.Renamed
                    RenameResult.Blank ->
                        KeysEvent.RenameFailed(
                            getApplication<Application>()
                                .getString(R.string.keys_error_name_empty)
                        )
                    RenameResult.NameTaken ->
                        KeysEvent.RenameFailed(
                            getApplication<Application>()
                                .getString(R.string.keys_error_name_taken, newName.trim())
                        )
                }
            _events.emit(event)
        }
    }

    fun delete(id: Long) {
        viewModelScope.launch {
            db.withTransaction {
                hostRepository.clearKeyReference(id)
                sshKeyRepository.deleteById(id)
            }
            _events.emit(KeysEvent.Deleted)
        }
    }

    fun installKey(hostId: Long, keyId: Long) {
        viewModelScope.launch {
            val app = getApplication<Application>()
            val key = sshKeyRepository.getById(keyId)
            val host = hostRepository.getById(hostId)
            if (key == null || host == null) {
                _events.emit(
                    KeysEvent.InstallFailed(app.getString(R.string.keys_install_missing))
                )
                return@launch
            }
            val command = SshPublicKeyInstaller.installCommand(key.publicKeyOpenSsh)
            if (command == null) {
                _events.emit(
                    KeysEvent.InstallFailed(app.getString(R.string.keys_install_no_public_key))
                )
                return@launch
            }
            val outcome =
                withContext(Dispatchers.IO) {
                    val hostKey = host.keyId?.let { sshKeyRepository.getById(it) }
                    val jump = resolveJumpHost(host)
                    BatchCommandRunner.run(
                        context = app,
                        host = host,
                        key = hostKey,
                        jumpHost = jump,
                        command = command,
                        ipv4Only = settingsRepository.ipv4Only.value,
                    )
                }
            val result = SshPublicKeyInstaller.parseResult(outcome.output)
            val event =
                when {
                    result != null ->
                        KeysEvent.Installed(
                            keyName = key.name,
                            hostName = host.name,
                            alreadyPresent = result == PublicKeyInstallResult.AlreadyPresent,
                        )
                    outcome.error != null -> KeysEvent.InstallFailed(outcome.error)
                    outcome.exitCode != null && outcome.exitCode != 0 ->
                        KeysEvent.InstallFailed(
                            app.getString(R.string.keys_install_exit_code, outcome.exitCode)
                        )
                    else ->
                        KeysEvent.InstallFailed(
                            app.getString(R.string.keys_install_unexpected_output)
                        )
                }
            _events.emit(event)
        }
    }

    fun rotateKey(id: Long) {
        viewModelScope.launch {
            val app = getApplication<Application>()
            val oldKey = sshKeyRepository.getById(id)
            if (oldKey == null) {
                _events.emit(
                    KeysEvent.RotateFailed(app.getString(R.string.keys_audit_key_missing))
                )
                return@launch
            }
            when (val generated = sshKeyRepository.generate("${oldKey.name}-rotated", "")) {
                KeyGenerationResult.Failed ->
                    _events.emit(
                        KeysEvent.RotateFailed(app.getString(R.string.add_server_key_generation_failed))
                    )
                is KeyGenerationResult.Success -> {
                    val newKey = generated.key
                    val affected = hostRepository.getAll().filter { it.keyId == id }
                    runCatching {
                        db.withTransaction {
                            affected.forEach { host ->
                                hostRepository.upsert(
                                    host.copy(
                                        keyId = newKey.id,
                                        keyPassphrase = "",
                                        authMethod =
                                            if (
                                                host.authMethod == AuthMethod.Key ||
                                                    host.authMethod == AuthMethod.KeyWithPassphrase
                                            ) {
                                                AuthMethod.Key
                                            } else {
                                                host.authMethod
                                            },
                                    )
                                )
                            }
                            sshKeyRepository.deleteById(id)
                        }
                    }.onSuccess {
                        _events.emit(
                            KeysEvent.Rotated(
                                oldName = oldKey.name,
                                newName = newKey.name,
                                updatedHosts = affected.size,
                            )
                        )
                    }.onFailure { error ->
                        runCatching { sshKeyRepository.deleteById(newKey.id) }
                        _events.emit(
                            KeysEvent.RotateFailed(
                                error.message ?: app.getString(R.string.keys_audit_rotate_failed)
                            )
                        )
                    }
                }
            }
        }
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
}

data class KeysUiState(
    val keys: List<KeyListItem> = emptyList(),
    val hosts: List<HostProfile> = emptyList(),
)

data class KeyListItem(
    val key: SshKey,
    val usedByServers: Int,
    val audit: KeyAuditReport = KeyAuditReport(emptyList()),
)

sealed interface KeysEvent {
    data class Generated(val name: String) : KeysEvent

    data class Imported(val name: String, val publicKeyDerived: Boolean) : KeysEvent

    data class ImportFailed(val message: String) : KeysEvent

    data class GenerateFailed(val message: String) : KeysEvent

    data class CertificateUpdated(val removed: Boolean) : KeysEvent

    data class CertificateFailed(val message: String) : KeysEvent

    data object Renamed : KeysEvent

    data class RenameFailed(val message: String) : KeysEvent

    data class Installed(
        val keyName: String,
        val hostName: String,
        val alreadyPresent: Boolean,
    ) : KeysEvent

    data class InstallFailed(val message: String) : KeysEvent

    data class Rotated(val oldName: String, val newName: String, val updatedHosts: Int) :
        KeysEvent

    data class RotateFailed(val message: String) : KeysEvent

    data object Deleted : KeysEvent
}
