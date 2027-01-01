package me.whynbnb.dudu.service.ssh

import android.util.Base64
import java.io.ByteArrayOutputStream
import java.io.DataOutputStream
import java.security.SecureRandom

/** Converts unencrypted PuTTY `.ppk` private keys (v2/v3) into OpenSSH private key PEM. */
object PpkKeyConverter {
    sealed interface Result {
        data class Converted(val privateKeyPem: String) : Result

        data object NotPpk : Result

        data object Encrypted : Result

        data object Unsupported : Result
    }

    private const val OPENSSH_MAGIC = "openssh-key-v1\u0000"

    fun convert(text: String): Result {
        val normalized = text.trim().removePrefix("\uFEFF")
        if (!normalized.startsWith("PuTTY-User-Key-File-")) return Result.NotPpk
        return runCatching { parseAndConvert(normalized) }
            .getOrElse { Result.Unsupported }
    }

    private fun parseAndConvert(text: String): Result {
        val lines = text.lines().map { it.trimEnd('\r') }
        if (lines.isEmpty()) return Result.Unsupported
        val header = lines[0]
        val headerColon = header.indexOf(':')
        if (headerColon < 0) return Result.Unsupported
        val headerKey = header.substring(0, headerColon).trim()
        if (headerKey != "PuTTY-User-Key-File-2" && headerKey != "PuTTY-User-Key-File-3") {
            return Result.Unsupported
        }
        var index = 1
        var encryption = ""
        var publicBlob: ByteArray? = null
        var privateBlob: ByteArray? = null
        while (index < lines.size) {
            val line = lines[index]
            index++
            if (line.isBlank()) continue
            val colon = line.indexOf(':')
            if (colon < 0) continue
            val key = line.substring(0, colon).trim()
            val value = line.substring(colon + 1).trim()
            when (key) {
                "Encryption" -> encryption = value
                "Public-Lines" -> {
                    val count = value.toIntOrNull() ?: return Result.Unsupported
                    val data = readBase64Lines(lines, index, count) ?: return Result.Unsupported
                    index += count
                    publicBlob = data
                }
                "Private-Lines" -> {
                    val count = value.toIntOrNull() ?: return Result.Unsupported
                    val data = readBase64Lines(lines, index, count) ?: return Result.Unsupported
                    index += count
                    privateBlob = data
                }
            }
        }
        if (!encryption.equals("none", ignoreCase = true)) return Result.Encrypted
        val pub = publicBlob ?: return Result.Unsupported
        val priv = privateBlob ?: return Result.Unsupported
        val reader = BlobReader(pub)
        val keyTypeBytes = reader.readString() ?: return Result.Unsupported
        val keyType = String(keyTypeBytes, Charsets.US_ASCII)
        val pem =
            when (keyType) {
                "ssh-ed25519" -> convertEd25519(pub, priv, reader, keyType)
                "ssh-rsa" -> convertRsa(pub, priv, reader, keyType)
                "ecdsa-sha2-nistp256",
                "ecdsa-sha2-nistp384",
                "ecdsa-sha2-nistp521" -> convertEcdsa(pub, priv, reader, keyType)
                else -> return Result.Unsupported
            } ?: return Result.Unsupported
        return Result.Converted(pem)
    }

    private fun readBase64Lines(lines: List<String>, start: Int, count: Int): ByteArray? {
        if (count <= 0 || start + count > lines.size) return null
        val joined =
            buildString {
                lines.subList(start, start + count).forEach { append(it.trim()) }
            }
        if (joined.isEmpty()) return null
        return runCatching { Base64.decode(joined, Base64.DEFAULT) }.getOrNull()
    }

    private fun convertEd25519(
        publicBlob: ByteArray,
        privateBlob: ByteArray,
        publicReader: BlobReader,
        keyType: String,
    ): String? {
        val publicKey = publicReader.readString() ?: return null
        if (publicKey.size != 32 || privateBlob.size < 32) return null
        val seed = privateBlob.copyOfRange(0, 32)
        val private64 = seed + publicKey
        return buildOpenSshKey(keyType, publicBlob) { out ->
            out.writeSshString(publicKey)
            out.writeSshString(private64)
        }
    }

    private fun convertRsa(
        publicBlob: ByteArray,
        privateBlob: ByteArray,
        publicReader: BlobReader,
        keyType: String,
    ): String? {
        val e = publicReader.readString() ?: return null
        val n = publicReader.readString() ?: return null
        val privateReader = BlobReader(privateBlob)
        val d = privateReader.readString() ?: return null
        val p = privateReader.readString() ?: return null
        val q = privateReader.readString() ?: return null
        val iqmp = privateReader.readString() ?: return null
        return buildOpenSshKey(keyType, publicBlob) { out ->
            out.writeMpint(n)
            out.writeMpint(e)
            out.writeMpint(d)
            out.writeMpint(iqmp)
            out.writeMpint(p)
            out.writeMpint(q)
        }
    }

    private fun convertEcdsa(
        publicBlob: ByteArray,
        privateBlob: ByteArray,
        publicReader: BlobReader,
        keyType: String,
    ): String? {
        val curve = publicReader.readString() ?: return null
        val point = publicReader.readString() ?: return null
        val privateReader = BlobReader(privateBlob)
        val d = privateReader.readString() ?: return null
        return buildOpenSshKey(keyType, publicBlob) { out ->
            out.writeSshString(curve)
            out.writeSshString(point)
            out.writeMpint(d)
        }
    }

    private fun buildOpenSshKey(
        keyType: String,
        publicBlob: ByteArray,
        writeKeyFields: (DataOutputStream) -> Unit,
    ): String {
        val checkInt = SecureRandom().nextInt()
        val privateSectionBytes =
            ByteArrayOutputStream().use { bytes ->
                val out = DataOutputStream(bytes)
                out.writeInt(checkInt)
                out.writeInt(checkInt)
                out.writeSshString(keyType.toByteArray(Charsets.US_ASCII))
                writeKeyFields(out)
                out.writeSshString(ByteArray(0))
                val lengthSoFar = bytes.size()
                val pad = 8 - (lengthSoFar % 8)
                for (i in 1..pad) out.writeByte(i)
                out.flush()
                bytes.toByteArray()
            }
        val encoded =
            ByteArrayOutputStream().use { bytes ->
                val out = DataOutputStream(bytes)
                out.write(OPENSSH_MAGIC.toByteArray(Charsets.US_ASCII))
                out.writeSshString("none".toByteArray(Charsets.US_ASCII))
                out.writeSshString("none".toByteArray(Charsets.US_ASCII))
                out.writeSshString(ByteArray(0))
                out.writeInt(1)
                out.writeSshString(publicBlob)
                out.writeSshString(privateSectionBytes)
                out.flush()
                bytes.toByteArray()
            }
        val base64 = Base64.encodeToString(encoded, Base64.NO_WRAP)
        val body = base64.chunked(64).joinToString("\n")
        return "-----BEGIN OPENSSH PRIVATE KEY-----\n$body\n-----END OPENSSH PRIVATE KEY-----\n"
    }

    private fun DataOutputStream.writeSshString(data: ByteArray) {
        writeInt(data.size)
        write(data)
    }

    private fun DataOutputStream.writeMpint(raw: ByteArray) {
        var start = 0
        while (start < raw.size && raw[start] == 0.toByte()) start++
        if (start == raw.size) {
            writeInt(0)
            return
        }
        val magnitude = raw.copyOfRange(start, raw.size)
        val needsPad = (magnitude[0].toInt() and 0x80) != 0
        writeInt(magnitude.size + if (needsPad) 1 else 0)
        if (needsPad) writeByte(0)
        write(magnitude)
    }

    private class BlobReader(private val data: ByteArray) {
        private var offset = 0

        fun readString(): ByteArray? {
            if (offset + 4 > data.size) return null
            val length =
                ((data[offset].toInt() and 0xFF) shl 24) or
                    ((data[offset + 1].toInt() and 0xFF) shl 16) or
                    ((data[offset + 2].toInt() and 0xFF) shl 8) or
                    (data[offset + 3].toInt() and 0xFF)
            offset += 4
            if (length < 0 || offset + length > data.size) return null
            val result = data.copyOfRange(offset, offset + length)
            offset += length
            return result
        }
    }
}
