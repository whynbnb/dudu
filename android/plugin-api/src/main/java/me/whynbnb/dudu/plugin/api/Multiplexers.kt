package me.whynbnb.dudu.plugin.api

data class RemoteMultiplexerSession(
    val name: String,
    val attached: Boolean,
)

/**
 * Every method returns a shell command or parses its output; dudu runs the commands.
 * Quote interpolated values with [Shell.quote].
 */
interface MultiplexerProvider {
    /** Persisted in host profiles and backups; never change it. */
    val id: String

    /** Exits 0 when the multiplexer is installed. */
    fun availabilityCommand(): String

    /** Must exit 0 even when there are no sessions. */
    fun listSessionsCommand(): String

    fun parseSessions(output: String): List<RemoteMultiplexerSession>

    fun launchCommand(sessionName: String, createIfMissing: Boolean): String

    /**
     * Session to attach to when no target was chosen yet and a tab is being opened.
     * Return null to let dudu allocate its usual dudu-N session.
     */
    fun preferredSessionName(
        remoteSessions: Collection<RemoteMultiplexerSession>,
        localSessionNames: Collection<String>,
    ): String? = null
}

object Shell {
    fun quote(value: String): String = "'" + value.replace("'", "'\\''") + "'"
}
