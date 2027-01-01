package me.whynbnb.dudu.data.repository

import org.junit.Assert.assertEquals
import org.junit.Test

class RecentConnectionRepositoryTest {
    @Test
    fun `parse ignores invalid and duplicate entries`() {
        assertEquals(listOf(7L, 3L, 1L), RecentConnectionRepository.parse(" 7, abc,3,7,,1 "))
    }

    @Test
    fun `serialize caps entries and round trips`() {
        val ids = (1L..20L).toList()
        val serialized = RecentConnectionRepository.serialize(ids)
        assertEquals((1L..8L).toList(), RecentConnectionRepository.parse(serialized))
    }
}
