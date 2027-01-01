package me.whynbnb.dudu.plugin.builtin

import me.whynbnb.dudu.plugin.api.MultiplexerProvider
import me.whynbnb.dudu.plugin.api.RemoteMultiplexerSession
import me.whynbnb.dudu.plugin.api.Shell
import org.json.JSONException
import org.json.JSONObject

object HerdrMultiplexer : MultiplexerProvider {
    override val id: String = "herdr"

    override fun availabilityCommand(): String = "command -v herdr >/dev/null 2>&1"

    override fun listSessionsCommand(): String =
        "if ! command -v herdr >/dev/null 2>&1; then printf 'herdr executable not found\\n' >&2; false; " +
            "else herdr session list --json 2>/dev/null; fi"

    override fun parseSessions(output: String): List<RemoteMultiplexerSession> {
        val trimmed = output.trim()
        if (trimmed.isEmpty()) return emptyList()
        return try {
            val sessions = JSONObject(trimmed).optJSONArray("sessions") ?: return emptyList()
            buildList {
                for (index in 0 until sessions.length()) {
                    val session = sessions.optJSONObject(index) ?: continue
                    val name = session.optString("name").trim()
                    if (name.isEmpty() || !session.optBoolean("running", false)) continue
                    add(RemoteMultiplexerSession(name = name, attached = false))
                }
            }
        } catch (_: JSONException) {
            emptyList()
        }
    }

    override fun launchCommand(sessionName: String, createIfMissing: Boolean): String {
        val target = Shell.quote(sessionName)
        val attach = if (sessionName == DEFAULT_SESSION) "herdr" else "herdr session attach $target"
        if (createIfMissing) return "exec $attach"
        val status =
            if (sessionName == DEFAULT_SESSION) "herdr status server --json"
            else "herdr --session $target status server --json"
        return "if $status 2>/dev/null | grep -Eq '\"running\"[[:space:]]*:[[:space:]]*true'; then exec $attach; " +
            "else printf 'herdr session %s is no longer available\\n' $target; exec \"\${SHELL:-/bin/sh}\" -l; fi"
    }

    override fun preferredSessionName(
        remoteSessions: Collection<RemoteMultiplexerSession>,
        localSessionNames: Collection<String>,
    ): String? {
        val running = remoteSessions.map { it.name }
        if (DEFAULT_SESSION in running) return DEFAULT_SESSION
        return running.firstOrNull { it !in localSessionNames } ?: DEFAULT_SESSION
    }

    private const val DEFAULT_SESSION = "default"
}
