package me.whynbnb.dudu.service.ssh

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SshPublicKeyInstallerTest {
    private val keyLine =
        "ssh-ed25519 AAAAC3NzaC1lZDI1NTE5AAAAIOMqqnkVzrm0SdG6UOoqKLsabgH5C9okWi0dh2l9GKJl user@example"

    @Test
    fun `builds idempotent authorized_keys install command`() {
        val command = SshPublicKeyInstaller.installCommand(keyLine)
        assertNotNull(command)
        assertTrue(command!!.contains("mkdir -p \"\$HOME/.ssh\""))
        assertTrue(command.contains("grep -qxF '$keyLine'"))
        assertTrue(command.contains(">> \"\$HOME/.ssh/authorized_keys\""))
        assertTrue(command.contains("DUDU_KEY:ADDED"))
        assertTrue(command.contains("DUDU_KEY:ALREADY"))
    }

    @Test
    fun `escapes single quotes in key comments`() {
        val command = SshPublicKeyInstaller.installCommand("$keyLine it's-me")
        assertNotNull(command)
        assertTrue(command!!.contains("it'\\''s-me"))
    }

    @Test
    fun `rejects invalid or multiline keys`() {
        assertNull(SshPublicKeyInstaller.installCommand(""))
        assertNull(SshPublicKeyInstaller.installCommand("not-a-key"))
        assertNull(SshPublicKeyInstaller.installCommand("$keyLine\nssh-rsa AAAA"))
        assertNull(SshPublicKeyInstaller.installCommand("ssh-ed25519 short"))
    }

    @Test
    fun `parses install result markers`() {
        assertEquals(
            PublicKeyInstallResult.Added,
            SshPublicKeyInstaller.parseResult("noise\nDUDU_KEY:ADDED\n"),
        )
        assertEquals(
            PublicKeyInstallResult.AlreadyPresent,
            SshPublicKeyInstaller.parseResult("DUDU_KEY:ALREADY"),
        )
        assertNull(SshPublicKeyInstaller.parseResult(""))
    }
}
