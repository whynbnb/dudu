package me.whynbnb.dudu.service.backup

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import me.whynbnb.dudu.data.backup.DuduBackupRepository
import me.whynbnb.dudu.data.db.AppDatabase
import me.whynbnb.dudu.data.security.SecretCipher
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class BackupInterval(val hours: Int) {
    Daily(24),
    Weekly(168);

    companion object {
        fun fromName(value: String?): BackupInterval? =
            entries.find { it.name == value }
    }
}

data class ScheduledBackupState(
    val interval: BackupInterval? = null,
    val destinationUri: String? = null,
    val hasPassphrase: Boolean = false,
    val lastRunMs: Long? = null,
    val lastSuccess: Boolean? = null,
)

/**
 * Stores a scheduled backup destination (a persistable SAF URI) and optional
 * master passphrase encrypted with Android Keystore, and keeps an inexact
 * AlarmManager repeat alarm in sync with the configuration.
 */
class ScheduledBackupManager private constructor(context: Context) {
    private val appContext = context.applicationContext
    private val prefs =
        appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _state = MutableStateFlow(loadState())
    val state: StateFlow<ScheduledBackupState> = _state.asStateFlow()

    fun configure(
        interval: BackupInterval?,
        destinationUri: String?,
        passphrase: String? = null,
        updatePassphrase: Boolean = false,
    ) {
        val normalizedUri = destinationUri?.trim()?.takeIf { it.isNotEmpty() }
        val effectiveInterval = interval?.takeIf { !normalizedUri.isNullOrBlank() }
        val editor = prefs.edit()
        if (effectiveInterval == null) {
            editor.putString(KEY_INTERVAL, "")
        } else {
            editor.putString(KEY_INTERVAL, effectiveInterval.name)
        }
        editor.putString(KEY_URI, normalizedUri.orEmpty())
        if (updatePassphrase) {
            val encrypted =
                passphrase?.takeIf { it.isNotEmpty() }?.let(SecretCipher::encrypt).orEmpty()
            editor.putString(KEY_PASSPHRASE, encrypted)
        }
        editor.apply()
        _state.value = loadState()
        syncAlarm()
    }

    fun reschedule() {
        syncAlarm()
    }

    suspend fun runScheduledBackup() {
        val current = loadState()
        val uriString = current.destinationUri ?: return
        val interval = current.interval ?: return
        val passphrase =
            SecretCipher.decrypt(prefs.getString(KEY_PASSPHRASE, "").orEmpty())
                .takeIf { it.isNotEmpty() }
        val success =
            try {
                val repository =
                    DuduBackupRepository(AppDatabase.getInstance(appContext), appContext)
                val bytes = repository.createBackup(passphrase?.toCharArray())
                writeBackup(Uri.parse(uriString), bytes)
                true
            } catch (_: Throwable) {
                false
            }
        recordRun(success)
    }

    private fun writeBackup(uri: Uri, bytes: ByteArray) {
        val output =
            runCatching {
                    appContext.contentResolver.openOutputStream(uri, "wt")
                }
                .getOrNull()
                ?: appContext.contentResolver.openOutputStream(uri)
                ?: error("Cannot open backup destination")
        output.use { it.write(bytes) }
    }

    private fun recordRun(success: Boolean) {
        prefs.edit()
            .putLong(KEY_LAST_RUN, System.currentTimeMillis())
            .putBoolean(KEY_LAST_SUCCESS, success)
            .apply()
        _state.value = loadState()
    }

    private fun loadState(): ScheduledBackupState {
        val interval = BackupInterval.fromName(prefs.getString(KEY_INTERVAL, null))
        val uri = prefs.getString(KEY_URI, null)?.takeIf { it.isNotBlank() }
        val hasPassphrase = prefs.getString(KEY_PASSPHRASE, null)?.isNotBlank() == true
        val lastRun = prefs.getLong(KEY_LAST_RUN, 0L).takeIf { it > 0L }
        val lastSuccess =
            if (lastRun != null) prefs.getBoolean(KEY_LAST_SUCCESS, false) else null
        return ScheduledBackupState(
            interval = interval?.takeIf { uri != null },
            destinationUri = uri,
            hasPassphrase = hasPassphrase,
            lastRunMs = lastRun,
            lastSuccess = lastSuccess,
        )
    }

    private fun syncAlarm() {
        val alarmManager = appContext.getSystemService(AlarmManager::class.java) ?: return
        val pendingIntent = pendingIntent(create = false)
        alarmManager.cancel(pendingIntent)
        val state = loadState()
        val interval = state.interval ?: return
        if (state.destinationUri.isNullOrBlank()) return
        val intervalMs = interval.hours * 60L * 60L * 1000L
        val triggerAt = System.currentTimeMillis() + intervalMs
        val scheduled = pendingIntent(create = true)
        runCatching {
            alarmManager.setInexactRepeating(
                AlarmManager.RTC_WAKEUP,
                triggerAt,
                intervalMs,
                scheduled,
            )
        }
    }

    private fun pendingIntent(create: Boolean): PendingIntent {
        val intent =
            Intent(appContext, ScheduledBackupReceiver::class.java)
                .setAction(ScheduledBackupReceiver.ACTION_RUN_SCHEDULED_BACKUP)
        val flags =
            (if (create) PendingIntent.FLAG_UPDATE_CURRENT else PendingIntent.FLAG_NO_CREATE) or
                PendingIntent.FLAG_IMMUTABLE
        return PendingIntent.getBroadcast(appContext, REQUEST_CODE, intent, flags)
            ?: PendingIntent.getBroadcast(
                appContext,
                REQUEST_CODE,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
    }

    companion object {
        private const val PREFS_NAME = "dudu_scheduled_backup"
        private const val KEY_INTERVAL = "interval"
        private const val KEY_URI = "destination_uri"
        private const val KEY_PASSPHRASE = "passphrase"
        private const val KEY_LAST_RUN = "last_run_ms"
        private const val KEY_LAST_SUCCESS = "last_success"
        private const val REQUEST_CODE = 4172

        @Volatile
        private var instance: ScheduledBackupManager? = null

        fun getInstance(context: Context): ScheduledBackupManager =
            instance ?: synchronized(this) {
                instance
                    ?: ScheduledBackupManager(context.applicationContext).also { instance = it }
            }
    }
}
