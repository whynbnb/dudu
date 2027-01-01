package me.whynbnb.dudu.data.repository

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HostAppearanceStoreTest {
    @Test
    fun `round trips host styles`() {
        val styles =
            mapOf(
                1L to HostDisplayStyle(colorTag = HostColorTag.Red, production = true),
                2L to HostDisplayStyle(colorTag = HostColorTag.Green),
            )
        assertEquals(styles, HostAppearanceStore.parse(HostAppearanceStore.encode(styles)))
    }

    @Test
    fun `drops default styles and invalid entries`() {
        val raw =
            """{"hosts":{"1":{"colorTag":"None","production":false},"2":{"colorTag":"Blue","production":true},"x":{"colorTag":"Red"}}}"""
        assertEquals(
            mapOf(2L to HostDisplayStyle(colorTag = HostColorTag.Blue, production = true)),
            HostAppearanceStore.parse(raw),
        )
        assertEquals("{}", HostAppearanceStore.encode(emptyMap()))
    }

    @Test
    fun `invalid json becomes empty map`() {
        assertTrue(HostAppearanceStore.parse("not json").isEmpty())
        assertTrue(HostAppearanceStore.parse(null).isEmpty())
        assertFalse(HostDisplayStyle(HostColorTag.Blue).isDefault)
    }
}
