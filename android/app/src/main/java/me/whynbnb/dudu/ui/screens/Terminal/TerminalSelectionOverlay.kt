package me.whynbnb.dudu.ui.screens.Terminal

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import me.whynbnb.dudu.R
import me.whynbnb.dudu.ui.components.DuduButton
import me.whynbnb.dudu.ui.components.DuduButtonVariant
import me.whynbnb.dudu.ui.components.DuduText
import me.whynbnb.dudu.ui.terminal.TerminalSelection
import me.whynbnb.dudu.ui.terminal.TerminalSelectionHandle
import me.whynbnb.dudu.ui.terminal.TerminalSelectionState
import me.whynbnb.dudu.ui.theme.DuduColors
import me.whynbnb.dudu.ui.theme.DuduShapes
import me.whynbnb.dudu.ui.theme.DuduTypography

@Composable
internal fun TerminalSelectionOverlay(
    selectionState: TerminalSelectionState,
    selection: () -> TerminalSelection?,
    onSelectionChange: (TerminalSelection?) -> Unit,
    menuSize: IntSize,
    onMenuSizeChange: (IntSize) -> Unit,
    hasClipboardText: Boolean,
    onCopy: () -> Unit,
    onPaste: () -> Unit,
    onOpenLink: (String) -> Unit = {},
) {
    val colors = DuduColors.current
    val typography = DuduTypography.current
    val density = LocalDensity.current
    val selState = selectionState
    val sel = selection()
    val isAnchorStart = sel != null && sel.anchorIndex <= sel.focusIndex
    TerminalSelectionHandle(
        tipX = selState.startOffset.x,
        tipY = selState.startOffset.y + selState.cellHeightPx / 2f,
        color = colors.accent,
        borderColor = colors.background,
        cellWidthPx = selState.cellWidthPx,
        cellHeightPx = selState.cellHeightPx,
        cols = selState.cols,
        startCellProvider = {
            val s = selection()
            if (s != null) minOf(s.anchorIndex, s.focusIndex) else 0
        },
        onDragToCell = { newCell ->
            onSelectionChange(selection()?.withStart(newCell, updateAnchor = isAnchorStart))
        },
    )
    TerminalSelectionHandle(
        tipX = selState.endOffset.x,
        tipY = selState.endOffset.y - selState.cellHeightPx / 2f,
        color = colors.accent,
        borderColor = colors.background,
        cellWidthPx = selState.cellWidthPx,
        cellHeightPx = selState.cellHeightPx,
        cols = selState.cols,
        startCellProvider = {
            val s = selection()
            if (s != null) maxOf(s.anchorIndex, s.focusIndex) else 0
        },
        onDragToCell = { newCell ->
            onSelectionChange(selection()?.withEnd(newCell, updateAnchor = !isAnchorStart))
        },
    )

    val menuGapPx = with(density) { 8.dp.toPx() }
    val selLeft = selState.boundsLeft
    val selRight = selState.boundsRight
    val selTop = selState.boundsTop
    val selBottom = selState.boundsBottom
    val centerX = (selLeft + selRight) / 2f
    val menuWidth = menuSize.width.coerceAtLeast(1)
    val menuHeight = menuSize.height.coerceAtLeast(1)
    val maxMenuX = (selState.canvasWidthPx - menuWidth).coerceAtLeast(0)
    val menuX = (centerX - menuWidth / 2f).toInt().coerceIn(0, maxMenuX)
    val aboveY = (selTop - menuHeight - menuGapPx).toInt()
    val belowY = (selBottom + menuGapPx).toInt()
    val maxMenuY = (selState.canvasHeightPx - menuHeight).coerceAtLeast(0)
    val menuY = if (aboveY >= 0) aboveY else belowY.coerceIn(0, maxMenuY)
    val selectedUrl = terminalUrlFromSelection(selState.text)
    Row(
        modifier =
            Modifier.offset { IntOffset(menuX, menuY) }
                .onGloballyPositioned { onMenuSizeChange(it.size) }
                .clip(DuduShapes.medium)
                .background(colors.background)
                .border(1.dp, colors.border, DuduShapes.medium)
                .padding(horizontal = 4.dp, vertical = 3.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (selectedUrl != null) {
            DuduButton(
                onClick = { onOpenLink(selectedUrl) },
                variant = DuduButtonVariant.Ghost,
                bracketed = true,
                borderColor = colors.textMuted,
                contentPadding =
                    PaddingValues(
                        horizontal = 12.dp,
                        vertical = 6.dp,
                    ),
            ) {
                DuduText(
                    stringResource(R.string.action_open_link),
                    style = typography.label,
                    color = colors.accent,
                )
            }
        }
        if (!selState.text.isNullOrEmpty()) {
            DuduButton(
                onClick = onCopy,
                variant = DuduButtonVariant.Ghost,
                bracketed = true,
                borderColor = colors.textMuted,
                contentPadding =
                    PaddingValues(
                        horizontal = 12.dp,
                        vertical = 6.dp,
                    ),
            ) {
                DuduText(
                    stringResource(R.string.action_copy),
                    style = typography.label,
                    color = colors.textMuted,
                )
            }
        }
        if (hasClipboardText) {
            DuduButton(
                onClick = onPaste,
                variant = DuduButtonVariant.Ghost,
                bracketed = true,
                borderColor = colors.textMuted,
                contentPadding =
                    PaddingValues(
                        horizontal = 12.dp,
                        vertical = 6.dp,
                    ),
            ) {
                DuduText(
                    stringResource(R.string.action_paste),
                    style = typography.label,
                    color = colors.textMuted,
                )
            }
        }
    }
}

internal fun terminalUrlFromSelection(text: String?): String? {
    if (text.isNullOrBlank()) return null
    val trimmed = text.trim()
    if (!trimmed.startsWith("http://", ignoreCase = true) &&
        !trimmed.startsWith("https://", ignoreCase = true)
    ) {
        return null
    }
    val candidate =
        if (trimmed.any { it.isWhitespace() }) {
            Regex("""https?://\S+""", RegexOption.IGNORE_CASE).find(trimmed)?.value
        } else {
            trimmed
        } ?: return null
    val cleaned = candidate.trimEnd('.', ',', ';', ':', '!', '?', ')', ']', '}', '"', '\'')
    if (cleaned.length <= "https://".length) return null
    return cleaned
}
