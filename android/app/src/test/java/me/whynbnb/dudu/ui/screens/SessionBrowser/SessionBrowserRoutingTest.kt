package me.whynbnb.dudu.ui.screens.SessionBrowser

import me.whynbnb.dudu.model.AuthMethod
import me.whynbnb.dudu.model.HostProfile
import me.whynbnb.dudu.model.MultiplexerType
import me.whynbnb.dudu.model.Transport
import me.whynbnb.dudu.plugin.PluginManager
import me.whynbnb.dudu.plugin.api.DuduPlugin
import me.whynbnb.dudu.plugin.api.HostBrowserFactory
import me.whynbnb.dudu.plugin.api.TransportConnectRequest
import me.whynbnb.dudu.plugin.api.TransportConnection
import me.whynbnb.dudu.plugin.api.TransportHostForm
import me.whynbnb.dudu.plugin.api.TransportProvider
import me.whynbnb.dudu.plugin.builtin.HerdrMultiplexer
import me.whynbnb.dudu.plugin.builtin.TmuxMultiplexer
import me.whynbnb.dudu.plugin.builtin.ZmxMultiplexer
import org.junit.Assert.assertEquals
import org.junit.Test

class SessionBrowserRoutingTest {
    private val tmuxHost =
        HostProfile(name = "box", host = "box", username = "me", multiplexer = MultiplexerType.Tmux)

    private class FakeTransport(override val id: String, browsable: Boolean) : TransportProvider {
        override val displayName = id
        override val hostForm = TransportHostForm(addressLabel = "address")
        override val hostBrowser: HostBrowserFactory? =
            if (browsable) HostBrowserFactory { error("not opened in routing tests") } else null

        override fun normalizeAddress(raw: String): String? = raw

        override suspend fun test(address: String): String = "ok"

        override suspend fun connect(request: TransportConnectRequest): TransportConnection = error("unused")
    }

    private val plugins =
        PluginManager { _, error -> throw error }.apply {
            load(
                mapOf(
                    "test" to
                        DuduPlugin {
                            it.registerMultiplexer(TmuxMultiplexer)
                            it.registerMultiplexer(ZmxMultiplexer)
                            it.registerMultiplexer(HerdrMultiplexer)
                            it.registerTransport(FakeTransport("routing-browsable", browsable = true))
                            it.registerTransport(FakeTransport("routing-plain", browsable = false))
                        },
                ),
            )
        }

    @Test
    fun browserStyleOpensItOnlyForHostsWhoseSessionsCanBeListedBeforeConnecting() {
        val cases =
            listOf(
                tmuxHost to true,
                tmuxHost.copy(multiplexer = MultiplexerType("zmx")) to true,
                tmuxHost.copy(multiplexer = MultiplexerType("herdr")) to true,
                tmuxHost.copy(transport = Transport.TailscaleSSH) to true,
                tmuxHost.copy(multiplexer = null) to false,
                tmuxHost.copy(multiplexer = MultiplexerType("zellij")) to false,
                tmuxHost.copy(transport = Transport.Mosh) to false,
                tmuxHost.copy(authMethod = AuthMethod.KeyWithPassphrase, keyPassphrase = "") to false,
                tmuxHost.copy(authMethod = AuthMethod.KeyWithPassphrase, keyPassphrase = "saved") to true,
            )
        cases.forEach { (host, expected) ->
            assertEquals("$host", expected, host.opensSessionBrowser(SessionPickerStyle.Browser, plugins))
        }
        assertEquals(false, tmuxHost.opensSessionBrowser(SessionPickerStyle.Panel, plugins))
    }

    @Test
    fun pluginTransportHostsOpenItWhenTheirTransportHasABrowserWhateverTheStyle() {
        val pluginHost = HostProfile(name = "rex", host = "https://rex", username = "", transport = Transport.Plugin)

        assertEquals(true, pluginHost.copy(transportId = "routing-browsable").opensSessionBrowser(SessionPickerStyle.Panel, plugins))
        assertEquals(false, pluginHost.copy(transportId = "routing-plain").opensSessionBrowser(SessionPickerStyle.Browser, plugins))
        assertEquals(false, pluginHost.copy(transportId = "routing-missing").opensSessionBrowser(SessionPickerStyle.Browser, plugins))
    }
}
