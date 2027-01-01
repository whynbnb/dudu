package me.whynbnb.dudu.service.ssh

import org.junit.Assert.assertEquals
import org.junit.Test

class SshConfigImporterTest {
    @Test
    fun `parses concrete host blocks and skips wildcard patterns`() {
        val config =
            """
            # global defaults
            Host *
                ServerAliveInterval 60

            Host prod
                HostName prod.example.com
                User deploy
                Port 2222

            Host "home-lab" backup
                HostName 192.168.1.20
                User arch

            Host *.internal
                User ignored
            """.trimIndent()
        val hosts = SshConfigImporter.parse(config)
        assertEquals(3, hosts.size)
        assertEquals(ImportedSshHost("prod", "prod.example.com", 2222, "deploy"), hosts[0])
        assertEquals(ImportedSshHost("home-lab", "192.168.1.20", 22, "arch"), hosts[1])
        assertEquals(ImportedSshHost("backup", "192.168.1.20", 22, "arch"), hosts[2])
    }

    @Test
    fun `host without hostname defaults to alias`() {
        val hosts = SshConfigImporter.parse("Host box\n  User root\n")
        assertEquals(listOf(ImportedSshHost("box", "box", 22, "root")), hosts)
    }
}
