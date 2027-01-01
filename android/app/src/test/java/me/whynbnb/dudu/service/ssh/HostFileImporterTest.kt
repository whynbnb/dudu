package me.whynbnb.dudu.service.ssh

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HostFileImporterTest {
    @Test
    fun `imports csv with header and quoted fields`() {
        val csv =
            """
            name,host,port,user,group,proxyjump
            web,"10.0.0.10",2222,"deploy",prod,"bastion:22"
            db,10.0.0.11,notaport,root,,
            # comment
            web,10.0.0.99,22,root,,
            """.trimIndent()
        val hosts = HostFileImporter.import(csv)
        assertEquals(2, hosts.size)
        assertEquals(
            ImportedSshHost(
                name = "web",
                host = "10.0.0.10",
                port = 2222,
                username = "deploy",
                proxyJump = "bastion:22",
                groupName = "prod",
            ),
            hosts[0],
        )
        assertEquals("db", hosts[1].name)
        assertEquals(22, hosts[1].port)
        assertEquals("root", hosts[1].username)
    }

    @Test
    fun `imports headerless csv host port user`() {
        val hosts = HostFileImporter.import("10.0.0.5,2022,alice\n10.0.0.6")
        assertEquals(2, hosts.size)
        assertEquals("10.0.0.5", hosts[0].host)
        assertEquals(2022, hosts[0].port)
        assertEquals("alice", hosts[0].username)
        assertEquals("10.0.0.6", hosts[1].host)
        assertEquals(22, hosts[1].port)
    }

    @Test
    fun `imports putty registry sessions`() {
        val reg =
            """
            Windows Registry Editor Version 5.00

            [HKEY_CURRENT_USER\Software\SimonTatham\PuTTY\Sessions\prod-web]
            "HostName"="web.example.com"
            "UserName"="ubuntu"
            "PortNumber"=dword:00000016
            "Protocol"="ssh"

            [HKEY_CURRENT_USER\Software\SimonTatham\PuTTY\Sessions\winbox]
            "HostName"="win.example.com"
            "Protocol"="rdp"
            """.trimIndent()
        val hosts = HostFileImporter.import(reg)
        assertEquals(1, hosts.size)
        assertEquals("prod-web", hosts[0].name)
        assertEquals("web.example.com", hosts[0].host)
        assertEquals("ubuntu", hosts[0].username)
        assertEquals(22, hosts[0].port)
    }

    @Test
    fun `empty input returns no hosts`() {
        assertTrue(HostFileImporter.import("   ").isEmpty())
    }
}
