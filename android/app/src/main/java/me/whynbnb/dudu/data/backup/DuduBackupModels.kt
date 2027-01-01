package me.whynbnb.dudu.data.backup

import me.whynbnb.dudu.model.AuthMethod
import me.whynbnb.dudu.model.HostProfile
import me.whynbnb.dudu.model.MultiplexerType
import me.whynbnb.dudu.model.PortForward
import me.whynbnb.dudu.model.SshKey
import me.whynbnb.dudu.model.Transport

const val DUDU_BACKUP_EXTENSION = "dudu-backup"
const val DUDU_BACKUP_MIME_TYPE = "application/octet-stream"

class BackupFormatException(message: String) : Exception(message)

class InvalidBackupPassphraseException : Exception("Invalid backup passphrase")

class BackupMasterKeyRequiredException : Exception("Backup master key is required")

enum class BackupPreferenceType {
    String,
    Boolean,
    Int,
    Long,
    Float,
    StringSet,
}

data class BackupPreference(
    val key: String,
    val type: BackupPreferenceType,
    val stringValue: String? = null,
    val booleanValue: Boolean? = null,
    val intValue: Int? = null,
    val longValue: Long? = null,
    val floatValue: Float? = null,
    val stringSetValue: List<String> = emptyList(),
)

data class BackupPreferenceFile(
    val name: String,
    val entries: List<BackupPreference>,
)

data class BackupPayload(
    val keys: List<BackupSshKey>,
    val hosts: List<BackupHostProfile>,
    val preferences: List<BackupPreferenceFile> = emptyList(),
) {
    fun toEntities(): Pair<List<SshKey>, List<HostProfile>> =
        keys.map { it.toEntity() } to hosts.map { it.toEntity() }
}

data class BackupSshKey(
    val id: Long,
    val name: String,
    val algorithm: String,
    val privateKeyPem: String,
    val publicKeyOpenSsh: String,
    val createdAtEpochMs: Long,
    val passphrase: String = "",
    val certificateOpenSsh: String = "",
) {
    fun toEntity(idOverride: Long = id): SshKey = SshKey(
        id = idOverride,
        name = name,
        algorithm = algorithm,
        privateKeyPem = privateKeyPem,
        publicKeyOpenSsh = publicKeyOpenSsh,
        createdAtEpochMs = createdAtEpochMs,
        passphrase = passphrase,
        certificateOpenSsh = certificateOpenSsh,
    )

    companion object {
        fun fromEntity(key: SshKey): BackupSshKey = BackupSshKey(
            id = key.id,
            name = key.name,
            algorithm = key.algorithm,
            privateKeyPem = key.privateKeyPem,
            publicKeyOpenSsh = key.publicKeyOpenSsh,
            createdAtEpochMs = key.createdAtEpochMs,
            passphrase = key.passphrase,
            certificateOpenSsh = key.certificateOpenSsh,
        )
    }
}

data class BackupHostProfile(
    val id: Long,
    val name: String,
    val host: String,
    val port: Int,
    val username: String,
    val password: String,
    val keyId: Long?,
    val keyPassphrase: String,
    val transport: Transport,
    val authMethod: AuthMethod,
    val requireAuthOnConnect: Boolean,
    val postConnectCommand: String?,
    val multiplexer: MultiplexerType?,
    val jumpHostId: Long? = null,
    val transportId: String? = null,
    val portForwards: List<PortForward> = emptyList(),
    val groupName: String = "",
    val pinned: Boolean = false,
) {
    fun toEntity(
        idOverride: Long = id,
        keyIdOverride: Long? = keyId,
    ): HostProfile = HostProfile(
        id = idOverride,
        name = name,
        host = host,
        port = port,
        username = username,
        password = password,
        keyId = keyIdOverride,
        keyPassphrase = keyPassphrase,
        transport = transport,
        authMethod = authMethod,
        requireAuthOnConnect = requireAuthOnConnect,
        postConnectCommand = postConnectCommand,
        multiplexer = multiplexer,
        jumpHostId = jumpHostId,
        portForwards = portForwards,
        transportId = transportId,
        groupName = groupName,
        pinned = pinned,
    )

    companion object {
        fun fromEntity(host: HostProfile): BackupHostProfile = BackupHostProfile(
            id = host.id,
            name = host.name,
            host = host.host,
            port = host.port,
            username = host.username,
            password = host.password,
            keyId = host.keyId,
            keyPassphrase = host.keyPassphrase,
            transport = host.transport,
            authMethod = host.authMethod,
            requireAuthOnConnect = host.requireAuthOnConnect,
            postConnectCommand = host.postConnectCommand,
            multiplexer = host.multiplexer,
            jumpHostId = host.jumpHostId,
            transportId = host.transportId,
            portForwards = host.portForwards,
            groupName = host.groupName,
            pinned = host.pinned,
        )
    }
}
