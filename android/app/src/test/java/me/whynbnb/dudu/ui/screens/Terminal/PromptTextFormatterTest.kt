package me.whynbnb.dudu.ui.screens.Terminal

import org.junit.Assert.assertEquals
import org.junit.Test

class PromptTextFormatterTest {
    @Test
    fun `normalizes crlf and lone cr to newlines`() {
        assertEquals("one\ntwo\nthree", PromptTextFormatter.tidy("one\r\ntwo\rthree"))
    }

    @Test
    fun `trims trailing whitespace on each line`() {
        assertEquals("line one\nline two", PromptTextFormatter.tidy("line one   \nline two\t\t"))
    }

    @Test
    fun `collapses blank lines and trims leading and trailing blanks`() {
        val input = "\n\nfirst\n\n\n\nsecond\n\n  \n\nthird\n\n"
        assertEquals("first\n\nsecond\n\nthird", PromptTextFormatter.tidy(input))
    }

    @Test
    fun `keeps indentation intact`() {
        assertEquals("    indented\n  two", PromptTextFormatter.tidy("    indented\n  two"))
    }

    @Test
    fun `empty input stays empty`() {
        assertEquals("", PromptTextFormatter.tidy(""))
    }
}
