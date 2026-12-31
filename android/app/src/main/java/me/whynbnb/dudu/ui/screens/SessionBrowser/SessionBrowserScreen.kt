package me.whynbnb.dudu.ui.screens.SessionBrowser

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import me.whynbnb.dudu.R
import me.whynbnb.dudu.plugin.api.BrowserGroup
import me.whynbnb.dudu.plugin.api.BrowserItem
import me.whynbnb.dudu.ui.components.DuduButton
import me.whynbnb.dudu.ui.components.DuduButtonVariant
import me.whynbnb.dudu.ui.components.DuduCard
import me.whynbnb.dudu.ui.components.DuduText
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.res.painterResource
import me.whynbnb.dudu.service.terminal.ProgramIcons
import me.whynbnb.dudu.ui.components.ProgramStatusMarker
import me.whynbnb.dudu.ui.components.HostKeyPromptDialog
import me.whynbnb.dudu.ui.theme.DuduColors
import me.whynbnb.dudu.ui.theme.DuduShapes
import me.whynbnb.dudu.ui.theme.DuduTypography

private val HEADER_ACTION_SIZE = 28.dp

// Where a row separator starts: the row's padding plus the ">_" glyph and its gap.
private val ROW_SEPARATOR_INSET = 44.dp
private val ROW_GLYPH_WIDTH = 22.dp

@Composable
fun SessionBrowserScreen(
    vm: SessionBrowserViewModel,
    onOpen: (target: String, create: Boolean) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by vm.state.collectAsStateWithLifecycle()
    val openTargets by vm.openTargets.collectAsStateWithLifecycle()
    var collapsedGroups by rememberSaveable { mutableStateOf(emptySet<String>()) }
    val hostKeyPrompt by vm.hostKeyPrompt.collectAsStateWithLifecycle()
    val colors = DuduColors.current
    val typography = DuduTypography.current
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> vm.start()
                Lifecycle.Event.ON_STOP -> vm.stop()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            vm.stop()
        }
    }
    BackHandler(onBack = onBack)
    hostKeyPrompt?.let { prompt -> HostKeyPromptDialog(prompt, vm::onHostKeyDecision) }

    Column(
        modifier =
            modifier
                .fillMaxSize()
                .background(colors.background)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            DuduText(
                state.hostName,
                style = typography.headline,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            // A live list (Rex) changes as the host does; failures keep the error card's retry.
            if (!state.updatesLive) {
                DuduButton(
                    onClick = vm::refresh,
                    enabled = !state.loading,
                    variant = DuduButtonVariant.Ghost,
                    bracketed = true,
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                ) {
                    DuduText(stringResource(R.string.session_browser_refresh), style = typography.labelSmall, color = colors.textMuted)
                }
            }
        }

        val error = state.error
        when {
            error != null -> ErrorCard(error, onRetry = vm::refresh)
            state.loading && !state.loaded ->
                DuduText(
                    "# " + stringResource(R.string.session_browser_connecting, state.sourceLabel),
                    style = typography.body,
                    color = colors.textMuted,
                )
        }

        if (state.loaded) {
            LazyColumn {
                if (state.groups.all { it.items.isEmpty() }) {
                    item(key = "empty") {
                        DuduText(
                            "# " + stringResource(R.string.session_browser_empty),
                            style = typography.body,
                            color = colors.textMuted,
                        )
                    }
                }
                state.groups.forEachIndexed { index, group ->
                    val collapsed = group.id in collapsedGroups
                    if (group.label.isNotBlank()) {
                        item(key = "group:${group.id}") {
                            GroupHeader(
                                group = group,
                                enabled = state.error == null,
                                collapsed = collapsed,
                                onNewItem = group.newItemTarget?.let { target -> { onOpen(target, true) } },
                                onToggleCollapsed = {
                                    collapsedGroups =
                                        if (collapsed) collapsedGroups - group.id else collapsedGroups + group.id
                                },
                            )
                        }
                    }
                    if (!collapsed) {
                        itemsIndexed(group.items, key = { _, it -> "item:${group.id}:${it.target}" }) { i, item ->
                            ItemRow(
                                item = item,
                                isOpen = item.target in openTargets,
                                isFirst = i == 0,
                                isLast = i == group.items.lastIndex,
                                onClick = { onOpen(item.target, false) },
                            )
                        }
                    }
                    if (index < state.groups.lastIndex) item(key = "gap:${group.id}") { Spacer(Modifier.height(8.dp)) }
                }
                val newGroupTarget = state.newGroupTarget
                if (newGroupTarget != null) {
                    item(key = "new-session") {
                        NewSessionRow(
                            enabled = !state.loading && state.error == null,
                            onClick = { onOpen(newGroupTarget, true) },
                            modifier = Modifier.padding(top = 8.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GroupHeader(
    group: BrowserGroup,
    enabled: Boolean,
    collapsed: Boolean,
    onNewItem: (() -> Unit)?,
    onToggleCollapsed: () -> Unit,
) {
    val colors = DuduColors.current
    val typography = DuduTypography.current
    Row(
        modifier = Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
            Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(colors.border))
            DuduText(
                group.label,
                style = typography.labelSmall,
                color = colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .clip(DuduShapes.small)
                    .background(colors.background)
                    .padding(horizontal = 6.dp, vertical = 2.dp),
            )
        }
        if (onNewItem != null) {
            DuduButton(
                onClick = onNewItem,
                enabled = enabled,
                modifier = Modifier.height(HEADER_ACTION_SIZE),
                variant = DuduButtonVariant.Ghost,
                bracketed = true,
                contentDescription = stringResource(R.string.session_browser_new_item, group.label),
                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp),
            ) {
                DuduText("+", style = typography.label, color = colors.accent)
            }
        }
        DuduButton(
            onClick = onToggleCollapsed,
            modifier = Modifier.size(HEADER_ACTION_SIZE),
            variant = DuduButtonVariant.Ghost,
            contentDescription =
                stringResource(
                    if (collapsed) R.string.session_browser_expand else R.string.session_browser_collapse,
                    group.label,
                ),
            contentPadding = PaddingValues(0.dp),
        ) {
            DuduText(if (collapsed) "▸" else "▾", style = typography.label, color = colors.textSecondary)
        }
    }
}

/**
 * One row of a group's card. Rows are drawn as segments of a single bordered card
 * (outer edges on the first and last row, inset separators between) rather than a
 * card per row, so a session with many windows reads as one unit and stays lazy.
 */
@Composable
private fun ItemRow(item: BrowserItem, isOpen: Boolean, isFirst: Boolean, isLast: Boolean, onClick: () -> Unit) {
    val colors = DuduColors.current
    val typography = DuduTypography.current
    val border = colors.border
    Row(
        modifier =
            Modifier.fillMaxWidth()
                .background(colors.surfaceVariant)
                .drawBehind {
                    val stroke = 1.dp.toPx()
                    val half = stroke / 2
                    drawLine(border, Offset(half, 0f), Offset(half, size.height), stroke)
                    drawLine(border, Offset(size.width - half, 0f), Offset(size.width - half, size.height), stroke)
                    if (isFirst) drawLine(border, Offset(0f, half), Offset(size.width, half), stroke)
                    if (isLast) {
                        drawLine(border, Offset(0f, size.height - half), Offset(size.width, size.height - half), stroke)
                    }
                    if (!isFirst) {
                        // Inset past the prompt glyph, like a grouped list's separator.
                        drawLine(border, Offset(ROW_SEPARATOR_INSET.toPx(), 0f), Offset(size.width, 0f), stroke)
                    }
                }
                .clickable(onClick = onClick)
                .padding(horizontal = 12.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val glyphColor = if (isOpen) colors.success else colors.textMuted
        Box(Modifier.width(ROW_GLYPH_WIDTH), contentAlignment = Alignment.CenterStart) {
            val icon = ProgramIcons.forName(item.program ?: item.status?.app)
            if (icon != null) {
                Image(
                    painter = painterResource(icon.drawable),
                    contentDescription = null,
                    colorFilter = ColorFilter.tint(glyphColor),
                    modifier = Modifier.size(16.dp),
                )
            } else {
                DuduText(">_", style = typography.label, color = glyphColor)
            }
        }
        DuduText(
            item.title,
            style = typography.body,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        item.detail?.let { detail ->
            DuduText(
                detail,
                style = typography.bodySmall,
                color = colors.textMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false),
            )
        }
        ProgramStatusMarker(item.status, showIcon = false)
        DuduText("›", style = typography.label, color = colors.textMuted)
    }
}

@Composable
private fun NewSessionRow(enabled: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = DuduColors.current
    val typography = DuduTypography.current
    val borderColor = colors.border
    val label = stringResource(R.string.session_browser_new)
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .clip(DuduShapes.medium)
                .drawBehind {
                    val stroke = 1.dp.toPx()
                    drawRoundRect(
                        color = borderColor,
                        topLeft = Offset(stroke / 2, stroke / 2),
                        size = Size(size.width - stroke, size.height - stroke),
                        cornerRadius = CornerRadius(12.dp.toPx()),
                        style = Stroke(width = stroke, pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 3.dp.toPx()))),
                    )
                }
                .clickable(enabled = enabled, onClick = onClick)
                .semantics { contentDescription = label }
                .padding(horizontal = 12.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        DuduText("+", style = typography.label, color = if (enabled) colors.accent else colors.disabledText)
        DuduText(label, style = typography.body, color = if (enabled) colors.textSecondary else colors.disabledText)
    }
}

@Composable
private fun ErrorCard(message: String, onRetry: () -> Unit) {
    val colors = DuduColors.current
    val typography = DuduTypography.current
    DuduCard(background = colors.surfaceVariant, border = colors.error) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            DuduText(message, style = typography.bodySmall, color = colors.error)
            DuduButton(
                onClick = onRetry,
                variant = DuduButtonVariant.Outlined,
                bracketed = true,
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
            ) {
                DuduText(stringResource(R.string.session_browser_retry), style = typography.label, color = colors.textSecondary)
            }
        }
    }
}
