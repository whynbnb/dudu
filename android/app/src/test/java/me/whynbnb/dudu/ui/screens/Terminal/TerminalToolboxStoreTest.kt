package me.whynbnb.dudu.ui.screens.Terminal

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TerminalToolboxStoreTest {

    @Test
    fun `default order contains every built-in item once`() {
        val order = TerminalToolboxStore.defaultOrder
        assertEquals(TerminalToolboxItem.entries.size, order.size)
        assertEquals(TerminalToolboxItem.entries.map { it.id }, order)
    }

    @Test
    fun `normalize order preserves custom order and appends missing items`() {
        val normalized = TerminalToolboxStore.normalizeOrder(listOf("search", "unknown", "tabs", "search"))
        assertEquals("search", normalized.first())
        assertEquals("tabs", normalized[1])
        assertEquals(TerminalToolboxItem.entries.size, normalized.size)
        assertTrue("new" in normalized)
    }

    @Test
    fun `hidden ids drop settings and unknown items`() {
        val hidden = TerminalToolboxStore.normalizeHidden(listOf("tabs", "settings", "missing"))
        assertEquals(setOf("tabs"), hidden)
    }

    @Test
    fun `visible items follow custom order and keep settings available`() {
        val order = listOf("search", "tabs", "settings")
        val visible =
            TerminalToolboxStore.visibleItems(
                order = order,
                hiddenIds = setOf("tabs", "settings"),
            )
        assertEquals("search", visible.first().id)
        assertTrue(visible.any { it == TerminalToolboxItem.Settings })
        assertTrue(visible.none { it.id == "tabs" })
    }

    @Test
    fun `parse and serialize round trip custom toolbox preferences`() {
        val order = listOf("git", "agent", "tabs")
        val parsed = TerminalToolboxStore.parseOrder(TerminalToolboxStore.serialize(order))
        assertEquals("git", parsed.first())
        assertEquals("agent", parsed[1])

        val hidden = TerminalToolboxStore.parseHidden("prompt,settings,broadcast")
        assertEquals(setOf("prompt", "broadcast"), hidden)
    }
}
