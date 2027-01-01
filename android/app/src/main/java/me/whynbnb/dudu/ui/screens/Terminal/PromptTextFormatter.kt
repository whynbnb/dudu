package me.whynbnb.dudu.ui.screens.Terminal

/** Normalizes composed terminal input before it is inserted or sent. */
object PromptTextFormatter {
    /**
     * Normalizes line endings and tidies whitespace while preserving content:
     * - CRLF and lone CR become LF
     * - trailing spaces/tabs on each line are removed
     * - runs of blank lines collapse to a single blank line
     * - leading/trailing blank lines are trimmed
     */
    fun tidy(text: String): String {
        if (text.isEmpty()) return text
        val lines = text.replace("\r\n", "\n").replace('\r', '\n').split('\n')
        val cleaned = lines.map { it.trimEnd(' ', '\t') }
        val result = mutableListOf<String>()
        var pendingBlank = false
        for (line in cleaned) {
            if (line.isEmpty()) {
                if (result.isNotEmpty()) pendingBlank = true
                continue
            }
            if (pendingBlank) {
                result += ""
                pendingBlank = false
            }
            result += line
        }
        return result.joinToString("\n")
    }
}
