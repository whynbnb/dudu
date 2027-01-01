package me.whynbnb.dudu.ui.screens.Guide

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import me.whynbnb.dudu.R
import me.whynbnb.dudu.ui.components.DuduCard
import me.whynbnb.dudu.ui.components.DuduIcon
import me.whynbnb.dudu.ui.components.DuduIconButton
import me.whynbnb.dudu.ui.components.DuduText
import me.whynbnb.dudu.ui.components.DuduTextField
import me.whynbnb.dudu.ui.screens.Files.MarkdownBlock
import me.whynbnb.dudu.ui.screens.Files.MarkdownBlockType
import me.whynbnb.dudu.ui.screens.Files.MarkdownPreviewParser
import me.whynbnb.dudu.ui.theme.DuduColors
import me.whynbnb.dudu.ui.theme.DuduShapes
import me.whynbnb.dudu.ui.theme.DuduTypography

private val GuideWideLayoutBreakpoint = 700.dp
private val GuideContentMaxWidth = 760.dp

private data class GuideTopicViewData(
    val topic: GuideTopic,
    val title: String,
    val summary: String,
    val categoryLabel: String,
    val levelLabel: String,
    val body: String?,
)

@Composable
fun GuideScreen(
    initialTopicId: String? = null,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = DuduColors.current
    val typography = DuduTypography.current
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val language = remember(configuration) { configuration.locales[0].language }
    var query by rememberSaveable { mutableStateOf("") }
    var selectedTopicId by rememberSaveable { mutableStateOf(initialTopicId) }

    val topics =
        remember(language) {
            GuideCatalog.topics.associate { topic ->
                topic.id to GuideCatalog.readTopic(context, language, topic)
            }
        }
    val items =
        GuideCatalog.topics.map { topic ->
            GuideTopicViewData(
                topic = topic,
                title = stringResource(topic.titleRes),
                summary = stringResource(topic.summaryRes),
                categoryLabel = stringResource(topic.category.labelRes),
                levelLabel = stringResource(topic.level.labelRes),
                body = topics[topic.id],
            )
        }
    val trimmedQuery = query.trim()
    val filtered =
        if (trimmedQuery.isEmpty()) {
            items
        } else {
            items.filter { item ->
                GuideSearch.matches(
                    title = item.title,
                    summary = item.summary,
                    body = item.body.orEmpty(),
                    query = trimmedQuery,
                )
            }
        }

    Box(
        modifier =
            modifier
                .fillMaxSize()
                .background(colors.background)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .imePadding(),
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val wide = maxWidth >= GuideWideLayoutBreakpoint
            val mobileDetail = items.firstOrNull { it.topic.id == selectedTopicId }
            BackHandler(enabled = true) {
                if (!wide && mobileDetail != null) {
                    selectedTopicId = null
                } else {
                    onBack()
                }
            }
            if (wide) {
                Row(modifier = Modifier.fillMaxSize()) {
                    GuideSidebar(
                        items = filtered,
                        selectedTopicId = selectedTopicId,
                        query = query,
                        onQueryChange = { query = it },
                        onSelectTopic = { selectedTopicId = it },
                        onBack = onBack,
                        modifier =
                            Modifier
                                .width(280.dp)
                                .fillMaxHeight()
                                .background(colors.surface),
                    )
                    val active =
                        filtered.firstOrNull { it.topic.id == selectedTopicId }
                            ?: filtered.firstOrNull()
                    if (active != null) {
                        LazyColumn(
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                            contentPadding = PaddingValues(horizontal = 24.dp, vertical = 18.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            item(key = active.topic.id) {
                                GuideTopicContent(
                                    item = active,
                                    query = trimmedQuery,
                                    modifier =
                                        Modifier
                                            .widthIn(max = GuideContentMaxWidth)
                                            .fillMaxWidth(),
                                )
                            }
                        }
                    } else {
                        GuideEmptySearch(
                            modifier = Modifier.weight(1f).fillMaxHeight().padding(24.dp),
                        )
                    }
                }
            } else if (mobileDetail != null) {
                Column(modifier = Modifier.fillMaxSize()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(end = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        DuduIconButton(
                            icon = DuduIcon.Back,
                            contentDescription = stringResource(R.string.guide_back_to_topics),
                            onClick = { selectedTopicId = null },
                        )
                        DuduText(
                            text = stringResource(R.string.guide_title),
                            style = typography.headline,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(start = 2.dp).weight(1f),
                        )
                    }
                    LazyColumn(
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        contentPadding =
                            PaddingValues(start = 14.dp, end = 14.dp, top = 2.dp, bottom = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        item(key = mobileDetail.topic.id) {
                            GuideTopicContent(
                                item = mobileDetail,
                                query = trimmedQuery,
                                modifier =
                                    Modifier
                                        .widthIn(max = GuideContentMaxWidth)
                                        .fillMaxWidth(),
                            )
                        }
                    }
                }
            } else {
                Column(modifier = Modifier.fillMaxSize()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(end = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        DuduIconButton(
                            icon = DuduIcon.Back,
                            contentDescription = stringResource(R.string.action_back),
                            onClick = onBack,
                        )
                        DuduText(
                            text = stringResource(R.string.guide_title),
                            style = typography.headline,
                            modifier = Modifier.padding(start = 2.dp).weight(1f),
                        )
                    }
                    GuideSearchBar(
                        query = query,
                        onQueryChange = { query = it },
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                    )
                    if (filtered.isEmpty()) {
                        GuideEmptySearch(modifier = Modifier.fillMaxSize().padding(24.dp))
                    } else {
                        GuideTopicList(
                            items = filtered,
                            query = trimmedQuery,
                            onSelectTopic = { selectedTopicId = it },
                            modifier = Modifier.weight(1f).fillMaxWidth(),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GuideSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = DuduColors.current
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .clip(DuduShapes.medium)
                .background(colors.surface)
                .padding(horizontal = 10.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        DuduIcon(
            icon = DuduIcon.Search,
            color = colors.textMuted,
            size = 18.dp,
        )
        DuduTextField(
            value = query,
            onValueChange = onQueryChange,
            label = "",
            placeholder = stringResource(R.string.guide_search_placeholder),
            singleLine = true,
            showLabel = false,
            autoFocus = false,
            modifier = Modifier.weight(1f),
        )
        if (query.isNotEmpty()) {
            DuduIconButton(
                icon = DuduIcon.Close,
                contentDescription = stringResource(R.string.action_cancel),
                onClick = { onQueryChange("") },
                buttonSize = 40.dp,
                iconSize = 18.dp,
            )
        }
    }
}

@Composable
private fun GuideSidebar(
    items: List<GuideTopicViewData>,
    selectedTopicId: String?,
    query: String,
    onQueryChange: (String) -> Unit,
    onSelectTopic: (String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = DuduColors.current
    val typography = DuduTypography.current
    val activeId =
        items.firstOrNull { it.topic.id == selectedTopicId }?.topic?.id
            ?: items.firstOrNull()?.topic?.id
    Column(modifier = modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            DuduIconButton(
                icon = DuduIcon.Back,
                contentDescription = stringResource(R.string.action_back),
                onClick = onBack,
                buttonSize = 40.dp,
                iconSize = 20.dp,
            )
            DuduText(
                text = stringResource(R.string.guide_title),
                style = typography.title.copy(fontSize = 19.sp),
                modifier = Modifier.padding(start = 2.dp),
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        GuideSearchBar(
            query = query,
            onQueryChange = onQueryChange,
            modifier = Modifier.padding(bottom = 6.dp),
        )
        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            GuideCategory.entries.forEach { category ->
                val group = items.filter { it.topic.category == category }
                if (group.isNotEmpty()) {
                    item(key = "side-cat-${category.name}") {
                        DuduText(
                            text = stringResource(category.labelRes),
                            style = typography.labelSmall,
                            color = colors.textMuted,
                            modifier = Modifier.padding(start = 10.dp, top = 8.dp, bottom = 3.dp),
                        )
                    }
                    items(group, key = { "side-${it.topic.id}" }) { item ->
                        Row(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 44.dp)
                                    .clip(DuduShapes.pill)
                                    .background(
                                        if (item.topic.id == activeId) {
                                            colors.accent.copy(alpha = 0.16f)
                                        } else {
                                            Color.Transparent
                                        },
                                    )
                                    .clickable { onSelectTopic(item.topic.id) }
                                    .padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Box(
                                modifier =
                                    Modifier
                                        .width(6.dp)
                                        .height(6.dp)
                                        .clip(CircleShape)
                                        .background(levelColor(item.topic.level)),
                            )
                            DuduText(
                                text = item.title,
                                style = typography.bodySmall,
                                color =
                                    if (item.topic.id == activeId) {
                                        colors.accent
                                    } else {
                                        colors.textPrimary
                                    },
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GuideTopicList(
    items: List<GuideTopicViewData>,
    query: String,
    onSelectTopic: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = DuduColors.current
    val typography = DuduTypography.current
    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 6.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (query.isEmpty()) {
            item(key = "intro") {
                DuduCard(
                    modifier = Modifier.widthIn(max = GuideContentMaxWidth).fillMaxWidth(),
                    background = colors.surfaceVariant,
                    border = colors.border.copy(alpha = 0.35f),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        DuduIcon(
                            icon = DuduIcon.Help,
                            color = colors.accent,
                            size = 22.dp,
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            DuduText(
                                text = stringResource(R.string.guide_title),
                                style = typography.title,
                                color = colors.textPrimary,
                            )
                            DuduText(
                                text = stringResource(R.string.guide_subtitle),
                                style = typography.bodySmall,
                                color = colors.textSecondary,
                            )
                        }
                    }
                }
            }
        }
        GuideCategory.entries.forEach { category ->
            val group = items.filter { it.topic.category == category }
            if (group.isNotEmpty()) {
                item(key = "cat-${category.name}") {
                    DuduText(
                        text = stringResource(category.labelRes),
                        style = typography.labelSmall.copy(fontSize = 13.sp),
                        color = colors.textSecondary,
                        modifier =
                            Modifier
                                .widthIn(max = GuideContentMaxWidth)
                                .fillMaxWidth()
                                .padding(start = 4.dp, top = 4.dp),
                    )
                }
                items(group, key = { it.topic.id }) { item ->
                    GuideTopicCard(
                        item = item,
                        snippet = if (query.isNotEmpty()) GuideSearch.snippet(item.body.orEmpty(), query) else null,
                        onClick = { onSelectTopic(item.topic.id) },
                        modifier = Modifier.widthIn(max = GuideContentMaxWidth).fillMaxWidth(),
                    )
                }
            }
        }
    }
}

@Composable
private fun GuideTopicCard(
    item: GuideTopicViewData,
    snippet: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = DuduColors.current
    val typography = DuduTypography.current
    DuduCard(
        modifier = modifier.clickable(onClick = onClick),
        background = colors.surface,
        border = colors.border.copy(alpha = 0.35f),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 11.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    GuideBadge(
                        text = item.levelLabel,
                        color = levelColor(item.topic.level),
                    )
                    DuduText(
                        text = item.categoryLabel,
                        style = typography.labelSmall,
                        color = colors.textMuted,
                    )
                }
                DuduText(
                    text = item.title,
                    style = typography.label,
                    color = colors.textPrimary,
                )
                DuduText(
                    text = item.summary,
                    style = typography.bodySmall,
                    color = colors.textSecondary,
                )
                if (!snippet.isNullOrBlank()) {
                    DuduText(
                        text = snippet,
                        style = typography.bodySmall,
                        color = colors.accent,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            DuduIcon(
                icon = DuduIcon.ChevronRight,
                color = colors.textMuted,
                size = 18.dp,
            )
        }
    }
}

@Composable
private fun GuideTopicContent(
    item: GuideTopicViewData,
    query: String,
    modifier: Modifier = Modifier,
) {
    val colors = DuduColors.current
    val typography = DuduTypography.current
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            GuideBadge(
                text = item.levelLabel,
                color = levelColor(item.topic.level),
            )
            GuideBadge(
                text = item.categoryLabel,
                color = colors.textSecondary,
            )
        }
        DuduText(
            text = item.title,
            style = typography.headline,
            color = colors.textPrimary,
        )
        DuduText(
            text = item.summary,
            style = typography.body,
            color = colors.textSecondary,
        )
        Box(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp)
                    .height(1.dp)
                    .background(colors.border.copy(alpha = 0.5f)),
        )
        val body = item.body
        if (body.isNullOrBlank()) {
            DuduText(
                text = stringResource(R.string.guide_content_missing),
                style = typography.body,
                color = colors.textMuted,
            )
        } else {
            GuideMarkdown(
                markdown = body,
                highlightToken = query.trim().split(Regex("\\s+")).firstOrNull(),
            )
        }
    }
}

@Composable
private fun GuideMarkdown(
    markdown: String,
    highlightToken: String?,
) {
    val blocks = remember(markdown) { MarkdownPreviewParser.parse(markdown) }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        blocks.forEach { block ->
            GuideMarkdownBlock(block = block)
        }
        if (!highlightToken.isNullOrBlank()) {
            val matchCount =
                Regex(Regex.escape(highlightToken), RegexOption.IGNORE_CASE).findAll(markdown).count()
            if (matchCount > 0) {
                DuduText(
                    text = stringResource(R.string.guide_search_matches, matchCount),
                    style = DuduTypography.current.bodySmall,
                    color = DuduColors.current.textMuted,
                )
            }
        }
    }
}

@Composable
private fun GuideMarkdownBlock(block: MarkdownBlock) {
    val colors = DuduColors.current
    val typography = DuduTypography.current
    when (block.type) {
        MarkdownBlockType.Heading -> {
            val style =
                when (block.level) {
                    1, 2 -> typography.title
                    else -> typography.label
                }
            DuduText(
                text = MarkdownPreviewParser.stripInlineMarkdown(block.text),
                style = style,
                color = if (block.level <= 2) colors.accent else colors.textPrimary,
                modifier = Modifier.padding(top = 6.dp),
            )
        }
        MarkdownBlockType.Paragraph ->
            DuduText(
                text = MarkdownPreviewParser.stripInlineMarkdown(block.text),
                style = typography.body,
                color = colors.textPrimary,
            )
        MarkdownBlockType.Bullet ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                DuduText(
                    text = "•",
                    style = typography.body,
                    color = colors.accent,
                )
                DuduText(
                    text = MarkdownPreviewParser.stripInlineMarkdown(block.text),
                    style = typography.body,
                    color = colors.textPrimary,
                    modifier = Modifier.weight(1f),
                )
            }
        MarkdownBlockType.Ordered ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                DuduText(
                    text = "${block.level}.",
                    style = typography.body,
                    color = colors.accent,
                )
                DuduText(
                    text = MarkdownPreviewParser.stripInlineMarkdown(block.text),
                    style = typography.body,
                    color = colors.textPrimary,
                    modifier = Modifier.weight(1f),
                )
            }
        MarkdownBlockType.Quote ->
            Row(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .clip(DuduShapes.small)
                        .background(colors.surfaceVariant)
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier =
                        Modifier
                            .width(3.dp)
                            .height(18.dp)
                            .background(colors.accent),
                )
                DuduText(
                    text = MarkdownPreviewParser.stripInlineMarkdown(block.text),
                    style = typography.bodySmall,
                    color = colors.textSecondary,
                    modifier = Modifier.weight(1f),
                )
            }
        MarkdownBlockType.Code ->
            Box(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .clip(DuduShapes.small)
                        .background(colors.surfaceVariant)
                        .border(1.dp, colors.border.copy(alpha = 0.6f), DuduShapes.small)
                        .horizontalScroll(rememberScrollState())
                        .padding(10.dp),
            ) {
                DuduText(
                    text = block.text,
                    style = typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                    color = colors.textPrimary,
                )
            }
        MarkdownBlockType.Divider ->
            Box(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(colors.border.copy(alpha = 0.5f)),
            )
    }
}

@Composable
private fun GuideBadge(
    text: String,
    color: Color,
) {
    val typography = DuduTypography.current
    DuduText(
        text = text,
        style = typography.labelSmall,
        color = color,
        modifier =
            Modifier
                .clip(DuduShapes.pill)
                .background(color.copy(alpha = 0.14f))
                .padding(horizontal = 8.dp, vertical = 3.dp),
    )
}

@Composable
private fun GuideEmptySearch(modifier: Modifier = Modifier) {
    val colors = DuduColors.current
    val typography = DuduTypography.current
    Box(
        modifier = modifier,
        contentAlignment = Alignment.TopStart,
    ) {
        DuduText(
            text = stringResource(R.string.guide_search_empty),
            style = typography.body,
            color = colors.textMuted,
            modifier = Modifier.padding(18.dp),
        )
    }
}

@Composable
private fun levelColor(level: GuideLevel): Color {
    val colors = DuduColors.current
    return when (level) {
        GuideLevel.Beginner -> colors.success
        GuideLevel.Intermediate -> colors.accent
        GuideLevel.Advanced -> colors.warning
    }
}
