package me.whynbnb.dudu.ui.screens.Files

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TextEditorToolsTest {
    @Test
    fun `highlights keywords strings comments and numbers`() {
        val text = "val answer = 42 // comment\nprintln(\"hello\")"
        val tokens = SyntaxHighlighter.tokens(text, "Main.kt")
        assertTrue(tokens.any { it.kind == SyntaxTokenKind.Keyword && text.substring(it.start, it.end) == "val" })
        assertTrue(tokens.any { it.kind == SyntaxTokenKind.Number && text.substring(it.start, it.end) == "42" })
        assertTrue(tokens.any { it.kind == SyntaxTokenKind.Comment && text.substring(it.start, it.end) == "// comment" })
        assertTrue(tokens.any { it.kind == SyntaxTokenKind.String && text.substring(it.start, it.end) == "\"hello\"" })
        // Tokens never overlap and are ordered.
        tokens.zipWithNext().forEach { (a, b) -> assertTrue(a.end <= b.start) }
    }

    @Test
    fun `respects comment style and skips unsupported files`() {
        val sh = SyntaxHighlighter.tokens("echo 1 # note", "run.sh")
        assertTrue(sh.any { it.kind == SyntaxTokenKind.Comment && it.start == 7 })
        assertTrue(SyntaxHighlighter.tokens("some text", "notes.txt").isEmpty())
    }

    @Test
    fun `counts and replaces matches case-insensitively`() {
        val text = "Foo foo FOO bar"
        assertEquals(3, TextSearch.countMatches(text, "foo"))
        assertEquals("x x x bar", TextSearch.replaceAll(text, "foo", "x"))
        assertEquals("Foo x FOO bar", TextSearch.replaceAll(text, "foo", "x", ignoreCase = false))
        assertEquals("$1 $1", TextSearch.replaceAll("foo foo", "foo", "$1"))
    }

    @Test
    fun `finds line starts and count`() {
        val text = "one\ntwo\nthree"
        assertEquals(3, TextSearch.lineCount(text))
        assertEquals(0, TextSearch.lineStartOffset(text, 1))
        assertEquals(4, TextSearch.lineStartOffset(text, 2))
        assertEquals(8, TextSearch.lineStartOffset(text, 3))
        assertNull(TextSearch.lineStartOffset(text, 4))
        assertNull(TextSearch.lineStartOffset(text, 0))
    }
}
