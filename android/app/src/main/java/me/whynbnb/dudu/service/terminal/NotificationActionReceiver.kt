package me.whynbnb.dudu.service.terminal

import android.app.Application
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.RemoteInput

class NotificationActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.getIntExtra(EXTRA_NOTIFICATION_ID, 0)
        when (intent.action) {
            ACTION_DISMISS_PROGRAM -> {
                if (id != 0) {
                    NotificationManagerCompat.from(context).cancel(id)
                }
            }
            ACTION_SEND_ENTER,
            ACTION_SEND_ESCAPE -> {
                val tabId = intent.getStringExtra(EXTRA_TAB_ID) ?: return
                val text = if (intent.action == ACTION_SEND_ENTER) "\r" else "\u001b"
                val app = context.applicationContext as? Application ?: return
                TerminalSessionRepository.getInstance(app).writeTextToTab(tabId, text)
                if (id != 0) {
                    NotificationManagerCompat.from(context).cancel(id)
                }
            }
            ACTION_REPLY_TO_TAB -> {
                val tabId = intent.getStringExtra(EXTRA_TAB_ID) ?: return
                val reply =
                    RemoteInput.getResultsFromIntent(intent)
                        ?.getCharSequence(EXTRA_REPLY_TEXT)
                        ?.toString()
                        .orEmpty()
                if (reply.isNotEmpty()) {
                    val app = context.applicationContext as? Application ?: return
                    TerminalSessionRepository.getInstance(app)
                        .writeTextToTab(tabId, reply + "\r")
                }
                if (id != 0) {
                    NotificationManagerCompat.from(context).cancel(id)
                }
            }
        }
    }

    companion object {
        const val ACTION_DISMISS_PROGRAM = "me.whynbnb.dudu.action.DISMISS_PROGRAM_NOTIFICATION"
        const val ACTION_SEND_ENTER = "me.whynbnb.dudu.action.SEND_ENTER_TO_TAB"
        const val ACTION_SEND_ESCAPE = "me.whynbnb.dudu.action.SEND_ESCAPE_TO_TAB"
        const val ACTION_REPLY_TO_TAB = "me.whynbnb.dudu.action.REPLY_TO_TAB"
        const val EXTRA_NOTIFICATION_ID = "notification_id"
        const val EXTRA_TAB_ID = "tab_id"
        const val EXTRA_REPLY_TEXT = "reply_text"
    }
}
