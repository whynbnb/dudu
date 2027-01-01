package me.whynbnb.dudu.service.terminal

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.RemoteInput
import me.whynbnb.dudu.MainActivity
import me.whynbnb.dudu.R
import me.whynbnb.dudu.plugin.api.ProgramState
import me.whynbnb.dudu.plugin.api.ProgramStatus

class ProgramStatusNotifier(private val context: Context) {
    private val manager = NotificationManagerCompat.from(context)

    fun notify(tabId: String, label: String, status: ProgramStatus) {
        if (!manager.areNotificationsEnabled()) return
        ensureChannel()
        val tapIntent =
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(EXTRA_TAB_ID, tabId)
            }
        val tap =
            PendingIntent.getActivity(
                context,
                notificationId(tabId),
                tapIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
        val icon = ProgramIcons.forName(status.app)
        val text = describe(status)
        val dismissIntent =
            Intent(context, NotificationActionReceiver::class.java).apply {
                action = NotificationActionReceiver.ACTION_DISMISS_PROGRAM
                putExtra(NotificationActionReceiver.EXTRA_NOTIFICATION_ID, notificationId(tabId))
            }
        val dismissPending =
            PendingIntent.getBroadcast(
                context,
                notificationId(tabId),
                dismissIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
        fun inputPending(action: String, requestOffset: Int): PendingIntent {
            val inputIntent =
                Intent(context, NotificationActionReceiver::class.java).apply {
                    this.action = action
                    putExtra(NotificationActionReceiver.EXTRA_NOTIFICATION_ID, notificationId(tabId))
                    putExtra(NotificationActionReceiver.EXTRA_TAB_ID, tabId)
                }
            return PendingIntent.getBroadcast(
                context,
                notificationId(tabId) + requestOffset,
                inputIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
        }
        val enterPending = inputPending(NotificationActionReceiver.ACTION_SEND_ENTER, 1)
        val escapePending = inputPending(NotificationActionReceiver.ACTION_SEND_ESCAPE, 2)
        val replyPending = inputPending(NotificationActionReceiver.ACTION_REPLY_TO_TAB, 3)
        val replyRemoteInput =
            RemoteInput.Builder(NotificationActionReceiver.EXTRA_REPLY_TEXT)
                .setLabel(context.getString(R.string.notification_action_reply_hint))
                .build()
        val replyAction =
            NotificationCompat.Action.Builder(
                    0,
                    context.getString(R.string.notification_action_reply),
                    replyPending,
                )
                .addRemoteInput(replyRemoteInput)
                .build()
        val notification =
            NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(icon?.drawable ?: R.drawable.ic_notification)
                .apply { icon?.brandColor?.takeIf { it != BLACK }?.let { setColor(it.toInt()) } }
                .setContentTitle(label)
                .setContentText(text)
                .setStyle(NotificationCompat.BigTextStyle().bigText(text))
                .setAutoCancel(true)
                .setCategory(if (status.state == ProgramState.Error) NotificationCompat.CATEGORY_ERROR else NotificationCompat.CATEGORY_STATUS)
                .setContentIntent(tap)
                .addAction(0, context.getString(R.string.notification_action_open), tap)
                .addAction(replyAction)
                .addAction(0, context.getString(R.string.notification_action_send_enter), enterPending)
                .addAction(0, context.getString(R.string.notification_action_send_escape), escapePending)
                .addAction(0, context.getString(R.string.notification_action_dismiss), dismissPending)
                .build()
        runCatching { manager.notify(notificationId(tabId), notification) }
    }

    fun cancel(tabId: String) {
        manager.cancel(notificationId(tabId))
    }

    fun notifyDesktop(tabId: String, label: String, title: String, body: String) {
        if (!manager.areNotificationsEnabled()) return
        ensureDesktopChannel()
        val id = desktopNotificationId(tabId)
        val tapIntent =
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(EXTRA_TAB_ID, tabId)
            }
        val tap =
            PendingIntent.getActivity(
                context,
                id,
                tapIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
        val dismissIntent =
            Intent(context, NotificationActionReceiver::class.java).apply {
                action = NotificationActionReceiver.ACTION_DISMISS_PROGRAM
                putExtra(NotificationActionReceiver.EXTRA_NOTIFICATION_ID, id)
            }
        val dismissPending =
            PendingIntent.getBroadcast(
                context,
                id,
                dismissIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
        val titleText = title.ifBlank { label }
        val bodyText = body.ifBlank { label }
        val notification =
            NotificationCompat.Builder(context, DESKTOP_CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_notification)
                .setContentTitle(titleText)
                .setContentText(bodyText)
                .setStyle(NotificationCompat.BigTextStyle().bigText(bodyText))
                .setAutoCancel(true)
                .setCategory(NotificationCompat.CATEGORY_REMINDER)
                .setContentIntent(tap)
                .addAction(0, context.getString(R.string.notification_action_open), tap)
                .addAction(0, context.getString(R.string.notification_action_dismiss), dismissPending)
                .build()
        runCatching { manager.notify(id, notification) }
    }

    fun cancelDesktop(tabId: String) {
        manager.cancel(desktopNotificationId(tabId))
    }

    private fun ensureDesktopChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val system = context.getSystemService(NotificationManager::class.java) ?: return
        if (system.getNotificationChannel(DESKTOP_CHANNEL_ID) != null) return
        val channel =
            NotificationChannel(
                DESKTOP_CHANNEL_ID,
                context.getString(R.string.desktop_notification_channel_name),
                NotificationManager.IMPORTANCE_DEFAULT,
            )
        channel.description = context.getString(R.string.desktop_notification_channel_description)
        system.createNotificationChannel(channel)
    }

    private fun desktopNotificationId(tabId: String): Int =
        DESKTOP_NOTIFICATION_ID_BASE + (tabId.hashCode() and 0xffff)

    private fun describe(status: ProgramStatus): String {
        status.message?.let { return it }
        val program = status.app ?: status.title ?: context.getString(R.string.program_status_default_program)
        val action =
            when (status.state) {
                ProgramState.Blocked ->
                    when (status.kind) {
                        "permission" -> R.string.program_status_needs_permission
                        "question" -> R.string.program_status_has_question
                        "auth" -> R.string.program_status_needs_sign_in
                        else -> R.string.program_status_needs_input
                    }
                ProgramState.Done -> R.string.program_status_done
                ProgramState.Error -> R.string.program_status_failed
                ProgramState.Working, ProgramState.Idle -> R.string.program_status_working
            }
        return context.getString(action, program)
    }

    private fun ensureChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val system = context.getSystemService(NotificationManager::class.java) ?: return
        if (system.getNotificationChannel(CHANNEL_ID) != null) return
        val channel =
            NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.program_status_channel_name),
                NotificationManager.IMPORTANCE_DEFAULT,
            )
        channel.description = context.getString(R.string.program_status_channel_description)
        system.createNotificationChannel(channel)
    }

    private fun notificationId(tabId: String): Int = NOTIFICATION_ID_BASE + (tabId.hashCode() and 0xffff)

     companion object {
        const val EXTRA_TAB_ID = "me.whynbnb.dudu.extra.PROGRAM_STATUS_TAB"
        private const val CHANNEL_ID = "program_status"
        private const val DESKTOP_CHANNEL_ID = "desktop_notification"
        private const val NOTIFICATION_ID_BASE = 0x7501_0000
        private const val DESKTOP_NOTIFICATION_ID_BASE = 0x7502_0000
        const val BLACK = 0xFF000000
    }
}
