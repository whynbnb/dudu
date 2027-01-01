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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import me.whynbnb.dudu.R
import me.whynbnb.dudu.ui.components.DuduButton
import me.whynbnb.dudu.ui.components.DuduButtonVariant
import me.whynbnb.dudu.ui.components.DuduDialog
import me.whynbnb.dudu.ui.components.DuduText
import me.whynbnb.dudu.ui.components.DuduTextField
import me.whynbnb.dudu.ui.terminal.CommandSnippet
import me.whynbnb.dudu.ui.theme.DuduColors
import me.whynbnb.dudu.ui.theme.DuduShapes
import me.whynbnb.dudu.ui.theme.DuduTypography

@Composable
internal fun TerminalSnippetsOverlay(
    snippets: List<CommandSnippet>,
    onRun: (CommandSnippet) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = DuduColors.current
    val typography = DuduTypography.current
    Box(
        modifier =
            Modifier.fillMaxSize()
                .background(colors.background.copy(alpha = 0.86f))
                .clickable(onClick = onDismiss),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier =
                Modifier.padding(horizontal = 16.dp)
                    .widthIn(max = 460.dp)
                    .fillMaxWidth()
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
                    text = stringResource(R.string.command_snippets_editor_title),
                    style = typography.title,
                    modifier = Modifier.weight(1f),
                )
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
            if (snippets.isEmpty()) {
                DuduText(
                    text = stringResource(R.string.terminal_snippets_empty),
                    style = typography.bodySmall,
                    color = colors.textMuted,
                )
            } else {
                Column(
                    modifier =
                        Modifier.fillMaxWidth()
                            .heightIn(max = 360.dp)
                            .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    snippets.forEach { snippet ->
                        Column(
                            modifier =
                                Modifier.fillMaxWidth()
                                    .clip(DuduShapes.medium)
                                    .background(colors.surfaceVariant)
                                    .border(1.dp, colors.border, DuduShapes.medium)
                                    .clickable { onRun(snippet) }
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            DuduText(
                                text = snippet.name,
                                style = typography.label,
                                color = colors.accent,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            DuduText(
                                text = snippet.command,
                                style =
                                    typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                                color = colors.textSecondary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun SnippetVariablesDialog(
    snippetName: String,
    variables: List<String>,
    onConfirm: (Map<String, String>) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = DuduColors.current
    val typography = DuduTypography.current
    var values by remember(variables) {
        mutableStateOf(variables.associateWith { "" })
    }
    DuduDialog(
        title = stringResource(R.string.snippet_variables_title, snippetName),
        confirmLabel = stringResource(R.string.server_list_run_command),
        onConfirm = { onConfirm(values) },
        onDismiss = onDismiss,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            DuduText(
                stringResource(R.string.snippet_variables_hint),
                style = typography.bodySmall,
                color = colors.textMuted,
            )
            variables.forEach { name ->
                DuduTextField(
                    value = values[name].orEmpty(),
                    onValueChange = { value -> values = values + (name to value) },
                    label = name,
                    singleLine = false,
                    autoFocus = name == variables.firstOrNull(),
                )
            }
        }
    }
}
