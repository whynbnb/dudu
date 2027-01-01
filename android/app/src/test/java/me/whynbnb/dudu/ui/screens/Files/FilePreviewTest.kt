package me.whynbnb.dudu.ui.screens.Files

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FilePreviewTest {
    @Test
    fun `classifies images text and markdown`() {
        assertEquals(
            FilePreviewKind.Image,
            FilePreviewClassifier.classify("photo.PNG", byteArrayOf(1, 2, 3), 3L),
        )
        assertEquals(
            FilePreviewKind.Markdown,
            FilePreviewClassifier.classify("README.md", "# Hello".toByteArray()),
        )
        assertEquals(
            FilePreviewKind.Text,
            FilePreviewClassifier.classify("server.log", "line one\nline two".toByteArray()),
        )
    }

    @Test
    fun `rejects binary and oversized previews`() {
        assertEquals(
            FilePreviewKind.Unsupported,
            FilePreviewClassifier.classify("archive.bin", byteArrayOf(0, 1, 2, 3)),
        )
        assertEquals(
            FilePreviewKind.Unsupported,
            FilePreviewClassifier.classify("huge.md", "x".toByteArray(), 2L * 1024 * 1024),
        )
        assertEquals(
            FilePreviewKind.Unsupported,
            FilePreviewClassifier.classify("huge.png", byteArrayOf(1), 8L * 1024 * 1024),
        )
    }

    @Test
    fun `parses markdown blocks`() {
        val blocks =
            MarkdownPreviewParser.parse(
                """
                # Title
                Intro line one
                intro line two

                - first
                2. second

                > quoted

                ```sh
                echo hi
                ```

                ---
                """.trimIndent()
            )
        assertEquals(MarkdownBlockType.Heading, blocks[0].type)
        assertEquals(1, blocks[0].level)
        assertEquals("Title", blocks[0].text)
        assertEquals(MarkdownBlockType.Paragraph, blocks[1].type)
        assertEquals("Intro line one intro line two", blocks[1].text)
        assertEquals(MarkdownBlockType.Bullet, blocks[2].type)
        assertEquals("first", blocks[2].text)
        assertEquals(MarkdownBlockType.Ordered, blocks[3].type)
        assertEquals(2, blocks[3].level)
        assertEquals(MarkdownBlockType.Quote, blocks[4].type)
        assertEquals("quoted", blocks[4].text)
        assertEquals(MarkdownBlockType.Code, blocks[5].type)
        assertEquals("echo hi", blocks[5].text)
        assertEquals(MarkdownBlockType.Divider, blocks[6].type)
    }

    @Test
    fun `strips inline markdown formatting`() {
        val plain =
            MarkdownPreviewParser.stripInlineMarkdown(
                "**bold** and *italic* with `code` and [link](https://example.com) and snake_case_name"
            )
        assertTrue(plain.contains("bold and italic with code and link"))
        assertTrue(plain.contains("snake_case_name"))
    }
}
