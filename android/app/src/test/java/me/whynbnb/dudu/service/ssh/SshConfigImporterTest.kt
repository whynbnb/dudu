package me.whynbnb.dudu.service.ssh

import me.whynbnb.dudu.model.PortForward
import me.whynbnb.dudu.model.PortForwardType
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

    @Test
    fun `parses proxyjump and port forwarding directives`() {
        val config =
            """
            Host app
                HostName app.example.com
                User deploy
                ProxyJump bastion,ops@jump.example.com:2200
                LocalForward 8080 localhost:80
                RemoteForward 9090 127.0.0.1:3000
                DynamicForward 1080
            """.trimIndent()
        val host = SshConfigImporter.parse(config).single()
        assertEquals("bastion,ops@jump.example.com:2200", host.proxyJump)
        assertEquals(
            listOf(
                PortForward(PortForwardType.Local, localPort = 8080, destinationHost = "localhost", remotePort = 80),
                PortForward(PortForwardType.Remote, localPort = 3000, destinationHost = "127.0.0.1", remotePort = 9090),
                PortForward(PortForwardType.Dynamic, localPort = 1080, destinationHost = "", remotePort = 0),
            ),
            host.portForwards,
        )
    }

    @Test
    fun `skips privileged or malformed forwards`() {
        val config =
            """
            Host box
                LocalForward 80 localhost:80
                LocalForward 8080 /run/socket
                RemoteForward notaport localhost:80
                DynamicForward 1080
            """.trimIndent()
        val host = SshConfigImporter.parse(config).single()
        assertEquals(
            listOf(
                PortForward(PortForwardType.Dynamic, localPort = 1080, destinationHost = "", remotePort = 0)
            ),
            host.portForwards,
        )
    }
}
