package me.whynbnb.dudu.service.terminal

import org.junit.Assert.assertEquals
import org.junit.Test

class TabSessionPersistenceTest {
    @Test
    fun `snapshot round trips through json`() {
        val snapshot =
            SavedSessionSnapshot(
                activeId = "tab-2",
                tabs =
                    listOf(
                        SavedTabDescriptor(
                            id = "tab-1",
                            hostId = 4L,
                            displayName = "server",
                            transport = "SSH",
                            multiplexer = "tmux",
                            multiplexerSessionName = "main",
                        ),
                        SavedTabDescriptor(
                            id = "tab-2",
                            displayName = "local shell",
                            transport = "LocalShell",
                        ),
                    ),
            )
        val restored = TabSessionPersistence.decode(TabSessionPersistence.encode(snapshot))
        assertEquals(snapshot, restored)
    }

    @Test
    fun `corrupt json falls back to an empty snapshot`() {
        assertEquals(SavedSessionSnapshot(), TabSessionPersistence.decode("not json"))
    }
}
