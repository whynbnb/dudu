package me.whynbnb.dudu.plugin

import me.whynbnb.dudu.plugin.api.DuduPlugin
import me.whynbnb.dudu.plugin.api.TransportConnectRequest
import me.whynbnb.dudu.plugin.api.TransportConnection
import me.whynbnb.dudu.plugin.api.TransportHostForm
import me.whynbnb.dudu.plugin.api.TransportProvider
import me.whynbnb.dudu.plugin.builtin.HerdrMultiplexer
import me.whynbnb.dudu.plugin.builtin.TmuxMultiplexer
import me.whynbnb.dudu.plugin.builtin.ZmxMultiplexer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Test

class PluginManagerTest {
    private val failures = ArrayList<String>()
    private val manager = PluginManager { message, _ -> failures += message }

    private class FakeTransport(override val id: String) : TransportProvider {
        override val displayName = id
        override val hostForm = TransportHostForm(addressLabel = "address")

        override fun normalizeAddress(raw: String): String? = raw

        override suspend fun test(address: String): String = "ok"

        override suspend fun connect(request: TransportConnectRequest): TransportConnection = error("unused")
    }

    @Test
    fun registerFailureRollsBackOnlyThatPluginsContributions() {
        manager.load(
            mapOf(
                "failing" to
                    DuduPlugin {
                        it.registerTransport(FakeTransport("half-registered"))
                        it.registerMultiplexer(ZmxMultiplexer)
                        error("boom")
                    },
                "healthy" to DuduPlugin { it.registerTransport(FakeTransport("healthy")) },
            ),
        )

        assertNull(manager.transports["half-registered"])
        assertNull(manager.multiplexers["zmx"])
        assertEquals(listOf("healthy"), manager.transports.items.value.map { it.id })
        assertEquals(1, failures.size)
    }

    @Test
    fun duplicateIdKeepsTheFirstProviderAndRollsBackTheSecondPlugin() {
        val first = FakeTransport("dup")
        manager.load(
            mapOf(
                "first" to DuduPlugin { it.registerTransport(first) },
                "second" to
                    DuduPlugin {
                        it.registerMultiplexer(TmuxMultiplexer)
                        it.registerTransport(FakeTransport("dup"))
                    },
            ),
        )

        assertSame(first, manager.transports["dup"])
        assertNull(manager.multiplexers["tmux"])
    }

    @Test
    fun builtinPluginsProvideTmuxZmxAndHerdr() {
        manager.load(BuiltinPlugins.all)

        assertSame(TmuxMultiplexer, manager.multiplexers["tmux"])
        assertSame(ZmxMultiplexer, manager.multiplexers["zmx"])
        assertSame(HerdrMultiplexer, manager.multiplexers["herdr"])
        assertEquals(emptyList<String>(), failures)
    }
}
