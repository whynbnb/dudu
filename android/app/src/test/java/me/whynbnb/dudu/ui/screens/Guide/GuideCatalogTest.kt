package me.whynbnb.dudu.ui.screens.Guide

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GuideCatalogTest {

    @Test
    fun `catalog ids are unique and cover every category`() {
        val ids = GuideCatalog.topics.map { it.id }
        assertEquals(ids.size, ids.toSet().size)
        assertEquals(
            GuideCategory.entries.toSet(),
            GuideCatalog.topics.map { it.category }.toSet(),
        )
        assertTrue(GuideCatalog.topics.any { it.level == GuideLevel.Beginner })
        assertTrue(GuideCatalog.topics.any { it.level == GuideLevel.Advanced })
    }

    @Test
    fun `popular topics point at real catalog entries`() {
        GuideCatalog.popularTopicIds.forEach { id ->
            assertTrue("missing popular topic $id", GuideCatalog.topicById(id) != null)
        }
        assertNull(GuideCatalog.topicById(null))
        assertNull(GuideCatalog.topicById("missing-topic"))
    }

    @Test
    fun `search requires every token and covers title summary and body`() {
        assertTrue(
            GuideSearch.matches(
                title = "Tabs and session persistence",
                summary = "tmux and zmx",
                body = "Use **tmux** on the server.",
                query = "tmux session",
            )
        )
        assertFalse(
            GuideSearch.matches(
                title = "Files and SFTP",
                summary = "Transfer queue",
                body = "Upload and download",
                query = "files rsync",
            )
        )
        assertTrue(
            GuideSearch.matches(
                title = "Anything",
                summary = "Anything",
                body = "Anything",
                query = "   ",
            )
        )
    }

    @Test
    fun `snippet extracts cleaned matching line and collapses whitespace`() {
        val body =
            """
            ## Heading
            - Use **tmux**   on the server to keep work alive.
            - Another line
            """.trimIndent()
        val snippet = GuideSearch.snippet(body, "tmux", maxChars = 120)
        assertEquals("Use tmux on the server to keep work alive.", snippet)
        assertNull(GuideSearch.snippet(body, "not-present"))
    }

    @Test
    fun `snippet truncates long lines around match`() {
        val body = "prefix ".repeat(30) + "needle" + " suffix".repeat(30)
        val snippet = GuideSearch.snippet(body, "needle", maxChars = 40).orEmpty()
        assertTrue(snippet.contains("needle"))
        assertTrue(snippet.startsWith("…"))
        assertTrue(snippet.endsWith("…"))
        assertTrue(snippet.length <= 42)
    }

    @Test
    fun `language folder falls back to english`() {
        assertEquals("zh", GuideCatalog.languageFolder("zh"))
        assertEquals("zh", GuideCatalog.languageFolder("zh-CN"))
        assertEquals("en", GuideCatalog.languageFolder("en"))
        assertEquals("en", GuideCatalog.languageFolder(null))
    }

    @Test
    fun `every topic has english and chinese markdown files`() {
        val root = File("src/main/assets/guide")
        assertTrue("guide assets directory missing: ${root.absolutePath}", root.isDirectory)
        GuideCatalog.topics.forEach { topic ->
            listOf("en", "zh").forEach { language ->
                val file = File(root, "$language/${topic.assetName}")
                assertTrue("missing guide asset ${file.path}", file.isFile)
                val text = file.readText()
                assertTrue("empty guide asset ${file.path}", text.isNotBlank())
                assertTrue(
                    "guide asset ${file.path} should contain markdown headings",
                    text.contains("## "),
                )
            }
        }
    }
}
