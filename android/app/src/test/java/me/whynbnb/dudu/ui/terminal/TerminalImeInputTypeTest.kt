package me.whynbnb.dudu.ui.terminal

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TerminalImeInputTypeTest {

    @Test
    fun `resolves password-style terminal input type when autocorrect is enabled`() {
        val inputType = terminalImeInputType(disableAutocorrect = false)
        assertEquals(0xA0091, inputType)
        assertTrue((inputType and android.text.InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD) != 0)
    }

    @Test
    fun `uses null input type when autocorrect is disabled`() {
        assertEquals(0x0, terminalImeInputType(disableAutocorrect = true))
    }

    @Test
    fun `private ime options include toolbar and microphone suppression hints`() {
        assertTrue(TERMINAL_PRIVATE_IME_OPTIONS.contains("disableToolbar=true"))
        assertTrue(TERMINAL_PRIVATE_IME_OPTIONS.contains("noMicrophoneKey"))
    }
}
