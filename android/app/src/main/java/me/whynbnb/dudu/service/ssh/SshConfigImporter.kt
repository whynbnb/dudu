package me.whynbnb.dudu.service.ssh

data class ImportedSshHost(
    val name: String,
    val host: String,
    val port: Int = 22,
    val username: String = "",
)

/** Parses simple Host blocks from an OpenSSH client config file. */
object SshConfigImporter {
    fun parse(text: String): List<ImportedSshHost> {
        val result = mutableListOf<ImportedSshHost>()
        val seen = mutableSetOf<String>()
        var aliases: List<String> = emptyList()
        var hostName = ""
        var user = ""
        var port = 22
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
            }
        }
        flush()
        return result
    }
}
