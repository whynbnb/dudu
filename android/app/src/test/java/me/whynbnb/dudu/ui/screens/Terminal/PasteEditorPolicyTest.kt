package me.whynbnb.dudu.ui.screens.Terminal

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PasteEditorPolicyTest {
    @Test
    fun `single line text is pasted directly`() {
        assertFalse(PasteEditorPolicy.isMultiline("ls -la"))
        assertFalse(PasteEditorPolicy.isMultiline(""))
    }

    @Test
    fun `lf and cr make text multiline`() {
        assertTrue(PasteEditorPolicy.isMultiline("echo one\necho two"))
        assertTrue(PasteEditorPolicy.isMultiline("one\rtwo"))
        assertTrue(PasteEditorPolicy.isMultiline("one\r\ntwo"))
    }

    @Test
    fun `line count handles crlf as one break`() {
        assertEquals(0, PasteEditorPolicy.lineCount(""))
        assertEquals(1, PasteEditorPolicy.lineCount("single"))
        assertEquals(3, PasteEditorPolicy.lineCount("a\r\nb\nc"))
        assertEquals(2, PasteEditorPolicy.lineCount("a\rb"))
    }
}
