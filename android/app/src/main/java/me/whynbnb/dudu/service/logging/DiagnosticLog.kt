package me.whynbnb.dudu.service.logging

import android.content.Context
import android.util.Log as AndroidLog
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Logcat-compatible facade that optionally mirrors logs into a bounded file.
 * Enabled only when the user turns on diagnostic logging in settings.
 */
object DiagnosticLog {
    private const val MAX_LOG_BYTES = 1024 * 1024L
    private val lock = Any()
    private val timeFormat = SimpleDateFormat("MM-dd HH:mm:ss.SSS", Locale.US)

    @Volatile private var enabled = false
    @Volatile private var logFile: File? = null

    fun configure(context: Context, enabled: Boolean) {
        val dir = File(context.applicationContext.filesDir, "diagnostics").apply { mkdirs() }
        val file = File(dir, "dudu.log")
        synchronized(lock) {
            logFile = file
            this.enabled = enabled
        }
        NativeDiagnosticLog.setLogPath(if (enabled) file.absolutePath else null)
    }

    fun isEnabled(): Boolean = enabled

    fun currentFile(context: Context): File =
        logFile ?: File(context.applicationContext.filesDir, "diagnostics/dudu.log")

    fun clear(context: Context) {
        synchronized(lock) {
            val file = currentFile(context)
            runCatching { file.delete() }
            runCatching { File(file.parentFile, "${file.name}.1").delete() }
        }
    }

    fun read(context: Context): String {
        synchronized(lock) {
            val file = currentFile(context)
            return runCatching { if (file.exists()) file.readText() else "" }.getOrDefault("")
        }
    }

    fun d(tag: String, msg: String) {
        AndroidLog.d(tag, msg)
        append("D", tag, msg, null)
    }

    fun w(tag: String, msg: String) {
        AndroidLog.w(tag, msg)
        append("W", tag, msg, null)
    }

    fun e(tag: String, msg: String) {
        AndroidLog.e(tag, msg)
        append("E", tag, msg, null)
    }

    fun e(tag: String, msg: String, tr: Throwable) {
        AndroidLog.e(tag, msg, tr)
        append("E", tag, msg, tr)
    }

    fun w(tag: String, msg: String, tr: Throwable) {
        AndroidLog.w(tag, msg, tr)
        append("W", tag, msg, tr)
    }

    fun i(tag: String, msg: String) {
        AndroidLog.i(tag, msg)
        append("I", tag, msg, null)
    }

    private fun append(level: String, tag: String, msg: String, tr: Throwable?) {
        if (!enabled) return
        val file = logFile ?: return
        val timestamp = synchronized(lock) { timeFormat.format(Date()) }
        val detail = tr?.stackTraceToString()?.let { "\n$it" }.orEmpty()
        val line = "$timestamp $level/$tag: $msg$detail\n"
        synchronized(lock) {
            runCatching {
                val parent = file.parentFile
                if (parent != null && !parent.exists()) parent.mkdirs()
                if (file.exists() && file.length() + line.toByteArray().size > MAX_LOG_BYTES) {
                    val previous = File(file.parentFile, "${file.name}.1")
                    previous.delete()
                    file.renameTo(previous)
                }
                file.appendText(line)
            }
        }
    }
}
