package me.whynbnb.dudu.service.ssh

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class HostEnvironmentTest {
    @Test
    fun `parses lines with comments export prefix quotes and duplicates`() {
        val text =
            """
            # comment
            FOO=bar
            export TOKEN="secret value"
            SPACED = hello world
            QUOTED='it is quoted'
            BAD-KEY=ignored
            no_equals
            FOO=override
            EMPTY=
            """.trimIndent()
        assertEquals(
            listOf(
                HostEnvironmentVariable("FOO", "override"),
                HostEnvironmentVariable("TOKEN", "secret value"),
                HostEnvironmentVariable("SPACED", "hello world"),
                HostEnvironmentVariable("QUOTED", "it is quoted"),
                HostEnvironmentVariable("EMPTY", ""),
            ),
            HostEnvironment.parse(text),
        )
    }

    @Test
    fun `normalizes text by dropping invalid lines`() {
        assertEquals(
            "A=1\nB=two words",
            HostEnvironment.normalizeText("A=1\nbroken\nB=two words"),
        )
    }

    @Test
    fun `merges exports before post connect command`() {
        val merged =
            HostEnvironment.mergeIntoPostConnect(
                "API_KEY=abc123\nGREETING=it's me",
                "cd /srv",
            )
        assertEquals(
            "export API_KEY='abc123'; export GREETING='it'\\''s me'; cd /srv",
            merged,
        )
        assertEquals(
            "export A='1'",
            HostEnvironment.mergeIntoPostConnect("A=1", null),
        )
        assertNull(HostEnvironment.mergeIntoPostConnect("", "  "))
        assertEquals("echo hi", HostEnvironment.mergeIntoPostConnect("", " echo hi "))
    }
}
