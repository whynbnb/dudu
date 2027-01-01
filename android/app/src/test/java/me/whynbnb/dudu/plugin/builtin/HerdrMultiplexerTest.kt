package me.whynbnb.dudu.plugin.builtin

import me.whynbnb.dudu.plugin.api.RemoteMultiplexerSession
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class HerdrMultiplexerTest {
    @Test
    fun launchCreateAttachesDefaultOrNamedSession() {
        assertEquals(
            "exec herdr",
            HerdrMultiplexer.launchCommand(sessionName = "default", createIfMissing = true),
        )
        assertEquals(
            "exec herdr session attach 'dudu-1'",
            HerdrMultiplexer.launchCommand(sessionName = "dudu-1", createIfMissing = true),
        )
    }

    @Test
    fun launchQuotesSessionNames() {
        val command =
            HerdrMultiplexer.launchCommand(
                sessionName = "work'space; rm -rf /",
                createIfMissing = true,
            )

        assertEquals("exec herdr session attach 'work'\\''space; rm -rf /'", command)
    }

    @Test
    fun launchExistingChecksServerStatusBeforeAttach() {
        assertEquals(
            "if herdr status server --json 2>/dev/null | grep -Eq '\"running\"[[:space:]]*:[[:space:]]*true'; " +
                "then exec herdr; else printf 'herdr session %s is no longer available\\n' 'default'; " +
                "exec \"\${SHELL:-/bin/sh}\" -l; fi",
            HerdrMultiplexer.launchCommand(sessionName = "default", createIfMissing = false),
        )
        assertEquals(
            "if herdr --session 'dudu-1' status server --json 2>/dev/null | grep -Eq '\"running\"[[:space:]]*:[[:space:]]*true'; " +
                "then exec herdr session attach 'dudu-1'; else printf 'herdr session %s is no longer available\\n' 'dudu-1'; " +
                "exec \"\${SHELL:-/bin/sh}\" -l; fi",
            HerdrMultiplexer.launchCommand(sessionName = "dudu-1", createIfMissing = false),
        )
    }

    @Test
    fun launchExistingQuotesNamesWithMetacharacters() {
        val command =
            HerdrMultiplexer.launchCommand(
                sessionName = "main; printf 'x'",
                createIfMissing = false,
            )

        assertEquals(
            "if herdr --session 'main; printf '\\''x'\\''' status server --json 2>/dev/null | " +
                "grep -Eq '\"running\"[[:space:]]*:[[:space:]]*true'; " +
                "then exec herdr session attach 'main; printf '\\''x'\\'''; " +
                "else printf 'herdr session %s is no longer available\\n' 'main; printf '\\''x'\\'''; " +
                "exec \"\${SHELL:-/bin/sh}\" -l; fi",
            command,
        )
    }

    @Test
    fun listSessionsCommandUsesJsonAndChecksExecutable() {
        assertEquals(
            "if ! command -v herdr >/dev/null 2>&1; then printf 'herdr executable not found\\n' >&2; false; " +
                "else herdr session list --json 2>/dev/null; fi",
            HerdrMultiplexer.listSessionsCommand(),
        )
    }

    @Test
    fun parsesOnlyRunningSessionsFromSessionListJson() {
        val sessions =
            HerdrMultiplexer.parseSessions(
                """
                {"sessions":[
                  {"name":"default","default":true,"running":true,"socket_path":"/tmp/herdr.sock","session_dir":"/tmp"},
                  {"name":"work","default":false,"running":false,"socket_path":"/tmp/sessions/work/herdr.sock","session_dir":"/tmp/sessions/work"},
                  {"name":"agents","default":false,"running":true,"socket_path":"/tmp/sessions/agents/herdr.sock","session_dir":"/tmp/sessions/agents"}
                ]}
                """.trimIndent(),
            )

        assertEquals(
            listOf(
                RemoteMultiplexerSession(name = "default", attached = false),
                RemoteMultiplexerSession(name = "agents", attached = false),
            ),
            sessions,
        )
    }

    @Test
    fun prefersExistingRunningSessionWhenNoTargetWasChosen() {
        val running =
            listOf(
                RemoteMultiplexerSession(name = "work", attached = false),
                RemoteMultiplexerSession(name = "default", attached = false),
            )
        assertEquals("default", HerdrMultiplexer.preferredSessionName(running, emptySet()))
        assertEquals(
            "work",
            HerdrMultiplexer.preferredSessionName(
                listOf(RemoteMultiplexerSession(name = "work", attached = false)),
                emptySet(),
            ),
        )
        assertEquals("work", HerdrMultiplexer.preferredSessionName(running - running[1], emptySet()))
        assertEquals("default", HerdrMultiplexer.preferredSessionName(emptyList(), emptySet()))
    }

    @Test
    fun skipsMalformedEntriesAndInvalidJson() {
        assertEquals(
            emptyList<RemoteMultiplexerSession>(),
            HerdrMultiplexer.parseSessions("not json"),
        )
        assertEquals(
            listOf(RemoteMultiplexerSession(name = "x", attached = false)),
            HerdrMultiplexer.parseSessions("""{"sessions":[null,{"running":true},{"name":" "},{"name":"x","running":true}]}"""),
        )
    }
}
