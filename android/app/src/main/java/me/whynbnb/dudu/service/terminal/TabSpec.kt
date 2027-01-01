package me.whynbnb.dudu.service.terminal

import me.whynbnb.dudu.model.AuthMethod
import me.whynbnb.dudu.model.HostProfile
import me.whynbnb.dudu.model.MultiplexerType
import me.whynbnb.dudu.model.Transport
import me.whynbnb.dudu.plugin.Registry
import me.whynbnb.dudu.plugin.api.MultiplexerProvider
import me.whynbnb.dudu.service.ssh.SshJumpHost

data class TabSpec(
    val hostId: Long? = null,
    val displayName: String = "",
    val host: String = "",
    val port: Int = 22,
    val username: String = "",
    val password: String = "",
    val authMethod: AuthMethod = AuthMethod.Password,
    val publicKeyOpenSsh: String = "",
    val privateKeyPem: String = "",
    val keyPassphrase: String = "",
    val transport: Transport = Transport.SSH,
    val postConnectCommand: String? = null,
    val multiplexer: MultiplexerType? = null,
    val multiplexerSessionName: String? = null,
    val multiplexerCreateIfMissing: Boolean = true,
    /** True when the session name was chosen automatically instead of from an explicit target. */
    val multiplexerSessionAuto: Boolean = false,
    /** Host preference: create a new independent session instead of reusing an existing one. */
    val multiplexerNewOnOpen: Boolean = false,
    val jumpHost: SshJumpHost? = null,
    val transportId: String? = null,
    val transportTarget: TransportTarget? = null,
) {
    val attachedTargetHint: String?
        get() = transportTarget?.takeUnless { it.creates }?.value

    val sessionKey: String
        get() =
            when (transport) {
                Transport.LocalShell -> "local-shell"
                else -> hostId?.let { "host:$it" } ?: "${transport.name}:$username@$host:$port"
            }

    val notificationLabel: String
        get() {
            if (transport == Transport.LocalShell) {
                return displayName.takeIf { it.isNotBlank() } ?: "local shell"
            }
            val target = transport.endpoint(username, host, port)
            return if (displayName.isNotBlank()) "$displayName  ·  $target" else target
        }

    val tabLabel: String
        get() =
            when (transport) {
                Transport.LocalShell -> displayName.takeIf { it.isNotBlank() } ?: "local shell"
                else -> displayName.takeIf { it.isNotBlank() } ?: if (transport.needsUsername) "$username@$host" else host
            }

    val usesRuntimeMultiplexer: Boolean
        get() = multiplexer != null && transport.hostsMultiplexer

    fun withTarget(target: String, creates: Boolean): TabSpec =
        if (transportId != null) {
            copy(transportTarget = TransportTarget(target, creates))
        } else {
            copy(
                multiplexerSessionName = target,
                multiplexerCreateIfMissing = creates,
                multiplexerSessionAuto = false,
                multiplexerNewOnOpen = false,
            )
        }

    companion object {
        fun fromHostProfile(
            host: HostProfile,
            multiplexers: Registry<MultiplexerProvider>,
            publicKeyOpenSsh: String = "",
            privateKeyPem: String = "",
            keyPassphrase: String = "",
            jumpHost: SshJumpHost? = null,
        ): TabSpec = TabSpec(
            hostId = host.id,
            displayName = host.name,
            host = host.host,
            port = host.port,
            username = host.username,
            password = host.password,
            authMethod = host.authMethod,
            publicKeyOpenSsh = publicKeyOpenSsh,
            privateKeyPem = privateKeyPem,
            keyPassphrase = keyPassphrase,
            transport = host.transport,
            postConnectCommand = host.postConnectCommand,
            transportId = host.transportId,
            multiplexer = host.multiplexer?.takeIf { host.transport.hostsMultiplexer && multiplexers[it.id] != null },
            jumpHost = jumpHost,
        )
    }
}

data class TransportTarget(
    val value: String,
    val creates: Boolean = false,
)
