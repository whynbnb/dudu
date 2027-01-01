package me.whynbnb.dudu.service.ssh

import android.content.SharedPreferences
import android.util.Base64
import java.security.MessageDigest

class HostKeyStore(
    private val prefs: SharedPreferences,
) {
    companion object {
        const val PREFS_NAME = "host_keys"
    }

    fun loadKey(host: String, port: Int, algorithm: String): ByteArray? {
        val encoded = prefs.getString(key(host, port, algorithm), null) ?: return null
        return Base64.decode(encoded, Base64.NO_WRAP)
    }

    fun saveKey(host: String, port: Int, algorithm: String, keyBytes: ByteArray) {
        val encoded = Base64.encodeToString(keyBytes, Base64.NO_WRAP)
        prefs.edit().putString(key(host, port, algorithm), encoded).apply()
    }

    fun list(): List<KnownHostEntry> =
        prefs.all.mapNotNull { (rawKey, value) ->
            val encoded = value as? String ?: return@mapNotNull null
            val algorithm = rawKey.substringAfterLast(':')
            val rest = rawKey.substringBeforeLast(':', missingDelimiterValue = "")
            val portText = rest.substringAfterLast(':')
            val host = rest.substringBeforeLast(':', missingDelimiterValue = "")
            val port = portText.toIntOrNull() ?: return@mapNotNull null
            if (host.isBlank() || algorithm.isBlank()) return@mapNotNull null
            val bytes = runCatching { Base64.decode(encoded, Base64.NO_WRAP) }.getOrNull()
                ?: return@mapNotNull null
            KnownHostEntry(
                host = host,
                port = port,
                algorithm = algorithm,
                fingerprint = fingerprintSha256(bytes),
            )
        }.sortedWith(compareBy({ it.host }, { it.port }, { it.algorithm }))

    fun delete(entry: KnownHostEntry) {
        prefs.edit().remove(key(entry.host, entry.port, entry.algorithm)).apply()
    }

    fun check(
        host: String,
        port: Int,
        algorithm: String,
        keyBytes: ByteArray,
    ): HostKeyCheck {
        val existing = loadKey(host, port, algorithm)
        return when {
            existing == null -> HostKeyCheck.Unknown(fingerprint = fingerprintSha256(keyBytes))
            existing.contentEquals(keyBytes) -> HostKeyCheck.Match
            else ->
                HostKeyCheck.Changed(
                    previousFingerprint = fingerprintSha256(existing),
                    fingerprint = fingerprintSha256(keyBytes),
                )
        }
    }

    private fun key(host: String, port: Int, algorithm: String): String =
        "$host:$port:$algorithm"

    private fun fingerprintSha256(keyBytes: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(keyBytes)
        val encoded = Base64.encodeToString(digest, Base64.NO_WRAP or Base64.NO_PADDING)
        return "SHA256:$encoded"
    }
}

data class KnownHostEntry(
    val host: String,
    val port: Int,
    val algorithm: String,
    val fingerprint: String,
)

sealed interface HostKeyCheck {
    data object Match : HostKeyCheck
    data class Unknown(val fingerprint: String) : HostKeyCheck
    data class Changed(
        val previousFingerprint: String,
        val fingerprint: String,
    ) : HostKeyCheck
}
