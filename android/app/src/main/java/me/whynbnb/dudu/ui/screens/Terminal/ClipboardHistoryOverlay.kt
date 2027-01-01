package me.whynbnb.dudu.ui.screens.Terminal

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import me.whynbnb.dudu.R
import me.whynbnb.dudu.ui.components.DuduButton
import me.whynbnb.dudu.ui.components.DuduButtonVariant
import me.whynbnb.dudu.ui.components.DuduText
import me.whynbnb.dudu.ui.theme.DuduColors
import me.whynbnb.dudu.ui.theme.DuduShapes
import me.whynbnb.dudu.ui.theme.DuduTypography

/**
 * Floating clipboard history sheet. Tapping an entry sets it as the current
 * clipboard and pastes it into the terminal.
 */
@Composable
internal fun ClipboardHistoryOverlay(
    history: List<String>,
    currentClipboard: String?,
    historyEnabled: Boolean,
    onPaste: (String) -> Unit,
    onEdit: (String) -> Unit,
    onClearHistory: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = DuduColors.current
    val typography = DuduTypography.current
    val current = currentClipboard?.takeIf { it.isNotBlank() }
    val entries =
        remember(history, current, historyEnabled) {
            if (!historyEnabled) {
                listOfNotNull(current)
            } else {
                buildList {
                    if (current != null) add(current)
                    history.forEach { item -> if (item != current) add(item) }
                }
            }
        }

    Box(modifier = Modifier.fillMaxSize()) {
        AnimatedVisibility(
            visible = true,
            enter = fadeIn(tween(150)),
            exit = fadeOut(tween(100)),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(colors.background.copy(alpha = 0.45f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onDismiss,
                    ),
            )
        }
        AnimatedVisibility(
            visible = true,
            enter = slideInVertically(tween(220)) { height -> height / 3 } + fadeIn(tween(180)),
            exit = slideOutVertically(tween(160)) { height -> height / 3 } + fadeOut(tween(120)),
            modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .imePadding()
                    .padding(horizontal = 12.dp, vertical = 10.dp)
                    .clip(DuduShapes.large)
                    .background(colors.surface)
                    .border(1.dp, colors.border.copy(alpha = 0.65f), DuduShapes.large)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {},
                    )
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    DuduText(
                        stringResource(R.string.clipboard_history_title),
                        style = typography.title,
                        color = colors.textPrimary,
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (historyEnabled && history.isNotEmpty()) {
                            DuduButton(
                                onClick = onClearHistory,
                                variant = DuduButtonVariant.Ghost,
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                            ) {
                                DuduText(
                                    stringResource(R.string.clipboard_history_clear),
                                    style = typography.labelSmall,
                                    color = colors.textMuted,
                                )
                            }
                        }
                        DuduButton(
                            onClick = onDismiss,
                            variant = DuduButtonVariant.Ghost,
                            contentPadding = PaddingValues(8.dp),
                        ) {
                            DuduText(
                                "×",
                                style = typography.label,
                                color = colors.textMuted,
                            )
                        }
                    }
                }

                if (!historyEnabled) {
                    DuduText(
                        stringResource(R.string.clipboard_history_disabled),
                        style = typography.bodySmall,
                        color = colors.textMuted,
                    )
                }

                if (entries.isEmpty()) {
                    DuduText(
                        stringResource(R.string.clipboard_history_empty),
                        style = typography.bodySmall,
                        color = colors.textMuted,
                    )
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 360.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        entries.forEach { entry ->
                            ClipboardHistoryRow(
                                text = entry,
                                isCurrent = entry == current,
                                onClick = { onPaste(entry) },
                                onEdit = { onEdit(entry) },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ClipboardHistoryRow(
    text: String,
    isCurrent: Boolean,
    onClick: () -> Unit,
    onEdit: () -> Unit,
) {
    val colors = DuduColors.current
    val typography = DuduTypography.current
    val lines = PasteEditorPolicy.lineCount(text)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(DuduShapes.small)
            .background(
                if (isCurrent) colors.accent.copy(alpha = 0.12f) else colors.surfaceVariant,
            )
            .padding(horizontal = 10.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .clip(DuduShapes.small)
                .clickable(onClick = onClick)
                .semantics { role = Role.Button }
                .padding(horizontal = 2.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            if (isCurrent || lines > 1) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (isCurrent) {
                        DuduText(
                            stringResource(R.string.clipboard_history_current),
                            style = typography.labelSmall,
                            color = colors.accent,
                        )
                    }
                    if (lines > 1) {
                        DuduText(
                            stringResource(R.string.clipboard_history_lines, lines),
                            style = typography.labelSmall,
                            color = colors.textMuted,
                        )
                    }
                }
            }
            DuduText(
                text = text.replace('\r', ' ').replace('\n', ' '),
                style = typography.bodySmall,
                color = colors.textPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            DuduButton(
                onClick = onEdit,
                variant = DuduButtonVariant.Ghost,
                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
                contentDescription = stringResource(R.string.clipboard_history_edit),
            ) {
                DuduText(
                    stringResource(R.string.clipboard_history_edit),
                    style = typography.labelSmall,
                    color = colors.textSecondary,
                )
            }
            DuduButton(
                onClick = onClick,
                variant = DuduButtonVariant.Ghost,
                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
                contentDescription = stringResource(R.string.action_paste),
            ) {
                DuduText(
                    stringResource(R.string.action_paste),
                    style = typography.labelSmall,
                    color = colors.accent,
                )
            }
        }
    }
}
