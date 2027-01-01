package me.whynbnb.dudu.service.ssh

import java.math.BigInteger
import java.util.Base64

enum class KeyAuditIssue {
    MissingPublicKey,
    LegacyDsa,
    RsaTooSmall,
    OldKey,
}

data class KeyAuditReport(
    val issues: List<KeyAuditIssue>,
    val keyType: String? = null,
    val rsaBits: Int? = null,
    val ageDays: Long? = null,
) {
    val needsRotation: Boolean
        get() =
            KeyAuditIssue.LegacyDsa in issues ||
                KeyAuditIssue.RsaTooSmall in issues ||
                KeyAuditIssue.OldKey in issues ||
                KeyAuditIssue.MissingPublicKey in issues
}

object SshKeyAudit {
    private const val MAX_RECOMMENDED_AGE_DAYS = 730L

    fun audit(
        publicKeyOpenSsh: String,
        createdAtEpochMs: Long?,
        nowEpochMs: Long,
    ): KeyAuditReport {
        val issues = mutableListOf<KeyAuditIssue>()
        val type = publicKeyType(publicKeyOpenSsh)
        val rsaBits = if (type == "ssh-rsa") rsaBits(publicKeyOpenSsh) else null
        if (publicKeyOpenSsh.isBlank() || type == null) {
            issues += KeyAuditIssue.MissingPublicKey
        } else {
            if (type == "ssh-dss") issues += KeyAuditIssue.LegacyDsa
            if (type == "ssh-rsa" && (rsaBits == null || rsaBits < 2048)) {
                issues += KeyAuditIssue.RsaTooSmall
            }
        }
        val ageDays =
            createdAtEpochMs
                ?.takeIf { it > 0L && nowEpochMs >= it }
                ?.let { (nowEpochMs - it) / 86_400_000L }
        if (ageDays != null && ageDays >= MAX_RECOMMENDED_AGE_DAYS) {
            issues += KeyAuditIssue.OldKey
        }
        return KeyAuditReport(
            issues = issues,
            keyType = type,
            rsaBits = rsaBits,
            ageDays = ageDays,
        )
    }

    fun publicKeyType(publicKeyOpenSsh: String): String? {
        val fields = publicKeyOpenSsh.trim().split(Regex("\\s+"))
        if (fields.size < 2) return null
        val declaredType = fields[0]
        if (declaredType.isEmpty()) return null
        return runCatching {
                val blob = Base64.getDecoder().decode(fields[1])
                val reader = BlobReader(blob)
                val encodedType = reader.readString() ?: return declaredType
                if (encodedType != declaredType) null else encodedType
            }
            .getOrNull()
    }

    fun rsaBits(publicKeyOpenSsh: String): Int? {
        val fields = publicKeyOpenSsh.trim().split(Regex("\\s+"))
        if (fields.size < 2) return null
        return runCatching {
                val blob = Base64.getDecoder().decode(fields[1])
                val reader = BlobReader(blob)
                if (reader.readString() != "ssh-rsa") return null
                reader.readMpint() ?: return null
                val modulus = reader.readMpint() ?: return null
                if (modulus.isEmpty()) return null
                BigInteger(1, modulus).bitLength()
            }
            .getOrNull()
            ?.takeIf { it > 0 }
    }

    private class BlobReader(private val bytes: ByteArray) {
        private var offset = 0

        fun readString(): String? {
            if (offset + 4 > bytes.size) return null
            val length =
                ((bytes[offset].toInt() and 0xFF) shl 24) or
                    ((bytes[offset + 1].toInt() and 0xFF) shl 16) or
                    ((bytes[offset + 2].toInt() and 0xFF) shl 8) or
                    (bytes[offset + 3].toInt() and 0xFF)
            offset += 4
            if (length < 0 || offset + length > bytes.size) return null
            val value = String(bytes, offset, length, Charsets.UTF_8)
            offset += length
            return value
        }

        fun readMpint(): ByteArray? {
            if (offset + 4 > bytes.size) return null
            val length =
                ((bytes[offset].toInt() and 0xFF) shl 24) or
                    ((bytes[offset + 1].toInt() and 0xFF) shl 16) or
                    ((bytes[offset + 2].toInt() and 0xFF) shl 8) or
                    (bytes[offset + 3].toInt() and 0xFF)
            offset += 4
            if (length < 0 || offset + length > bytes.size) return null
            val value = bytes.copyOfRange(offset, offset + length)
            offset += length
            return value
        }
    }
}
