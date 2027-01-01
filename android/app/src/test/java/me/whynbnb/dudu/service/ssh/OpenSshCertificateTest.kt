package me.whynbnb.dudu.service.ssh

import android.util.Base64
import java.nio.ByteBuffer
import java.nio.ByteOrder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class OpenSshCertificateTest {
    @Test
    fun `normalizes certificate line and drops comment`() {
        val raw = "  ssh-ed25519-cert-v01@openssh.com AAAAC3NzaC1lZDI1NTE5AAAAIOMqqnkVzrm0SdG6UOoqKLsabgH5C9okWi0dh2l9GKJl user@host\n"
        assertEquals(
            "ssh-ed25519-cert-v01@openssh.com AAAAC3NzaC1lZDI1NTE5AAAAIOMqqnkVzrm0SdG6UOoqKLsabgH5C9okWi0dh2l9GKJl",
            OpenSshCertificate.normalize(raw),
        )
    }


    @Test
    fun `parses user certificate metadata and expiry`() {
        val blob = ByteBuffer.allocate(512).order(ByteOrder.BIG_ENDIAN)
        fun putString(value: String) {
            val bytes = value.toByteArray()
            blob.putInt(bytes.size)
            blob.put(bytes)
        }
        putString("ssh-ed25519-cert-v01@openssh.com")
        putString("nonce")
        putString("public-key")
        blob.putLong(42L)
        blob.putInt(1)
        putString("alice@example.com")
        blob.putInt(2)
        putString("alice")
        putString("host.example.com")
        blob.putLong(1_000L)
        blob.putLong(2_000L)
        putString("")
        putString("")
        putString("")
        putString("sigkey")
        putString("sig")
        val encoded =
            Base64.encodeToString(blob.array().copyOf(blob.position()), Base64.NO_WRAP)
        val line = "ssh-ed25519-cert-v01@openssh.com $encoded alice@example.com"

        val info = OpenSshCertificate.parseInfo(line)!!
        assertEquals("ssh-ed25519", info.keyType)
        assertEquals("alice@example.com", info.keyId)
        assertEquals(listOf("alice", "host.example.com"), info.principals)
        assertEquals("user", info.certType)
        assertEquals(42L, info.serial)
        assertEquals(1_000L, info.validAfterEpochSeconds)
        assertEquals(2_000L, info.validBeforeEpochSeconds)
        assertTrue(info.isExpired(nowEpochSeconds = 2_001L))
        assertFalse(info.isExpired(nowEpochSeconds = 1_999L))
    }

    @Test
    fun `rejects ordinary public keys`() {
        assertNull(OpenSshCertificate.normalize("ssh-ed25519 AAAAC3NzaC1lZDI1NTE5AAAAIOMqqnkVzrm0SdG6UOoqKLsabgH5C9okWi0dh2l9GKJl"))
        assertNull(OpenSshCertificate.normalize(""))
    }
}
