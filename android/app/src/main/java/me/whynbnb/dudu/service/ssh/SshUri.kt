package me.whynbnb.dudu.service.ssh

import java.net.URI

/** Parses `ssh://[user@]host[:port]` links into connection targets. */
data class SshLink(val host: String, val port: Int = 22, val username: String = "") {
    companion object {
        fun parse(raw: String?): SshLink? {
            if (raw.isNullOrBlank()) return null
            val uri =
                try {
                    URI(raw.trim())
                } catch (_: Exception) {
                    return null
                }
            if (!uri.scheme.equals("ssh", ignoreCase = true)) return null
            val host = uri.host?.trim()?.takeIf { it.isNotEmpty() } ?: return null
            val port = if (uri.port in 1..65535) uri.port else 22
            val resolvedPort = if (uri.port == -1) 22 else port
            val username = uri.userInfo?.substringBefore(':')?.trim().orEmpty()
            return SshLink(host = host, port = resolvedPort, username = username)
        }
    }
}
