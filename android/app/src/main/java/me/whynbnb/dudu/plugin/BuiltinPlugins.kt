package me.whynbnb.dudu.plugin

import me.whynbnb.dudu.plugin.api.DuduPlugin
import me.whynbnb.dudu.plugin.builtin.HerdrMultiplexer
import me.whynbnb.dudu.plugin.builtin.TmuxMultiplexer
import me.whynbnb.dudu.plugin.builtin.ZmxMultiplexer
import me.whynbnb.dudu.plugins.rex.RexPlugin

object BuiltinPlugins {
    val all: Map<String, DuduPlugin> =
        mapOf(
            "tmux" to DuduPlugin { it.registerMultiplexer(TmuxMultiplexer) },
            "zmx" to DuduPlugin { it.registerMultiplexer(ZmxMultiplexer) },
            "herdr" to DuduPlugin { it.registerMultiplexer(HerdrMultiplexer) },
            "rex" to RexPlugin(),
        )
}
