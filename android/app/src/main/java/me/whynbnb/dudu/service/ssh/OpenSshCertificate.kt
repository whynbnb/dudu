package me.whynbnb.dudu.service.ssh

import android.util.Base64
import java.nio.ByteBuffer
import java.nio.ByteOrder

data class OpenSshCertificateInfo(
    val keyType: String,
    val keyId: String,
    val principals: List<String>,
    val certType: String,
    val serial: Long,
    val validAfterEpochSeconds: Long,
    val validBeforeEpochSeconds: Long?,
) {
    fun isExpired(nowEpochSeconds: Long = System.currentTimeMillis() / 1000L): Boolean =
        validBeforeEpochSeconds != null && validBeforeEpochSeconds <= nowEpochSeconds

    fun isNotYetValid(nowEpochSeconds: Long = System.currentTimeMillis() / 1000L): Boolean =
        validAfterEpochSeconds > nowEpochSeconds
}

/** Helpers for OpenSSH user certificate public key lines (id_ed25519-cert.pub). */
object OpenSshCertificate {
    private const val CERT_SUFFIX = "-cert-v01@openssh.com"

    /** Returns a compact `type base64` line, or null when [raw] is not a certificate. */
    fun normalize(raw: String): String? {
        val line =
            raw.lineSequence()
                .map { it.trim() }
                .firstOrNull { it.isNotEmpty() && !it.startsWith("#") }
                ?: return null
        val tokens = line.split(Regex("\\s+"))
        if (tokens.size < 2) return null
        val type = tokens[0]
        if (!type.endsWith(CERT_SUFFIX)) return null
        val keyData = tokens[1]
        if (keyData.isEmpty()) return null
        return "$type $keyData"
    }

    fun parseInfo(raw: String): OpenSshCertificateInfo? {
        val normalized = normalize(raw) ?: return null
        val tokens = normalized.split(' ')
        val type = tokens[0]
        val blob =
            runCatching { Base64.decode(tokens[1], Base64.DEFAULT) }.getOrNull()
                ?: return null
        return runCatching { parseBlob(type, blob) }.getOrNull()
    }

    private fun parseBlob(type: String, blob: ByteArray): OpenSshCertificateInfo? {
        val reader = CertReader(blob)
        val blobType = reader.readString() ?: return null
        if (blobType != type) return null
        reader.readString() ?: return null // nonce
        when {
            type.startsWith("ssh-rsa-cert") -> {
                reader.skipString() ?: return null
                reader.skipString() ?: return null
            }
            type.startsWith("ssh-dss-cert") -> {
                repeat(4) { if (reader.skipString() == null) return null }
            }
            type.startsWith("ecdsa-") -> {
                reader.skipString() ?: return null
                reader.skipString() ?: return null
            }
            type.startsWith("sk-ecdsa-") -> {
                repeat(3) { if (reader.skipString() == null) return null }
            }
            type.startsWith("ssh-ed25519-cert") -> {
                reader.skipString() ?: return null
            }
            type.startsWith("sk-ssh-ed25519-cert") -> {
                repeat(2) { if (reader.skipString() == null) return null }
            }
            else -> return null
        }
        val serial = reader.readU64() ?: return null
        val certTypeCode = reader.readU32() ?: return null
        val keyId = reader.readString() ?: return null
        val principalCount = reader.readU32() ?: return null
        if (principalCount > 1024) return null
        val principals = mutableListOf<String>()
        repeat(principalCount.toInt()) {
            principals.add(reader.readString() ?: return null)
        }
        val validAfter = reader.readU64() ?: return null
        val validBeforeRaw = reader.readU64() ?: return null
        val validBefore =
            if (validBeforeRaw == -1L || validBeforeRaw == Long.MAX_VALUE) null else validBeforeRaw
        val certType =
            when (certTypeCode) {
                1L -> "user"
                2L -> "host"
                else -> certTypeCode.toString()
            }
        val shortKeyType = type.removeSuffix(CERT_SUFFIX)
        return OpenSshCertificateInfo(
            keyType = shortKeyType,
            keyId = keyId,
            principals = principals,
            certType = certType,
            serial = serial,
            validAfterEpochSeconds = validAfter,
            validBeforeEpochSeconds = validBefore,
        )
    }

    private class CertReader(bytes: ByteArray) {
        private val buffer = ByteBuffer.wrap(bytes).order(ByteOrder.BIG_ENDIAN)

        fun readU32(): Long? {
            if (buffer.remaining() < 4) return null
            return buffer.int.toLong() and 0xFFFFFFFFL
        }

        fun readU64(): Long? {
            if (buffer.remaining() < 8) return null
            return buffer.long
        }

        fun readString(): String? {
            val length = readU32() ?: return null
            if (length < 0 || length > buffer.remaining()) return null
            val data = ByteArray(length.toInt())
            buffer.get(data)
            return String(data, Charsets.UTF_8)
        }

        fun skipString(): Boolean? {
            val length = readU32() ?: return null
            if (length < 0 || length > buffer.remaining()) return null
            buffer.position(buffer.position() + length.toInt())
            return true
        }
    }
}
