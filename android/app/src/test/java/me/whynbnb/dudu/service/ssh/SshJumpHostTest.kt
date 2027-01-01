package me.whynbnb.dudu.service.ssh

import me.whynbnb.dudu.model.AuthMethod
import me.whynbnb.dudu.model.HostProfile
import me.whynbnb.dudu.model.SshKey
import me.whynbnb.dudu.model.Transport
import me.whynbnb.dudu.model.canServeAsJumpHostFor
import me.whynbnb.dudu.model.wouldCycleAsJumpHostFor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SshJumpHostTest {
    @Test
    fun keyAuthJumpHostCarriesKeyAndDropsSavedPassword() {
        val jump = fromProfile(profile(authMethod = AuthMethod.Key, keyId = 7L), key())

        assertEquals("bastion.example.com", jump.host)
        assertEquals(2200, jump.port)
        assertEquals("ops", jump.username)
        assertEquals("", jump.password)
        assertEquals("PEM", jump.privateKeyPem)
        assertEquals("ssh-ed25519 AAAA", jump.publicKeyOpenSsh)
    }

    @Test
    fun passwordAuthJumpHostCarriesPassword() {
        val jump = fromProfile(profile(authMethod = AuthMethod.Password), null)

        assertEquals("secret", jump.password)
        assertEquals("", jump.privateKeyPem)
    }

    @Test
    fun jumpHostEligibilityExcludesSelfLocalShellAndPluginButAllowsChains() {
        assertTrue(profile().canServeAsJumpHostFor(hostId = 9L))
        assertTrue(profile().canServeAsJumpHostFor(hostId = null))
        assertFalse(profile().canServeAsJumpHostFor(hostId = 1L))
        assertFalse(profile(transport = Transport.LocalShell).canServeAsJumpHostFor(hostId = 9L))
        assertFalse(profile(transport = Transport.Plugin).canServeAsJumpHostFor(hostId = 9L))
        assertTrue(profile().copy(jumpHostId = 5L).canServeAsJumpHostFor(hostId = 9L))
    }

    @Test
    fun `cycle detection rejects chains back to the target`() {
        val target = profile().copy(id = 1L, jumpHostId = null)
        val middle = profile().copy(id = 2L, jumpHostId = 3L)
        val end = profile().copy(id = 3L, jumpHostId = 1L)
        val all = listOf(target, middle, end)
        assertTrue(middle.wouldCycleAsJumpHostFor(1L, all))
        assertFalse(end.wouldCycleAsJumpHostFor(4L, all))
    }

    private fun fromProfile(profile: HostProfile, key: SshKey?): SshJumpHost =
        SshJumpHost.fromHostProfile(profile, key)

    private fun profile(
        authMethod: AuthMethod = AuthMethod.Password,
        keyId: Long? = null,
        transport: Transport = Transport.SSH,
    ): HostProfile = HostProfile(
        id = 1L,
        name = "bastion",
        host = "bastion.example.com",
        port = 2200,
        username = "ops",
        password = "secret",
        keyId = keyId,
        transport = transport,
        authMethod = authMethod,
    )

    private fun key(): SshKey = SshKey(
        id = 7L,
        name = "ops",
        algorithm = "ED25519",
        privateKeyPem = "PEM",
        publicKeyOpenSsh = "ssh-ed25519 AAAA",
        createdAtEpochMs = 0L,
    )
}
