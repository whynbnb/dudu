package me.whynbnb.dudu.ui.screens.Terminal

data class GitChange(
    val status: String,
    val path: String,
)

data class ParsedGitReview(
    val branch: String?,
    val changes: List<GitChange>,
    val diff: String,
    val isRepo: Boolean,
)

data class GitReviewState(
    val isLoading: Boolean = false,
    val loaded: Boolean = false,
    val branch: String? = null,
    val changes: List<GitChange> = emptyList(),
    val diff: String = "",
    val error: String? = null,
)

object GitReviewParser {
    const val DIFF_MARKER = "DUDU_DIFF_BEGIN"
    private const val MAX_DIFF_CHARS = 200_000
    private const val STATUS_CODES = " MADRCU?!"

    fun command(directory: String): String {
        val dir = directory.trim().ifEmpty { "." }
        return "cd ${shellQuote(dir)} && git status --porcelain=v1 -b && " +
            "printf '\\n$DIFF_MARKER\\n' && git diff --no-color -- ."
    }

    fun parse(output: String): ParsedGitReview {
        val normalized = output.replace("\r\n", "\n")
        val markerIndex = normalized.indexOf(DIFF_MARKER)
        val statusPart = if (markerIndex >= 0) normalized.substring(0, markerIndex) else normalized
        val diffRaw =
            if (markerIndex >= 0) {
                normalized.substring(markerIndex + DIFF_MARKER.length).trimStart('\n')
            } else {
                ""
            }
        val diff =
            if (diffRaw.length > MAX_DIFF_CHARS) {
                diffRaw.take(MAX_DIFF_CHARS) + "\n…"
            } else {
                diffRaw
            }
        var branch: String? = null
        val changes = mutableListOf<GitChange>()
        statusPart.lines().forEach { raw ->
            val line = raw.trimEnd('\r')
            if (line.startsWith("## ")) {
                branch = line.removePrefix("## ").trim()
                return@forEach
            }
            if (line.length < 4 || line[2] != ' ') return@forEach
            val status = line.substring(0, 2)
            if (status[0] !in STATUS_CODES || status[1] !in STATUS_CODES) return@forEach
            val path = line.substring(3).trim()
            if (path.isNotEmpty()) changes += GitChange(status, path)
        }
        val isRepo = branch != null || changes.isNotEmpty() || markerIndex >= 0
        return ParsedGitReview(branch, changes, diff, isRepo)
    }

    private fun shellQuote(value: String): String = "'" + value.replace("'", "'\\''") + "'"
}
