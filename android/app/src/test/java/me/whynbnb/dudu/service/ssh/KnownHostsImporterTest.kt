package me.whynbnb.dudu.service.ssh

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class KnownHostsImporterTest {
    @Test
    fun `parses plain bracketed and comma separated entries`() {
        val text =
            """
            # comment
            example.com ssh-ed25519 AAAAC3NzaC1lZDI1NTE5AAAAIOMqqnkVzrm0SdG6UOoqKLsabgH5C9okWi0dh2l9GKJl
            [host.example]:2222 ssh-rsa AAAAB3NzaC1yc2EAAAADAQABAAABAQC7
            a.example,b.example ssh-ed25519 AAAAC3NzaC1lZDI1NTE5AAAAIOMqqnkVzrm0SdG6UOoqKLsabgH5C9okWi0dh2l9GKJl comment
            |1|hashed= ssh-ed25519 AAAAC3NzaC1lZDI1NTE5AAAAIOMqqnkVzrm0SdG6UOoqKLsabgH5C9okWi0dh2l9GKJl
            @cert-authority *.example.com ssh-ed25519 AAAAC3NzaC1lZDI1NTE5AAAAIOMqqnkVzrm0SdG6UOoqKLsabgH5C9okWi0dh2l9GKJl
            """.trimIndent()
        val entries = KnownHostsImporter.parse(text)
        assertTrue(entries.any { it.host == "example.com" && it.port == 22 && it.algorithm == "ssh-ed25519" })
        assertTrue(entries.any { it.host == "host.example" && it.port == 2222 && it.algorithm == "ssh-rsa" })
        assertTrue(entries.any { it.host == "a.example" })
        assertTrue(entries.any { it.host == "b.example" })
        assertEquals(4, entries.size)
    }
}
