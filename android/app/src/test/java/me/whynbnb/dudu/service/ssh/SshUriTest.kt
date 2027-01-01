package me.whynbnb.dudu.service.ssh

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SshUriTest {
    @Test
    fun `parses user host and port`() {
        assertEquals(
            SshLink(host = "example.com", port = 2222, username = "deploy"),
            SshLink.parse("ssh://deploy@example.com:2222"),
        )
    }

    @Test
    fun `defaults port and allows missing user`() {
        assertEquals(SshLink(host = "10.0.0.5", port = 22, username = ""), SshLink.parse("ssh://10.0.0.5"))
    }

    @Test
    fun `rejects other schemes and malformed links`() {
        assertNull(SshLink.parse("https://example.com"))
        assertNull(SshLink.parse("ssh://"))
        assertNull(SshLink.parse(null))
        assertNull(SshLink.parse("not a link"))
    }
}
