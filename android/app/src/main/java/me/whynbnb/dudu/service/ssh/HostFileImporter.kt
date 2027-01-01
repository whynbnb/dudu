package me.whynbnb.dudu.service.ssh

/** Imports hosts from CSV exports and PuTTY registry session exports. */
object HostFileImporter {
    fun import(text: String): List<ImportedSshHost> {
        if (text.isBlank()) return emptyList()
        return if (looksLikePuttyRegistry(text)) parsePuttyRegistry(text) else parseCsv(text)
    }

    fun parseCsv(text: String): List<ImportedSshHost> {
        val rows = parseCsvRows(text)
            .filter { row -> row.any { it.isNotBlank() } && !row.first().trim().startsWith("#") }
        if (rows.isEmpty()) return emptyList()
        val first = rows.first().map { it.trim().lowercase() }
        val headerHostIndex =
            first.indexOfFirst { it in setOf("host", "hostname", "address", "server", "ip") }
        val header =
            if (headerHostIndex >= 0) {
                CsvHeader(
                    host = headerHostIndex,
                    port = first.indexOfFirst { it == "port" },
                    user = first.indexOfFirst { it in setOf("user", "username", "login") },
                    name = first.indexOfFirst { it in setOf("name", "label", "alias") },
                    jump = first.indexOfFirst { it in setOf("jump", "proxyjump", "jump_host") },
                    group = first.indexOfFirst { it in setOf("group", "groupname", "group_name") },
                )
            } else {
                CsvHeader(host = 0, port = 1, user = 2, name = -1, jump = -1, group = -1)
            }
        val dataRows = if (headerHostIndex >= 0) rows.drop(1) else rows
        val seen = mutableSetOf<String>()
        val result = mutableListOf<ImportedSshHost>()
        for (row in dataRows) {
            val hostValue = row.getOrNull(header.host)?.trim().orEmpty()
            if (hostValue.isEmpty()) continue
            val port =
                row.getOrNull(header.port)
                    ?.trim()
                    ?.toIntOrNull()
                    ?.takeIf { it in 1..65535 }
                    ?: 22
            val username =
                row.getOrNull(header.user)?.trim().orEmpty().ifBlank { "root" }
            val name =
                row.getOrNull(header.name)?.trim().orEmpty().ifBlank { hostValue }
            if (!seen.add(name.lowercase())) continue
            var parsedHost = hostValue
            var parsedUser = username
            if (headerHostIndex < 0 && hostValue.contains('@') && row.size <= 2) {
                parsedUser = hostValue.substringBefore('@')
                parsedHost = hostValue.substringAfter('@')
            }
            result +=
                ImportedSshHost(
                    name = name,
                    host = parsedHost,
                    port = port,
                    username = parsedUser,
                    proxyJump = row.getOrNull(header.jump)?.trim().orEmpty(),
                    groupName = row.getOrNull(header.group)?.trim().orEmpty(),
                )
        }
        return result
    }

    fun parsePuttyRegistry(text: String): List<ImportedSshHost> {
        val result = mutableListOf<ImportedSshHost>()
        val seen = mutableSetOf<String>()
        var currentName: String? = null
        var hostName = ""
        var userName = ""
        var port = 22
        var protocol = "ssh"

        fun flush() {
            val name = currentName?.trim().orEmpty()
            if (name.isEmpty()) return
            if (protocol.isNotBlank() && protocol != "ssh") return
            val host = hostName.trim().ifBlank { name }
            if (!seen.add(name.lowercase())) return
            result +=
                ImportedSshHost(
                    name = name,
                    host = host,
                    port = port.coerceIn(1, 65535),
                    username = userName.trim().ifBlank { "root" },
                )
        }

        text.replace("\r\n", "\n").split('\n').forEach { rawLine ->
            val line = rawLine.trim()
            if (line.startsWith("[") && line.endsWith("]")) {
                val keyPath = line.substring(1, line.length - 1)
                val marker = "\\Sessions\\"
                if (keyPath.contains(marker) && keyPath.contains("PuTTY", ignoreCase = true)) {
                    flush()
                    currentName = keyPath.substringAfter(marker).trim()
                    hostName = ""
                    userName = ""
                    port = 22
                    protocol = "ssh"
                } else if (keyPath.contains("PuTTY\\Sessions", ignoreCase = true)) {
                    flush()
                    currentName = null
                }
                return@forEach
            }
            if (currentName == null) return@forEach
            val separator = line.indexOf('=')
            if (separator <= 0) return@forEach
            val key = line.substring(0, separator).trim().trim('"')
            val value = line.substring(separator + 1).trim()
            when (key) {
                "HostName" -> hostName = unquoteRegistry(value)
                "UserName" -> userName = unquoteRegistry(value)
                "Protocol" -> protocol = unquoteRegistry(value)
                "PortNumber" -> {
                    val raw = value.removePrefix("dword:").trim()
                    port = raw.toIntOrNull(16) ?: port
                }
            }
        }
        flush()
        return result
    }

    private fun looksLikePuttyRegistry(text: String): Boolean =
        text.contains("Windows Registry Editor", ignoreCase = true) ||
            (text.contains("[HKEY", ignoreCase = true) &&
                text.contains("PuTTY\\Sessions", ignoreCase = true))

    private fun unquoteRegistry(value: String): String {
        val trimmed = value.trim()
        if (trimmed.length < 2 || !trimmed.startsWith("\"") || !trimmed.endsWith("\"")) {
            return trimmed
        }
        return trimmed
            .substring(1, trimmed.length - 1)
            .replace("\\\\", "\\")
            .replace("\\\"", "\"")
    }

    private fun parseCsvRows(text: String): List<List<String>> {
        val rows = mutableListOf<List<String>>()
        val row = mutableListOf<String>()
        val field = StringBuilder()
        var inQuotes = false
        var index = 0
        val normalized = text.replace("\r\n", "\n").replace('\r', '\n')
        while (index < normalized.length) {
            val char = normalized[index]
            when {
                inQuotes && char == '"' && index + 1 < normalized.length && normalized[index + 1] == '"' -> {
                    field.append('"')
                    index += 1
                }
                char == '"' -> inQuotes = !inQuotes
                char == ',' && !inQuotes -> {
                    row += field.toString()
                    field.setLength(0)
                }
                char == '\n' && !inQuotes -> {
                    row += field.toString()
                    field.setLength(0)
                    if (row.any { it.isNotBlank() }) rows += row.toList()
                    row.clear()
                }
                else -> field.append(char)
            }
            index += 1
        }
        if (field.isNotEmpty() || row.isNotEmpty()) {
            row += field.toString()
            if (row.any { it.isNotBlank() }) rows += row.toList()
        }
        return rows
    }

    private data class CsvHeader(
        val host: Int,
        val port: Int,
        val user: Int,
        val name: Int,
        val jump: Int,
        val group: Int,
    )
}
