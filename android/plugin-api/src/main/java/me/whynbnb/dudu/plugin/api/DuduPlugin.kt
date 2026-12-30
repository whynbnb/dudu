package me.whynbnb.dudu.plugin.api

/** Throwing from [register] disables the plugin and rolls back everything it registered. */
fun interface DuduPlugin {
    fun register(host: PluginHost)
}
