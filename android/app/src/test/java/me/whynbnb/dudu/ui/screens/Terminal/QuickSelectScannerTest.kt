package me.whynbnb.dudu.ui.screens.Terminal

import me.whynbnb.dudu.service.terminal.TerminalSnapshot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class QuickSelectScannerTest {
    private fun snapshotOf(text: String): TerminalSnapshot {
        val cols = text.length.coerceAtLeast(1)
        val codepoints = IntArray(cols) { index -> text.getOrNull(index)?.code ?: 32 }
        return TerminalSnapshot(
            cols = cols,
            rows = 1,
            cursorX = 0,
            cursorY = 0,
            cursorVisible = false,
            defaultBgArgb = 0,
            defaultFgArgb = 0,
            codepoints = codepoints,
            fgArgb = IntArray(cols),
            bgArgb = IntArray(cols),
            flags = ByteArray(cols),
        )
    }

    @Test
    fun `finds urls localhost paths and hashes`() {
        val items =
            QuickSelectScanner.scan(
                snapshotOf("open https://example.com/a and localhost:3000/tmp /etc/hosts deadbeef")
            )
        assertTrue(items.any { it.kind == QuickSelectKind.Url && it.text == "https://example.com/a" })
        assertTrue(items.any { it.kind == QuickSelectKind.Localhost && it.text == "localhost:3000/tmp" })
        assertTrue(items.any { it.kind == QuickSelectKind.Path && it.text == "/etc/hosts" })
        assertTrue(items.any { it.kind == QuickSelectKind.Hash && it.text == "deadbeef" })
    }

    @Test
    fun `trims trailing punctuation from urls`() {
        val items = QuickSelectScanner.scan(snapshotOf("see https://example.com."))
        assertEquals(listOf("https://example.com"), items.filter { it.kind == QuickSelectKind.Url }.map { it.text })
    }

    @Test
    fun `deduplicates repeated values`() {
        val items = QuickSelectScanner.scan(snapshotOf("localhost:8080 localhost:8080"))
        assertEquals(1, items.count { it.kind == QuickSelectKind.Localhost })
    }
}
