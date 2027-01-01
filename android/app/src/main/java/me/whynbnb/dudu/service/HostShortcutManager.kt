package me.whynbnb.dudu.service

import android.content.Context
import android.content.Intent
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import me.whynbnb.dudu.MainActivity
import me.whynbnb.dudu.R

object HostShortcutManager {
    const val EXTRA_HOST_ID = "me.whynbnb.dudu.extra.SHORTCUT_HOST_ID"
    private val _pendingOpenHost = MutableStateFlow<Long?>(null)
    val pendingOpenHost: StateFlow<Long?> = _pendingOpenHost.asStateFlow()

    fun canPin(context: Context): Boolean =
        runCatching { ShortcutManagerCompat.isRequestPinShortcutSupported(context) }
            .getOrDefault(false)

    fun pinHost(context: Context, hostId: Long, name: String): Boolean {
        if (!canPin(context)) return false
        val label = name.trim().ifBlank { context.getString(R.string.app_name) }
        val launchIntent =
            Intent(context, MainActivity::class.java).apply {
                action = Intent.ACTION_MAIN
                addCategory(Intent.CATEGORY_LAUNCHER)
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(EXTRA_HOST_ID, hostId)
            }
        val shortcut =
            ShortcutInfoCompat.Builder(context, "host-$hostId")
                .setShortLabel(label.take(24))
                .setLongLabel(label)
                .setIcon(IconCompat.createWithResource(context, R.mipmap.ic_launcher))
                .setIntent(launchIntent)
                .build()
        return runCatching {
                ShortcutManagerCompat.requestPinShortcut(context, shortcut, null)
            }
            .getOrDefault(false)
    }

    fun requestOpenHost(hostId: Long) {
        _pendingOpenHost.value = hostId
    }

    fun consumeOpenHost() {
        _pendingOpenHost.value = null
    }
}
