package me.whynbnb.dudu.service.ssh

import me.whynbnb.dudu.model.PortForward
import me.whynbnb.dudu.model.PortForwardType

data class ImportedSshHost(
    val name: String,
    val host: String,
    val port: Int = 22,
    val username: String = "",
    val proxyJump: String = "",
    val portForwards: List<PortForward> = emptyList(),
    val groupName: String = "",
)

/** Parses Host blocks from an OpenSSH client config file. */
object SshConfigImporter {
    fun parse(text: String): List<ImportedSshHost> {
        val result = mutableListOf<ImportedSshHost>()
        val seen = mutableSetOf<String>()
        var aliases: List<String> = emptyList()
        var hostName = ""
        var user = ""
        var port = 22
        var proxyJump = ""
        var forwards: List<PortForward> = emptyList()
        var inBlock = false

        fun flush() {
            if (!inBlock) return
            for (alias in aliases) {
                val normalizedName = alias.trim()
                if (normalizedName.isEmpty()) continue
                val key = normalizedName.lowercase()
                if (!seen.add(key)) continue
                result.add(
                    ImportedSshHost(
                        name = normalizedName,
                        host = hostName.ifBlank { normalizedName },
                        port = port.coerceIn(1, 65535),
                        username = user,
                        proxyJump = proxyJump,
                        portForwards = forwards,
                    ),
                )
            }
        }

        text.lineSequence().forEach { rawLine ->
            val line = rawLine.substringBefore('#').trim()
            if (line.isEmpty()) return@forEach
            val parts = line.split(Regex("\\s+"), limit = 2)
            val keyword = parts[0].lowercase()
            val value = parts.getOrNull(1)?.trim().orEmpty()
            when (keyword) {
                "host" -> {
                    flush()
                    inBlock = true
                    hostName = ""
                    user = ""
                    port = 22
                    proxyJump = ""
                    forwards = emptyList()
                    aliases =
                        value.split(Regex("\\s+"))
                            .map { it.trim().trim('"') }
                            .filter { it.isNotEmpty() && !it.startsWith("!") && !it.contains('*') && !it.contains('?') }
                    if (aliases.isEmpty()) {
                        inBlock = false
                    }
                }
                "match" -> {
                    flush()
                    inBlock = false
                }
                "hostname" -> if (inBlock) hostName = value.trim('"')
                "user" -> if (inBlock) user = value.trim('"')
                "port" -> if (inBlock) port = value.trim('"').toIntOrNull() ?: 22
                "proxyjump" -> if (inBlock) proxyJump = value
                "localforward" -> if (inBlock) {
                    parseForward(value, PortForwardType.Local)?.let { forwards = forwards + it }
                }
                "remoteforward" -> if (inBlock) {
                    parseForward(value, PortForwardType.Remote)?.let { forwards = forwards + it }
                }
                "dynamicforward" -> if (inBlock) {
                    parseDynamicForward(value)?.let { forwards = forwards + it }
                }
            }
        }
        flush()
        return result
    }

    private fun parseForward(value: String, type: PortForwardType): PortForward? {
        val parts = value.trim().split(Regex("\\s+"))
        if (parts.size < 2) return null
        val bindPort = parts[0].substringAfterLast(':').toIntOrNull() ?: return null
        if (bindPort !in 1..65535) return null
        val target = parts[1]
        if (target.startsWith("/")) return null
        val colon = target.lastIndexOf(':')
        if (colon <= 0) return null
        val targetHost = target.substring(0, colon).trim('[', ']').trim()
        val targetPort = target.substring(colon + 1).toIntOrNull() ?: return null
        if (targetHost.isEmpty() || targetPort !in 1..65535) return null
        return if (type == PortForwardType.Local) {
            if (bindPort < PortForward.MIN_UNPRIVILEGED_PORT) return null
            PortForward(
                type = PortForwardType.Local,
                localPort = bindPort,
                destinationHost = targetHost,
                remotePort = targetPort,
            )
        } else {
            PortForward(
                type = PortForwardType.Remote,
                localPort = targetPort,
                destinationHost = targetHost,
                remotePort = bindPort,
            )
        }
    }

    private fun parseDynamicForward(value: String): PortForward? {
        val token = value.trim().split(Regex("\\s+")).firstOrNull() ?: return null
        val port = token.substringAfterLast(':').toIntOrNull() ?: return null
        if (port !in PortForward.MIN_UNPRIVILEGED_PORT..65535) return null
        return PortForward(
            type = PortForwardType.Dynamic,
            localPort = port,
            destinationHost = "",
            remotePort = 0,
        )
    }
}
