package me.whynbnb.dudu.ui.screens.Guide

import android.content.Context
import androidx.annotation.StringRes
import java.util.Locale
import me.whynbnb.dudu.R
import me.whynbnb.dudu.ui.screens.Files.MarkdownPreviewParser

enum class GuideCategory(
    @StringRes val labelRes: Int,
) {
    GettingStarted(R.string.guide_category_getting_started),
    Daily(R.string.guide_category_daily),
    FilesNetwork(R.string.guide_category_files_network),
    Workflow(R.string.guide_category_workflow),
    Reference(R.string.guide_category_reference),
}

enum class GuideLevel(
    @StringRes val labelRes: Int,
) {
    Beginner(R.string.guide_level_beginner),
    Intermediate(R.string.guide_level_intermediate),
    Advanced(R.string.guide_level_advanced),
}

data class GuideTopic(
    val id: String,
    val category: GuideCategory,
    val level: GuideLevel,
    @StringRes val titleRes: Int,
    @StringRes val summaryRes: Int,
    val assetName: String = "$id.md",
) {
    val assetPath: String
        get() = "guide/$assetName"
}

object GuideCatalog {
    val topics: List<GuideTopic> =
        listOf(
            GuideTopic(
                id = "quick-start",
                category = GuideCategory.GettingStarted,
                level = GuideLevel.Beginner,
                titleRes = R.string.guide_topic_quick_start_title,
                summaryRes = R.string.guide_topic_quick_start_summary,
            ),
            GuideTopic(
                id = "connections",
                category = GuideCategory.GettingStarted,
                level = GuideLevel.Beginner,
                titleRes = R.string.guide_topic_connections_title,
                summaryRes = R.string.guide_topic_connections_summary,
            ),
            GuideTopic(
                id = "keys-auth",
                category = GuideCategory.GettingStarted,
                level = GuideLevel.Beginner,
                titleRes = R.string.guide_topic_keys_title,
                summaryRes = R.string.guide_topic_keys_summary,
            ),
            GuideTopic(
                id = "terminal",
                category = GuideCategory.Daily,
                level = GuideLevel.Beginner,
                titleRes = R.string.guide_topic_terminal_title,
                summaryRes = R.string.guide_topic_terminal_summary,
            ),
            GuideTopic(
                id = "tools",
                category = GuideCategory.Daily,
                level = GuideLevel.Intermediate,
                titleRes = R.string.guide_topic_tools_title,
                summaryRes = R.string.guide_topic_tools_summary,
            ),
            GuideTopic(
                id = "tabs-sessions",
                category = GuideCategory.Daily,
                level = GuideLevel.Intermediate,
                titleRes = R.string.guide_topic_tabs_title,
                summaryRes = R.string.guide_topic_tabs_summary,
            ),
            GuideTopic(
                id = "files",
                category = GuideCategory.FilesNetwork,
                level = GuideLevel.Intermediate,
                titleRes = R.string.guide_topic_files_title,
                summaryRes = R.string.guide_topic_files_summary,
            ),
            GuideTopic(
                id = "network",
                category = GuideCategory.FilesNetwork,
                level = GuideLevel.Advanced,
                titleRes = R.string.guide_topic_network_title,
                summaryRes = R.string.guide_topic_network_summary,
            ),
            GuideTopic(
                id = "agent",
                category = GuideCategory.Workflow,
                level = GuideLevel.Advanced,
                titleRes = R.string.guide_topic_agent_title,
                summaryRes = R.string.guide_topic_agent_summary,
            ),
            GuideTopic(
                id = "security",
                category = GuideCategory.Workflow,
                level = GuideLevel.Beginner,
                titleRes = R.string.guide_topic_security_title,
                summaryRes = R.string.guide_topic_security_summary,
            ),
            GuideTopic(
                id = "backup",
                category = GuideCategory.Workflow,
                level = GuideLevel.Beginner,
                titleRes = R.string.guide_topic_backup_title,
                summaryRes = R.string.guide_topic_backup_summary,
            ),
            GuideTopic(
                id = "settings",
                category = GuideCategory.Reference,
                level = GuideLevel.Beginner,
                titleRes = R.string.guide_topic_settings_title,
                summaryRes = R.string.guide_topic_settings_summary,
            ),
            GuideTopic(
                id = "troubleshooting",
                category = GuideCategory.Reference,
                level = GuideLevel.Intermediate,
                titleRes = R.string.guide_topic_troubleshooting_title,
                summaryRes = R.string.guide_topic_troubleshooting_summary,
            ),
            GuideTopic(
                id = "advanced",
                category = GuideCategory.Reference,
                level = GuideLevel.Advanced,
                titleRes = R.string.guide_topic_advanced_title,
                summaryRes = R.string.guide_topic_advanced_summary,
            ),
        )

    val popularTopicIds: List<String> =
        listOf("quick-start", "terminal", "files", "troubleshooting")

    fun topicById(id: String?): GuideTopic? =
        if (id.isNullOrBlank()) null else topics.firstOrNull { it.id == id }

    fun topicsIn(category: GuideCategory): List<GuideTopic> =
        topics.filter { it.category == category }

    fun languageFolder(language: String?): String =
        if (language?.startsWith("zh", ignoreCase = true) == true) "zh" else "en"

    fun languageFolderForLocale(locale: Locale?): String =
        languageFolder(locale?.language)

    fun readTopic(context: Context, language: String?, topic: GuideTopic): String? =
        runCatching {
            context.assets
                .open("${topic.assetPath.substringBeforeLast('/')}/${languageFolder(language)}/${topic.assetName}")
                .bufferedReader()
                .use { it.readText() }
        }.getOrNull()
}

object GuideSearch {
    private val tokenSplit = Regex("\\s+")
    private val markdownLinePrefix = Regex("^\\s*(#{1,6}\\s+|[-*+]\\s+|\\d+[.)]\\s+|>\\s?)")

    fun matches(
        title: String,
        summary: String,
        body: String,
        query: String,
    ): Boolean {
        val tokens = tokens(query)
        if (tokens.isEmpty()) return true
        val haystack = (title + "\n" + summary + "\n" + body).lowercase(Locale.ROOT)
        return tokens.all { haystack.contains(it) }
    }

    fun snippet(
        body: String,
        query: String,
        maxChars: Int = 120,
    ): String? {
        val tokens = tokens(query)
        if (tokens.isEmpty()) return null
        val line =
            body.lineSequence()
                .map { it.trim() }
                .firstOrNull { line ->
                    val lower = line.lowercase(Locale.ROOT)
                    tokens.any { lower.contains(it) }
                }
                ?: return null
        val clean =
            MarkdownPreviewParser
                .stripInlineMarkdown(line.replace(markdownLinePrefix, ""))
                .replace(Regex("\\s+"), " ")
                .trim()
        if (clean.length <= maxChars) return clean
        val token = tokens.firstOrNull { clean.lowercase(Locale.ROOT).contains(it) } ?: tokens.first()
        val matchIndex = clean.lowercase(Locale.ROOT).indexOf(token).coerceAtLeast(0)
        val start = (matchIndex - maxChars / 3).coerceIn(0, (clean.length - maxChars).coerceAtLeast(0))
        val end = (start + maxChars).coerceAtMost(clean.length)
        val prefix = if (start > 0) "…" else ""
        val suffix = if (end < clean.length) "…" else ""
        return "$prefix${clean.substring(start, end).trim()}$suffix"
    }

    private fun tokens(query: String): List<String> =
        query
            .trim()
            .lowercase(Locale.ROOT)
            .split(tokenSplit)
            .map { it.trim() }
            .filter { it.isNotEmpty() }
}
