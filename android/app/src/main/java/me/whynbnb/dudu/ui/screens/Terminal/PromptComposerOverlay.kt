package me.whynbnb.dudu.ui.screens.Terminal

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import me.whynbnb.dudu.R
import me.whynbnb.dudu.ui.components.DuduButton
import me.whynbnb.dudu.ui.components.DuduButtonVariant
import me.whynbnb.dudu.ui.components.DuduText
import me.whynbnb.dudu.ui.components.DuduTextField
import me.whynbnb.dudu.ui.theme.DuduColors
import me.whynbnb.dudu.ui.theme.DuduShapes
import me.whynbnb.dudu.ui.theme.DuduTypography

/** Shared multi-line editor used for composing prompts and editing pasted text. */
@Composable
internal fun MultilineComposerOverlay(
    title: String,
    label: String,
    placeholder: String,
    initialText: String = "",
    history: List<String> = emptyList(),
    onClearHistory: (() -> Unit)? = null,
    onInsert: (String, Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = DuduColors.current
    val typography = DuduTypography.current
    var text by remember(initialText) { mutableStateOf(initialText) }
    val lineCount = PasteEditorPolicy.lineCount(text)
    Box(
        modifier =
            Modifier.fillMaxSize()
                .background(colors.background.copy(alpha = 0.86f))
                .clickable(onClick = onDismiss)
                .imePadding(),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier =
                Modifier.padding(horizontal = 16.dp)
                    .fillMaxWidth()
                    .widthIn(max = 560.dp)
                    .clip(DuduShapes.dialog)
                    .background(colors.surface, DuduShapes.dialog)
                    .border(1.dp, colors.border, DuduShapes.dialog)
                    .clickable(enabled = false) {}
                    .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                DuduText(
                    text = title,
                    style = typography.title,
                    modifier = Modifier.weight(1f),
                )
                DuduButton(
                    onClick = { text = PromptTextFormatter.tidy(text) },
                    variant = DuduButtonVariant.Ghost,
                    bracketed = true,
                    enabled = text.isNotBlank(),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 3.dp),
                    contentDescription = stringResource(R.string.prompt_composer_tidy),
                ) {
                    DuduText(
                        stringResource(R.string.prompt_composer_tidy),
                        style = typography.labelSmall,
                        color = if (text.isNotBlank()) colors.accent else colors.textMuted,
                    )
                }
                DuduButton(
                    onClick = onDismiss,
                    variant = DuduButtonVariant.Ghost,
                    bracketed = true,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 3.dp),
                ) {
                    DuduText(
                        stringResource(R.string.action_close),
                        style = typography.labelSmall,
                        color = colors.textMuted,
                    )
                }
            }
            DuduTextField(
                value = text,
                onValueChange = { text = it },
                label = label,
                placeholder = placeholder,
                singleLine = false,
                autoFocus = true,
                modifier = Modifier.fillMaxWidth().heightIn(min = 120.dp, max = 240.dp),
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                DuduText(
                    stringResource(R.string.composer_stats, lineCount, text.length),
                    style = typography.labelSmall,
                    color = colors.textMuted,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DuduButton(
                        onClick = {
                            val value = text.trim()
                            if (value.isNotEmpty()) {
                                onInsert(value, false)
                            }
                        },
                        variant = DuduButtonVariant.Outlined,
                        bracketed = true,
                        enabled = text.isNotBlank(),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    ) {
                        DuduText(
                            stringResource(R.string.prompt_composer_insert),
                            style = typography.label,
                            color = colors.textPrimary,
                        )
                    }
                    DuduButton(
                        onClick = {
                            val value = text.trim()
                            if (value.isNotEmpty()) {
                                onInsert(value, true)
                            }
                        },
                        bracketed = true,
                        enabled = text.isNotBlank(),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    ) {
                        DuduText(
                            stringResource(R.string.prompt_composer_send),
                            style = typography.label,
                            color = colors.onAccent,
                        )
                    }
                }
            }
            if (history.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    DuduText(
                        stringResource(R.string.prompt_composer_history),
                        style = typography.labelSmall,
                        color = colors.textSecondary,
                    )
                    if (onClearHistory != null) {
                        DuduButton(
                            onClick = onClearHistory,
                            variant = DuduButtonVariant.Ghost,
                            bracketed = true,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 3.dp),
                        ) {
                            DuduText(
                                stringResource(R.string.prompt_composer_clear_history),
                                style = typography.labelSmall,
                                color = colors.textMuted,
                            )
                        }
                    }
                }
                Column(
                    modifier =
                        Modifier.fillMaxWidth()
                            .heightIn(max = 140.dp)
                            .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    history.take(10).forEach { item ->
                        DuduText(
                            text = item.replace('\n', ' '),
                            style = typography.bodySmall,
                            color = colors.textSecondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier =
                                Modifier.fillMaxWidth()
                                    .clip(DuduShapes.small)
                                    .background(colors.surfaceVariant)
                                    .clickable { text = item }
                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun PromptComposerOverlay(
    history: List<String>,
    onInsert: (String, Boolean) -> Unit,
    onClearHistory: () -> Unit,
    onDismiss: () -> Unit,
) {
    MultilineComposerOverlay(
        title = stringResource(R.string.prompt_composer_title),
        label = stringResource(R.string.prompt_composer_label),
        placeholder = stringResource(R.string.prompt_composer_placeholder),
        history = history,
        onClearHistory = onClearHistory,
        onInsert = onInsert,
        onDismiss = onDismiss,
    )
}

@Composable
internal fun PasteEditorOverlay(
    initialText: String,
    onInsert: (String, Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    MultilineComposerOverlay(
        title = stringResource(R.string.paste_editor_title),
        label = stringResource(R.string.paste_editor_label),
        placeholder = stringResource(R.string.paste_editor_placeholder),
        initialText = initialText,
        onInsert = onInsert,
        onDismiss = onDismiss,
    )
}
