package me.whynbnb.dudu.service.backup

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class ScheduledBackupBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != Intent.ACTION_BOOT_COMPLETED) return
        ScheduledBackupManager.getInstance(context).reschedule()
    }
}
