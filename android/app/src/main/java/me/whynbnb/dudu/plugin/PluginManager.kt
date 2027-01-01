package me.whynbnb.dudu.plugin

import android.content.Context
import me.whynbnb.dudu.service.logging.DiagnosticLog as Log
import me.whynbnb.dudu.plugin.api.DuduPlugin
import me.whynbnb.dudu.plugin.api.HostNetwork
import me.whynbnb.dudu.plugin.api.MultiplexerProvider
import me.whynbnb.dudu.plugin.api.PluginHost
import me.whynbnb.dudu.plugin.api.TransportProvider
import me.whynbnb.dudu.service.tailnet.TailnetManager

/** A plugin whose [DuduPlugin.register] throws is skipped and everything it registered is rolled back. */
class PluginManager(
    private val network: HostNetwork = HostNetwork.System,
    private val logFailure: (String, Throwable) -> Unit = { message, error -> Log.e(TAG, message, error) },
) {
    val multiplexers = Registry<MultiplexerProvider>("multiplexer") { it.id }
    val transports = Registry<TransportProvider>("transport") { it.id }

    private val registries = listOf(multiplexers, transports)

    fun load(plugins: Map<String, DuduPlugin>) {
        plugins.forEach { (id, plugin) ->
            try {
                plugin.register(HostImpl(id))
            } catch (e: Throwable) {
                registries.forEach { it.unregisterOwner(id) }
                logFailure("plugin '$id' failed to register", e)
            }
        }
    }

    private inner class HostImpl(private val pluginId: String) : PluginHost {
        override fun registerMultiplexer(provider: MultiplexerProvider) = multiplexers.register(pluginId, provider)

        override fun registerTransport(provider: TransportProvider) = transports.register(pluginId, provider)

        override val network: HostNetwork
            get() = this@PluginManager.network
    }

    companion object {
        private const val TAG = "DuduPlugin"

        @Volatile private var instance: PluginManager? = null

        fun getInstance(context: Context): PluginManager =
            instance ?: synchronized(this) {
                instance ?: PluginManager(network = TailnetManager.getInstance(context).network)
                    .also { it.load(BuiltinPlugins.all) }
                    .also { instance = it }
            }
    }
}
