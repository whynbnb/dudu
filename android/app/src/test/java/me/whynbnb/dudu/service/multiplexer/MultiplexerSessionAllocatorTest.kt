package me.whynbnb.dudu.service.multiplexer

import me.whynbnb.dudu.plugin.api.RemoteMultiplexerSession
import org.junit.Assert.assertEquals
import org.junit.Test

class MultiplexerSessionAllocatorTest {
    @Test
    fun reusesHighestDetachedDuduSessionOutsideLocalTabs() {
        val reusable = MultiplexerSessionAllocator.reusableDetachedDuduSessionName(
            remoteSessions = listOf(
                RemoteMultiplexerSession("dudu-1", attached = false),
                RemoteMultiplexerSession("dudu-2", attached = false),
                RemoteMultiplexerSession("dudu-3", attached = false),
                RemoteMultiplexerSession("dudu-5", attached = true),
                RemoteMultiplexerSession("dudu-7-extra", attached = false),
            ),
            localSessionNames = listOf("dudu-3"),
        )

        assertEquals("dudu-2", reusable)
    }

    @Test
    fun doesNotReuseAttachedOrLocalDuduSessions() {
        val reusable = MultiplexerSessionAllocator.reusableDetachedDuduSessionName(
            remoteSessions = listOf(
                RemoteMultiplexerSession("dudu-1", attached = true),
                RemoteMultiplexerSession("dudu-2", attached = false),
                RemoteMultiplexerSession("work", attached = false),
            ),
            localSessionNames = listOf("dudu-2"),
        )

        assertEquals(null, reusable)
    }

    @Test
    fun skipsUsedRemoteAndLocalNames() {
        val next = MultiplexerSessionAllocator.nextDuduSessionName(
            remoteSessions = listOf(
                RemoteMultiplexerSession("dudu-1", attached = false),
                RemoteMultiplexerSession("main", attached = true),
                RemoteMultiplexerSession("dudu-3", attached = false),
            ),
            localSessionNames = listOf("dudu-2"),
        )

        assertEquals("dudu-4", next)
    }

    @Test
    fun ignoresPrefixCollisions() {
        val next = MultiplexerSessionAllocator.nextDuduSessionName(
            remoteSessions = listOf(RemoteMultiplexerSession("dudu-2", attached = false)),
            localSessionNames = listOf("dudu-1-extra"),
        )

        assertEquals("dudu-1", next)
    }
}
