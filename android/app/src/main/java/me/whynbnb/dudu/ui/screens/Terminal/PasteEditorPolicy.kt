package me.whynbnb.dudu.ui.screens.Terminal

/** Decides when clipboard text should open the pre-paste editor. */
object PasteEditorPolicy {
    fun isMultiline(text: String): Boolean = text.indexOfAny(charArrayOf('\r', '\n')) >= 0

    fun lineCount(text: String): Int {
        if (text.isEmpty()) return 0
        return text.replace("\r\n", "\n").replace('\r', '\n').count { it == '\n' } + 1
    }
}
