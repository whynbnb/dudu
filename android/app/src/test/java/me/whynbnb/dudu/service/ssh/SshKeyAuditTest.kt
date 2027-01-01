package me.whynbnb.dudu.service.ssh

import java.io.ByteArrayOutputStream
import java.math.BigInteger
import java.util.Base64
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SshKeyAuditTest {
    private fun encodeString(value: String): ByteArray {
        val bytes = value.toByteArray()
        return byteArrayOf(
            (bytes.size ushr 24).toByte(),
            (bytes.size ushr 16).toByte(),
            (bytes.size ushr 8).toByte(),
            bytes.size.toByte(),
        ) + bytes
    }

    private fun encodeMpint(value: ByteArray): ByteArray {
        val body = if (value.isNotEmpty() && (value[0].toInt() and 0x80) != 0) byteArrayOf(0) + value else value
        return byteArrayOf(
            (body.size ushr 24).toByte(),
            (body.size ushr 16).toByte(),
            (body.size ushr 8).toByte(),
            body.size.toByte(),
        ) + body
    }

    private fun rsaPublicKey(bits: Int): String {
        val exponent = encodeMpint(BigInteger.valueOf(65537).toByteArray())
        val modulus =
            encodeMpint(BigInteger.ONE.shiftLeft(bits - 1).add(BigInteger.valueOf(3)).toByteArray())
        val blob = ByteArrayOutputStream().apply {
            write(encodeString("ssh-rsa"))
            write(exponent)
            write(modulus)
        }.toByteArray()
        val base64 = Base64.getEncoder().encodeToString(blob)
        return "ssh-rsa $base64 test@example"
    }

    @Test
    fun `flags small RSA keys and parses bit length`() {
        val key = rsaPublicKey(1024)
        assertEquals(1024, SshKeyAudit.rsaBits(key))
        val report = SshKeyAudit.audit(key, 0L, 1_000L)
        assertEquals("ssh-rsa", report.keyType)
        assertTrue(report.issues.contains(KeyAuditIssue.RsaTooSmall))
        assertTrue(report.needsRotation)
    }

    @Test
    fun `accepts modern ed25519 and 2048 bit RSA`() {
        val ed = "ssh-ed25519 AAAAC3NzaC1lZDI1NTE5AAAAIOMqqnkVzrm0SdG6UOoqKLsabgH5C9okWi0dh2l9GKJl test@example"
        val edReport = SshKeyAudit.audit(ed, 1_000L, 2_000L)
        assertTrue(edReport.issues.isEmpty())
        assertFalse(edReport.needsRotation)

        val rsa = rsaPublicKey(2048)
        assertEquals(2048, SshKeyAudit.rsaBits(rsa))
        assertTrue(SshKeyAudit.audit(rsa, 1_000L, 2_000L).issues.isEmpty())
    }

    @Test
    fun `flags legacy DSA old keys and missing public keys`() {
        val oldNow = 1_000L + 800L * 86_400_000L
        val dsaBlob = Base64.getEncoder().encodeToString(encodeString("ssh-dss"))
        val dsa = "ssh-dss $dsaBlob test@example"
        val dsaReport = SshKeyAudit.audit(dsa, 1_000L, oldNow)
        assertTrue(dsaReport.issues.contains(KeyAuditIssue.LegacyDsa))
        assertTrue(dsaReport.issues.contains(KeyAuditIssue.OldKey))
        assertEquals(800L, dsaReport.ageDays)

        val missing = SshKeyAudit.audit("", 1_000L, 2_000L)
        assertTrue(missing.issues.contains(KeyAuditIssue.MissingPublicKey))
        assertTrue(missing.needsRotation)
    }
}
