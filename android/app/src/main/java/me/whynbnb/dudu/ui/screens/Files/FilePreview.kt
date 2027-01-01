package me.whynbnb.dudu.ui.screens.Files

enum class FilePreviewKind {
    Image,
    Markdown,
    Text,
    Unsupported,
}

enum class MarkdownBlockType {
    Heading,
    Paragraph,
    Bullet,
    Ordered,
    Quote,
    Code,
    Divider,
}

data class MarkdownBlock(
    val type: MarkdownBlockType,
    val text: String,
    val level: Int = 0,
)

object FilePreviewClassifier {
    const val MAX_TEXT_PREVIEW_BYTES = 512 * 1024
    const val MAX_IMAGE_PREVIEW_BYTES = 4 * 1024 * 1024

    private val imageExtensions = setOf("png", "jpg", "jpeg", "gif", "webp", "bmp")
    private val markdownExtensions = setOf("md", "markdown", "mdown", "mkd")

    fun classify(name: String, bytes: ByteArray, sizeBytes: Long? = null): FilePreviewKind {
        val totalSize = maxOf(sizeBytes ?: 0L, bytes.size.toLong())
        val extension = name.substringAfterLast('.', "").lowercase()
        if (extension in imageExtensions) {
            return if (totalSize <= MAX_IMAGE_PREVIEW_BYTES) FilePreviewKind.Image
            else FilePreviewKind.Unsupported
        }
        if (totalSize > MAX_TEXT_PREVIEW_BYTES) return FilePreviewKind.Unsupported
        if (!isLikelyText(bytes)) return FilePreviewKind.Unsupported
        return if (extension in markdownExtensions) FilePreviewKind.Markdown else FilePreviewKind.Text
    }

    fun isLikelyText(bytes: ByteArray): Boolean {
        if (bytes.isEmpty()) return true
        val sampleLength = minOf(bytes.size, 8192)
        var suspicious = 0
        for (index in 0 until sampleLength) {
            val value = bytes[index].toInt() and 0xFF
            if (value == 0) return false
            val isControl =
                value < 0x09 ||
                    (value in 0x0E..0x1F) ||
                    value == 0x7F ||
                    value in 0x80..0x9F
            if (isControl) suspicious += 1
        }
        return suspicious * 20 <= sampleLength
    }
}

object MarkdownPreviewParser {
    private val headingRegex = Regex("^\\s{0,3}(#{1,6})\\s+(.*?)\\s*#*\\s*$")
    private val bulletRegex = Regex("^\\s*[-*+]\\s+(.*)$")
    private val orderedRegex = Regex("^\\s*(\\d+)[.)]\\s+(.*)$")
    private val quoteRegex = Regex("^\\s*>\\s?(.*)$")
    private val dividerRegex = Regex("^\\s*([-*_])(\\s*\\1){2,}\\s*$")
    private val imageRegex = Regex("!\\[([^\\]]*)\\]\\([^)]*\\)")
    private val linkRegex = Regex("\\[([^\\]]+)\\]\\([^)]*\\)")
    private val inlineCodeRegex = Regex("`([^`]+)`")
    private val boldRegex = Regex("(\\*\\*|__)(.+?)\\1")
    private val italicRegex = Regex("(?<![\\w*_])[*_]([^*_\\n]+)[*_](?![\\w*_])")

    fun parse(markdown: String): List<MarkdownBlock> {
        val lines = markdown.replace("\r\n", "\n").replace('\r', '\n').split('\n')
        val blocks = mutableListOf<MarkdownBlock>()
        val paragraph = mutableListOf<String>()
        val quote = mutableListOf<String>()
        var index = 0

        fun flushParagraph() {
            if (paragraph.isEmpty()) return
            blocks += MarkdownBlock(MarkdownBlockType.Paragraph, paragraph.joinToString(" "))
            paragraph.clear()
        }

        fun flushQuote() {
            if (quote.isEmpty()) return
            blocks += MarkdownBlock(MarkdownBlockType.Quote, quote.joinToString("\n"))
            quote.clear()
        }

        while (index < lines.size) {
            val line = lines[index]
            val trimmed = line.trim()
            if (trimmed.startsWith("```")) {
                flushParagraph()
                flushQuote()
                val code = mutableListOf<String>()
                index += 1
                while (index < lines.size && !lines[index].trim().startsWith("```")) {
                    code += lines[index]
                    index += 1
                }
                blocks +=
                    MarkdownBlock(
                        type = MarkdownBlockType.Code,
                        text = code.joinToString("\n"),
                        level = 0,
                    )
                index += 1
                continue
            }
            if (trimmed.isEmpty()) {
                flushParagraph()
                flushQuote()
                index += 1
                continue
            }
            val quoteMatch = quoteRegex.matchEntire(line)
            if (quoteMatch != null) {
                flushParagraph()
                quote += quoteMatch.groupValues[1]
                index += 1
                continue
            }
            flushQuote()
            val headingMatch = headingRegex.matchEntire(line)
            if (headingMatch != null) {
                flushParagraph()
                blocks +=
                    MarkdownBlock(
                        type = MarkdownBlockType.Heading,
                        text = headingMatch.groupValues[2].trim(),
                        level = headingMatch.groupValues[1].length,
                    )
                index += 1
                continue
            }
            if (dividerRegex.matches(line)) {
                flushParagraph()
                blocks += MarkdownBlock(MarkdownBlockType.Divider, "")
                index += 1
                continue
            }
            val bulletMatch = bulletRegex.matchEntire(line)
            if (bulletMatch != null) {
                flushParagraph()
                blocks += MarkdownBlock(MarkdownBlockType.Bullet, bulletMatch.groupValues[1].trim())
                index += 1
                continue
            }
            val orderedMatch = orderedRegex.matchEntire(line)
            if (orderedMatch != null) {
                flushParagraph()
                blocks +=
                    MarkdownBlock(
                        type = MarkdownBlockType.Ordered,
                        text = orderedMatch.groupValues[2].trim(),
                        level = orderedMatch.groupValues[1].toIntOrNull() ?: 1,
                    )
                index += 1
                continue
            }
            paragraph += trimmed
            index += 1
        }
        flushParagraph()
        flushQuote()
        return blocks
    }

    fun stripInlineMarkdown(text: String): String {
        var result = text
        result = imageRegex.replace(result) { it.groupValues[1] }
        result = linkRegex.replace(result) { it.groupValues[1] }
        result = inlineCodeRegex.replace(result) { it.groupValues[1] }
        result = boldRegex.replace(result) { it.groupValues[2] }
        result = italicRegex.replace(result) { it.groupValues[1] }
        return result.replace("\\`", "`").replace("\\*", "*").replace("\\_", "_")
    }
}
