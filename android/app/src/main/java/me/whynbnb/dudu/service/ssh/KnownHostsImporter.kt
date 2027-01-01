package me.whynbnb.dudu.service.ssh

import android.util.Base64

data class ImportedKnownHost(
    val host: String,
    val port: Int,
    val algorithm: String,
    val keyBytes: ByteArray,
)

object KnownHostsImporter {
    fun parse(text: String): List<ImportedKnownHost> {
        val result = mutableListOf<ImportedKnownHost>()
        text.lineSequence().forEach { rawLine ->
            val line = rawLine.trim()
            if (line.isEmpty() || line.startsWith("#")) return@forEach
            val tokens = line.split(Regex("\\s+"))
            if (tokens.size < 3) return@forEach
            var index = 0
            if (tokens[0].startsWith("@")) {
                // Skip certificate authority / revoked markers.
                index = 1
            }
            if (tokens.size < index + 3) return@forEach
            val hostsField = tokens[index]
            val algorithm = tokens[index + 1]
            val keyBase64 = tokens[index + 2]
            val keyBytes = runCatching { Base64.decode(keyBase64, Base64.DEFAULT) }.getOrNull()
                ?: return@forEach
            if (keyBytes.isEmpty()) return@forEach
            hostsField.split(',').forEach { rawHost ->
                val hostToken = rawHost.trim()
                if (hostToken.isEmpty() || hostToken.startsWith("|") || hostToken.any { it == '*' || it == '?' || it == '!' }) {
                    return@forEach
                }
                val (host, port) =
                    if (hostToken.startsWith("[") && hostToken.contains("]")) {
                        val close = hostToken.indexOf(']')
                        val hostPart = hostToken.substring(1, close)
                        val portPart = hostToken.substring(close + 1).removePrefix(":")
                        hostPart to (portPart.toIntOrNull() ?: 22)
                    } else {
                        hostToken to 22
                    }
                if (host.isNotBlank()) {
                    result.add(ImportedKnownHost(host, port, algorithm, keyBytes))
                }
            }
        }
        return result
    }
}
