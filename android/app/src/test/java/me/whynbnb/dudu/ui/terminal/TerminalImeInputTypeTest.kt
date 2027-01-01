package me.whynbnb.dudu.ui.terminal

import android.text.InputType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TerminalImeInputTypeTest {

    @Test
    fun `uses standard text input when autocorrect is enabled`() {
        val inputType = terminalImeInputType(disableAutocorrect = false)
        assertEquals(
            InputType.TYPE_CLASS_TEXT or
                InputType.TYPE_TEXT_FLAG_MULTI_LINE or
                InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS,
            inputType,
        )
        assertTrue((inputType and InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD) == 0)
    }

    @Test
    fun `uses password-style text input when autocorrect is disabled`() {
        val inputType = terminalImeInputType(disableAutocorrect = true)
        assertEquals(
            InputType.TYPE_CLASS_TEXT or
                InputType.TYPE_TEXT_FLAG_MULTI_LINE or
                InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS or
                InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD,
            inputType,
        )
    }
}
