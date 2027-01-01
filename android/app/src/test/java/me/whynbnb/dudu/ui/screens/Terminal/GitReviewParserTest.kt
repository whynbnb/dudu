package me.whynbnb.dudu.ui.screens.Terminal

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GitReviewParserTest {
    @Test
    fun `builds quoted git status and diff command`() {
        val command = GitReviewParser.command("/srv/it's app")
        assertTrue(command.startsWith("cd '/srv/it'\\''s app' && git status --porcelain=v1 -b"))
        assertTrue(command.contains(GitReviewParser.DIFF_MARKER))
        assertTrue(command.contains("git diff --no-color -- ."))
    }

    @Test
    fun `parses branch changes and diff`() {
        val output =
            """
            ## main...origin/main [ahead 1]
             M app.kt
            ?? notes.md
            A  added.txt

            ${GitReviewParser.DIFF_MARKER}
            diff --git a/app.kt b/app.kt
            +hello
            """.trimIndent()
        val parsed = GitReviewParser.parse(output)
        assertTrue(parsed.isRepo)
        assertEquals("main...origin/main [ahead 1]", parsed.branch)
        assertEquals(
            listOf(
                GitChange(" M", "app.kt"),
                GitChange("??", "notes.md"),
                GitChange("A ", "added.txt"),
            ),
            parsed.changes,
        )
        assertTrue(parsed.diff.contains("+hello"))
    }

    @Test
    fun `detects non git directory errors`() {
        val parsed = GitReviewParser.parse("fatal: not a git repository (or any parent): .git")
        assertFalse(parsed.isRepo)
        assertTrue(parsed.changes.isEmpty())
        assertEquals("", parsed.diff)
    }
}
