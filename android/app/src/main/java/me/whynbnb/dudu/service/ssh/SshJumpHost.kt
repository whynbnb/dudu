package me.whynbnb.dudu.service.ssh

import me.whynbnb.dudu.model.AuthMethod
import me.whynbnb.dudu.model.HostProfile
import me.whynbnb.dudu.model.SshKey
import me.whynbnb.dudu.model.authPublicKeyOpenSsh

data class SshJumpHost(
    val host: String,
    val port: Int,
    val username: String,
    val authMethod: AuthMethod,
    val password: String = "",
    val publicKeyOpenSsh: String = "",
    val privateKeyPem: String = "",
    val keyPassphrase: String = "",
    val parent: SshJumpHost? = null,
) {
    companion object {
        fun fromHostProfile(
            profile: HostProfile,
            key: SshKey?,
            parent: SshJumpHost? = null,
        ): SshJumpHost = SshJumpHost(
            host = profile.host,
            port = profile.port,
            username = profile.username,
            authMethod = profile.authMethod,
            password = if (profile.authMethod == AuthMethod.Password) profile.password else "",
            publicKeyOpenSsh = key?.authPublicKeyOpenSsh().orEmpty(),
            privateKeyPem = key?.privateKeyPem.orEmpty(),
            keyPassphrase = profile.keyPassphrase,
            parent = parent,
        )
    }
}
