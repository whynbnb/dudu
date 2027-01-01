package me.whynbnb.dudu.service.terminal

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ConnectionLifecycleTest {
    @Test
    fun `closed statuses require a new connection`() {
        assertTrue(SessionStatus.Disconnected.isClosedConnection())
        assertTrue(SessionStatus.Error.isClosedConnection())
    }

    @Test
    fun `live statuses do not reconnect on open`() {
        assertFalse(SessionStatus.Connecting.isClosedConnection())
        assertFalse(SessionStatus.Connected.isClosedConnection())
        assertFalse(SessionStatus.Reconnecting.isClosedConnection())
    }
}
