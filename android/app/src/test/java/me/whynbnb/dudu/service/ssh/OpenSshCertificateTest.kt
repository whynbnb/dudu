package me.whynbnb.dudu.service.ssh

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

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
    fun `rejects ordinary public keys`() {
        assertNull(OpenSshCertificate.normalize("ssh-ed25519 AAAAC3NzaC1lZDI1NTE5AAAAIOMqqnkVzrm0SdG6UOoqKLsabgH5C9okWi0dh2l9GKJl"))
        assertNull(OpenSshCertificate.normalize(""))
    }
}
