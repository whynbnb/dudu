package me.whynbnb.dudu.ui.screens.Terminal

import me.whynbnb.dudu.service.terminal.TerminalSnapshot
import me.whynbnb.dudu.ui.terminal.extractSelectionText

enum class QuickSelectKind {
    Url,
    Localhost,
    Ip,
    Path,
    Hash,
}

data class QuickSelectItem(val text: String, val kind: QuickSelectKind)

object QuickSelectScanner {
    private val pattern =
        Regex(
            """(https?://[^\s<>"']+)|((?:localhost|127\.0\.0\.1|0\.0\.0\.0):\d{2,5}(?:/[^\s<>"']*)?)|(\b(?:\d{1,3}\.){3}\d{1,3}(?::\d{2,5})?\b)|((?:~|/)[A-Za-z0-9._\-/@:+]+)|(\b[0-9a-f]{7,40}\b)"""
        )
    private val trailingPunctuation = charArrayOf('.', ',', ';', ')', ']', '}', '"', '\'')

    fun scan(snapshot: TerminalSnapshot?): List<QuickSelectItem> {
        if (snapshot == null || snapshot.codepoints.isEmpty()) return emptyList()
        val text = extractSelectionText(snapshot, 0 until snapshot.codepoints.size) ?: return emptyList()
        val seen = LinkedHashSet<String>()
        val items = mutableListOf<QuickSelectItem>()
        for (match in pattern.findAll(text)) {
            val raw =
                when {
                    match.groups[1] != null -> match.groups[1]!!.value.trimEnd(*trailingPunctuation)
                    match.groups[2] != null -> match.groups[2]!!.value.trimEnd(*trailingPunctuation)
                    match.groups[3] != null -> match.groups[3]!!.value
                    match.groups[4] != null -> match.groups[4]!!.value.trimEnd(*trailingPunctuation)
                    match.groups[5] != null -> match.groups[5]!!.value
                    else -> continue
                }
            if (raw.length < 2 || raw == "/" || raw.startsWith("//")) continue
            val kind =
                when {
                    match.groups[1] != null -> QuickSelectKind.Url
                    match.groups[2] != null -> QuickSelectKind.Localhost
                    match.groups[3] != null -> QuickSelectKind.Ip
                    match.groups[4] != null -> QuickSelectKind.Path
                    else -> QuickSelectKind.Hash
                }
            if (seen.add(raw)) {
                items.add(QuickSelectItem(raw, kind))
                if (items.size >= 40) break
            }
        }
        return items
    }
}
