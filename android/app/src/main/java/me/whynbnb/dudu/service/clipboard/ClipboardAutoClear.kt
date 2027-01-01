package me.whynbnb.dudu.service.clipboard

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import android.os.Handler
import android.os.Looper
import me.whynbnb.dudu.data.repository.SettingsRepository

/**
 * Sets the system clipboard and, when enabled in settings, clears it after a delay if the copied
 * text is still the current primary clip. A newer copy from this app replaces the pending clear.
 */
object ClipboardAutoClear {
    private val handler = Handler(Looper.getMainLooper())
    private var generation = 0L

    fun setPrimaryClip(context: Context, label: String, text: String) {
        val appContext = context.applicationContext
        val clipboard = appContext.getSystemService(ClipboardManager::class.java) ?: return
        clipboard.setPrimaryClip(ClipData.newPlainText(label, text))
        scheduleClear(appContext, text)
    }

    private fun scheduleClear(appContext: Context, expectedText: String) {
        val delaySeconds = SettingsRepository.getInstance(appContext).clipboardAutoClearSeconds.value
        if (delaySeconds <= 0) {
            generation++
            handler.removeCallbacksAndMessages(null)
            return
        }
        val token = ++generation
        handler.removeCallbacksAndMessages(null)
        handler.postDelayed(
            {
                if (token != generation) return@postDelayed
                val clipboard = appContext.getSystemService(ClipboardManager::class.java)
                    ?: return@postDelayed
                val current =
                    runCatching {
                        clipboard.primaryClip
                            ?.takeIf { it.itemCount > 0 }
                            ?.getItemAt(0)
                            ?.coerceToText(appContext)
                            ?.toString()
                    }.getOrNull()
                if (current != expectedText) return@postDelayed
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    clipboard.clearPrimaryClip()
                } else {
                    clipboard.setPrimaryClip(ClipData.newPlainText("", ""))
                }
            },
            delaySeconds * 1000L,
        )
    }
}
