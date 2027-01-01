package me.whynbnb.dudu.ui.screens.Settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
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
import java.util.UUID
import me.whynbnb.dudu.R
import me.whynbnb.dudu.ui.components.DuduButton
import me.whynbnb.dudu.ui.components.DuduButtonVariant
import me.whynbnb.dudu.ui.components.DuduDialog
import me.whynbnb.dudu.ui.components.DuduText
import me.whynbnb.dudu.ui.components.DuduTextField
import me.whynbnb.dudu.ui.terminal.CommandSnippet
import me.whynbnb.dudu.ui.terminal.CommandSnippetStore
import me.whynbnb.dudu.ui.theme.DuduColors
import me.whynbnb.dudu.ui.theme.DuduShapes
import me.whynbnb.dudu.ui.theme.DuduTypography

@Composable
internal fun CommandSnippetsEditorDialog(
    initialSnippets: List<CommandSnippet>,
    onSave: (List<CommandSnippet>) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = DuduColors.current
    val typography = DuduTypography.current
    var snippets by remember { mutableStateOf(initialSnippets) }
    var editingId by remember { mutableStateOf<String?>(null) }
    var name by remember { mutableStateOf("") }
    var command by remember { mutableStateOf("") }
    val valid = command.isNotBlank()

    fun persist(updated: List<CommandSnippet>) {
        val normalized = CommandSnippetStore.normalize(updated)
        snippets = normalized
        onSave(normalized)
    }

    fun resetForm() {
        editingId = null
        name = ""
        command = ""
    }

    DuduDialog(
        title = stringResource(R.string.command_snippets_editor_title),
        confirmLabel = stringResource(R.string.action_close),
        onConfirm = onDismiss,
        onDismiss = onDismiss,
        showDismiss = false,
    ) {
        Column(
            modifier =
                Modifier.fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (snippets.isEmpty()) {
                DuduText(
                    text = stringResource(R.string.command_snippets_empty),
                    style = typography.bodySmall,
                    color = colors.textMuted,
                )
            } else {
                snippets.forEach { snippet ->
                    Column(
                        modifier =
                            Modifier.fillMaxWidth()
                                .clip(DuduShapes.medium)
                                .background(colors.surfaceVariant)
                                .border(1.dp, colors.border, DuduShapes.medium)
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            DuduText(
                                text = snippet.name,
                                style = typography.label,
                                color = colors.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            DuduButton(
                                onClick = {
                                    editingId = snippet.id
                                    name = snippet.name
                                    command = snippet.command
                                },
                                variant = DuduButtonVariant.Ghost,
                                bracketed = true,
                                contentPadding = PaddingValues(horizontal = 7.dp, vertical = 2.dp),
                            ) {
                                DuduText(
                                    stringResource(R.string.action_edit),
                                    style = typography.labelSmall,
                                    color = colors.accent,
                                )
                            }
                            DuduButton(
                                onClick = {
                                    persist(snippets.filterNot { it.id == snippet.id })
                                    if (editingId == snippet.id) resetForm()
                                },
                                variant = DuduButtonVariant.Ghost,
                                bracketed = true,
                                contentPadding = PaddingValues(horizontal = 7.dp, vertical = 2.dp),
                            ) {
                                DuduText(
                                    stringResource(R.string.action_delete),
                                    style = typography.labelSmall,
                                    color = colors.error,
                                )
                            }
                        }
                        DuduText(
                            text = snippet.command,
                            style = typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                            color = colors.textMuted,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            DuduTextField(
                value = name,
                onValueChange = { name = it },
                label = stringResource(R.string.command_snippet_name),
                singleLine = true,
                autoFocus = false,
            )
            DuduTextField(
                value = command,
                onValueChange = { command = it },
                label = stringResource(R.string.command_snippet_command),
                placeholder = "uname -a",
                singleLine = false,
                autoFocus = false,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (editingId != null) {
                    DuduButton(
                        onClick = { resetForm() },
                        variant = DuduButtonVariant.Ghost,
                        bracketed = true,
                        modifier = Modifier.weight(1f),
                    ) {
                        DuduText(
                            stringResource(R.string.action_cancel),
                            style = typography.label,
                            color = colors.textMuted,
                        )
                    }
                }
                DuduButton(
                    onClick = {
                        if (!valid) return@DuduButton
                        val snippet =
                            CommandSnippet(
                                id = editingId ?: UUID.randomUUID().toString(),
                                name = name,
                                command = command,
                            )
                        val updated =
                            if (editingId != null) {
                                snippets.map { if (it.id == editingId) snippet else it }
                            } else {
                                snippets + snippet
                            }
                        persist(updated)
                        resetForm()
                    },
                    enabled = valid,
                    variant = DuduButtonVariant.Outlined,
                    bracketed = true,
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                ) {
                    DuduText(
                        stringResource(
                            if (editingId != null) R.string.action_save
                            else R.string.command_snippet_add
                        ),
                        style = typography.label,
                        color = if (valid) colors.accent else colors.textMuted,
                    )
                }
            }
        }
    }
}
