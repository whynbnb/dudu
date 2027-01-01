package me.whynbnb.dudu.service.terminal

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationManagerCompat

class NotificationActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_DISMISS_PROGRAM) return
        val id = intent.getIntExtra(EXTRA_NOTIFICATION_ID, 0)
        if (id != 0) {
            NotificationManagerCompat.from(context).cancel(id)
        }
    }

    companion object {
        const val ACTION_DISMISS_PROGRAM = "me.whynbnb.dudu.action.DISMISS_PROGRAM_NOTIFICATION"
        const val EXTRA_NOTIFICATION_ID = "notification_id"
    }
}
