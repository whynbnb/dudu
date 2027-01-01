package me.whynbnb.dudu.ui.terminal

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CommandSnippetToolsTest {
    @Test
    fun `finds custom variables in order without duplicates`() {
        val command = "ssh {{ user }}@{{host}} -p {{port}} && echo {{target}} {{target}}"
        assertEquals(listOf("user", "host", "port", "target"), CommandSnippetTemplate.variables(command))
        assertEquals(listOf("target"), CommandSnippetTemplate.customVariables(command))
    }

    @Test
    fun `renders builtin and custom variables while preserving unknown tokens`() {
        val rendered =
            CommandSnippetTemplate.render(
                "cd {{pwd}} && ssh {{ user }}@{{host}} -p {{port}} {{missing}}",
                mapOf(
                    "pwd" to "/srv/app",
                    "user" to "deploy",
                    "host" to "example.com",
                    "port" to "2222",
                ),
            )
        assertEquals("cd /srv/app && ssh deploy@example.com -p 2222 {{missing}}", rendered)
    }

    @Test
    fun `round trips snippet packs`() {
        val snippets =
            listOf(
                CommandSnippet(id = "a", name = "deploy", command = "ssh {{user}}@{{host}}"),
                CommandSnippet(id = "b", name = "logs", command = "tail -f /var/log/syslog"),
            )
        val decoded = CommandSnippetPackCodec.decode(CommandSnippetPackCodec.encode(snippets))
        assertEquals(snippets, decoded)
    }

    @Test
    fun `accepts raw snippet list and rejects invalid packs`() {
        val raw = """[{"id":"x","name":"list","command":"ls -la"}]"""
        assertEquals(1, CommandSnippetPackCodec.decode(raw)?.size)
        assertNull(CommandSnippetPackCodec.decode(""))
        assertNull(CommandSnippetPackCodec.decode("not json"))
    }

    @Test
    fun `merges packs without duplicating existing snippets`() {
        val existing = listOf(CommandSnippet(id = "a", name = "list", command = "ls"))
        val incoming =
            listOf(
                CommandSnippet(id = "a", name = "list", command = "ls"),
                CommandSnippet(id = "b", name = "disk", command = "df -h"),
            )
        val merged = CommandSnippetPackCodec.merge(existing, incoming)
        assertEquals(listOf("list", "disk"), merged.map { it.name })
        assertEquals(2, merged.map { it.id }.toSet().size)
    }
}
