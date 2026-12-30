package me.whynbnb.dudu.ui.screens.SessionBrowser

import me.whynbnb.dudu.model.AuthMethod
import me.whynbnb.dudu.model.HostProfile
import me.whynbnb.dudu.plugin.PluginManager

enum class SessionPickerStyle {
    Panel,
    Browser,
}

fun HostProfile.opensSessionBrowser(style: SessionPickerStyle, plugins: PluginManager): Boolean =
    if (transportId != null) {
        plugins.transports[transportId]?.hostBrowser != null
    } else {
        style == SessionPickerStyle.Browser &&
            transport.hostsMultiplexer &&
            multiplexer?.let { plugins.multiplexers[it.id] } != null &&
            !(authMethod == AuthMethod.KeyWithPassphrase && keyPassphrase.isBlank())
    }
