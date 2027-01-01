package me.whynbnb.dudu.service.logging

/** Bridges the diagnostic log path to the native Zig logger. */
object NativeDiagnosticLog {
    private val loadError: Throwable? =
        runCatching { System.loadLibrary("dudu_jni") }.exceptionOrNull()

    private external fun nativeSetLogPath(path: String?)

    fun setLogPath(path: String?) {
        if (loadError != null) return
        runCatching { nativeSetLogPath(path) }
    }
}
