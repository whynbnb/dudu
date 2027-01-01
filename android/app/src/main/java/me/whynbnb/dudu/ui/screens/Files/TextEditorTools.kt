package me.whynbnb.dudu.ui.screens.Files

enum class SyntaxTokenKind {
    Comment,
    String,
    Number,
    Keyword,
}

data class SyntaxToken(
    val start: Int,
    val end: Int,
    val kind: SyntaxTokenKind,
)

object SyntaxHighlighter {
    private val shellKeywords =
        setOf(
            "if", "then", "else", "elif", "fi", "for", "while", "until", "do", "done",
            "case", "esac", "in", "function", "export", "local", "readonly", "return",
            "true", "false",
        )
    private val jvmKeywords =
        setOf(
            "package", "import", "class", "interface", "enum", "object", "data", "sealed",
            "fun", "val", "var", "if", "else", "when", "for", "while", "do", "return",
            "break", "continue", "try", "catch", "finally", "throw", "private", "public",
            "protected", "internal", "override", "open", "abstract", "suspend", "null",
            "true", "false", "is", "as", "in", "this", "super", "new", "static", "final",
        )
    private val pythonKeywords =
        setOf(
            "def", "class", "import", "from", "as", "if", "elif", "else", "for", "while",
            "try", "except", "finally", "raise", "return", "yield", "with", "lambda",
            "pass", "break", "continue", "and", "or", "not", "in", "is", "None", "True",
            "False", "async", "await", "self", "global", "nonlocal",
        )
    private val jsKeywords =
        setOf(
            "import", "from", "export", "default", "const", "let", "var", "function",
            "return", "if", "else", "for", "while", "do", "switch", "case", "break",
            "continue", "class", "extends", "new", "try", "catch", "finally", "throw",
            "async", "await", "typeof", "instanceof", "in", "of", "null", "undefined",
            "true", "false", "this",
        )
    private val goKeywords =
        setOf(
            "package", "import", "func", "var", "const", "type", "struct", "interface",
            "if", "else", "for", "range", "switch", "case", "default", "break", "continue",
            "return", "go", "defer", "select", "chan", "map", "nil", "true", "false",
        )
    private val rustKeywords =
        setOf(
            "fn", "let", "mut", "const", "static", "struct", "enum", "trait", "impl",
            "for", "while", "loop", "if", "else", "match", "return", "break", "continue",
            "pub", "use", "mod", "crate", "self", "super", "async", "await", "move",
            "where", "type", "in", "as", "true", "false", "None", "Some", "Ok", "Err",
        )
    private val zigKeywords =
        setOf(
            "const", "var", "fn", "pub", "export", "if", "else", "while", "for", "switch",
            "return", "break", "continue", "struct", "enum", "union", "error", "try",
            "catch", "defer", "comptime", "inline", "orelse", "and", "or", "null",
            "true", "false", "unreachable",
        )
    private val jsonKeywords = setOf("true", "false", "null")

    private val stringPattern = Regex("\"(?:\\\\.|[^\"\\\\])*\"|'(?:\\\\.|[^'\\\\])*'|`(?:\\\\.|[^`\\\\])*`")
    private val numberPattern = Regex("\\b\\d+(?:\\.\\d+)?\\b")
    private val wordPattern = Regex("\\b[A-Za-z_][A-Za-z0-9_]*\\b")
    private val lineCommentPattern = Regex("//[^\\n]*")
    private val blockCommentPattern = Regex("/\\*[\\s\\S]*?\\*/")
    private val hashCommentPattern = Regex("#[^\\n]*")

    private enum class CommentStyle {
        C,
        Hash,
        None,
    }

    private data class Candidate(
        val start: Int,
        val end: Int,
        val kind: SyntaxTokenKind,
        val priority: Int,
    )

    fun tokens(text: String, fileName: String): List<SyntaxToken> {
        if (text.isEmpty() || text.length > MAX_HIGHLIGHT_CHARS) return emptyList()
        val extension = fileName.substringAfterLast('.', "").lowercase()
        val keywords = keywordsFor(extension) ?: return emptyList()
        val commentStyle = commentStyleFor(extension)
        val candidates = mutableListOf<Candidate>()

        fun addMatches(regex: Regex, kind: SyntaxTokenKind, priority: Int, filter: (String) -> Boolean = { true }) {
            regex.findAll(text).forEach { match ->
                if (filter(match.value)) {
                    candidates += Candidate(match.range.first, match.range.last + 1, kind, priority)
                }
            }
        }

        when (commentStyle) {
            CommentStyle.C -> {
                addMatches(lineCommentPattern, SyntaxTokenKind.Comment, 0)
                addMatches(blockCommentPattern, SyntaxTokenKind.Comment, 0)
            }
            CommentStyle.Hash -> addMatches(hashCommentPattern, SyntaxTokenKind.Comment, 0)
            CommentStyle.None -> Unit
        }
        addMatches(stringPattern, SyntaxTokenKind.String, 1)
        addMatches(numberPattern, SyntaxTokenKind.Number, 2)
        addMatches(wordPattern, SyntaxTokenKind.Keyword, 3) { it in keywords }

        val sorted =
            candidates.sortedWith(
                compareBy<Candidate> { it.start }
                    .thenBy { it.priority }
                    .thenByDescending { it.end }
            )
        val result = mutableListOf<SyntaxToken>()
        var cursor = 0
        for (candidate in sorted) {
            if (candidate.start < cursor) continue
            result += SyntaxToken(candidate.start, candidate.end, candidate.kind)
            cursor = candidate.end
        }
        return result
    }

    private fun keywordsFor(extension: String): Set<String>? =
        when (extension) {
            "sh", "bash", "zsh", "ksh", "fish" -> shellKeywords
            "kt", "kts", "java" -> jvmKeywords
            "py" -> pythonKeywords
            "js", "jsx", "ts", "tsx", "mjs", "cjs" -> jsKeywords
            "go" -> goKeywords
            "rs" -> rustKeywords
            "zig" -> zigKeywords
            "json" -> jsonKeywords
            else -> null
        }

    private fun commentStyleFor(extension: String): CommentStyle =
        when (extension) {
            "sh", "bash", "zsh", "ksh", "fish", "py" -> CommentStyle.Hash
            "kt", "kts", "java", "js", "jsx", "ts", "tsx", "mjs", "cjs", "go", "rs", "zig" ->
                CommentStyle.C
            else -> CommentStyle.None
        }

    const val MAX_HIGHLIGHT_CHARS = 200_000
}

object TextSearch {
    fun countMatches(text: String, query: String, ignoreCase: Boolean = true): Int {
        if (query.isEmpty()) return 0
        var count = 0
        var index = 0
        while (index <= text.length - query.length) {
            val found = text.indexOf(query, index, ignoreCase = ignoreCase)
            if (found < 0) break
            count += 1
            index = found + query.length
        }
        return count
    }

    fun replaceAll(
        text: String,
        query: String,
        replacement: String,
        ignoreCase: Boolean = true,
    ): String {
        if (query.isEmpty()) return text
        val builder = StringBuilder(text.length)
        var index = 0
        while (index <= text.length - query.length) {
            val found = text.indexOf(query, index, ignoreCase = ignoreCase)
            if (found < 0) {
                builder.append(text, index, text.length)
                return builder.toString()
            }
            builder.append(text, index, found)
            builder.append(replacement)
            index = found + query.length
        }
        builder.append(text, index, text.length)
        return builder.toString()
    }

    fun lineCount(text: String): Int = if (text.isEmpty()) 1 else text.count { it == '\n' } + 1

    fun lineStartOffset(text: String, line: Int): Int? {
        if (line < 1) return null
        if (line == 1) return 0
        var currentLine = 1
        text.forEachIndexed { index, char ->
            if (char == '\n') {
                currentLine += 1
                if (currentLine == line) return index + 1
            }
        }
        return null
    }
}
