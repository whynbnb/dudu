package me.whynbnb.dudu.ui.screens.Terminal

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import me.whynbnb.dudu.R
import me.whynbnb.dudu.ui.components.DuduButton
import me.whynbnb.dudu.ui.components.DuduButtonVariant
import me.whynbnb.dudu.ui.components.DuduDialog
import me.whynbnb.dudu.ui.components.DuduText
import me.whynbnb.dudu.ui.components.DuduTextField
import me.whynbnb.dudu.ui.screens.Files.SyntaxHighlighter
import me.whynbnb.dudu.ui.screens.Files.SyntaxToken
import me.whynbnb.dudu.ui.screens.Files.SyntaxTokenKind
import me.whynbnb.dudu.ui.screens.Files.TextSearch
import me.whynbnb.dudu.ui.screens.Files.formatFileSize
import me.whynbnb.dudu.ui.theme.DuduColors
import me.whynbnb.dudu.ui.theme.DuduColorPalette
import me.whynbnb.dudu.ui.theme.DuduShapes
import me.whynbnb.dudu.ui.theme.DuduTypography

@Composable
internal fun RemoteFileEditDialog(
    edit: PendingFileEdit,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = DuduColors.current
    val typography = DuduTypography.current
    val context = LocalContext.current
    var value by remember(edit.entry.path) { mutableStateOf(TextFieldValue(edit.content)) }
    var showTools by remember { mutableStateOf(false) }
    var findQuery by remember { mutableStateOf("") }
    var replaceText by remember { mutableStateOf("") }
    var lineInput by remember { mutableStateOf("") }
    var toolMessage by remember { mutableStateOf<String?>(null) }
    var toolError by remember { mutableStateOf(false) }
    val tokens = remember(value.text, edit.entry.name) {
        SyntaxHighlighter.tokens(value.text, edit.entry.name)
    }
    val transformation = remember(tokens, colors) {
        SyntaxHighlightTransformation(tokens, colors)
    }
    val matchCount = remember(value.text, findQuery) {
        TextSearch.countMatches(value.text, findQuery)
    }
    val monoStyle =
        typography.bodySmall.copy(fontFamily = FontFamily.Monospace, color = colors.textPrimary)

    DuduDialog(
        title = stringResource(R.string.files_edit_title, edit.entry.name),
        confirmLabel = stringResource(R.string.action_save),
        onConfirm = { onConfirm(value.text) },
        onDismiss = onDismiss,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            BasicTextField(
                value = value,
                onValueChange = { value = it },
                modifier =
                    Modifier.fillMaxWidth()
                        .heightIn(min = 180.dp, max = 340.dp)
                        .clip(DuduShapes.field)
                        .background(colors.surfaceVariant)
                        .border(1.dp, colors.border.copy(alpha = 0.55f), DuduShapes.field)
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                textStyle = monoStyle,
                visualTransformation = transformation,
                singleLine = false,
                cursorBrush = SolidColor(colors.accent),
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                DuduButton(
                    onClick = {
                        showTools = !showTools
                        toolMessage = null
                        toolError = false
                    },
                    variant = DuduButtonVariant.Ghost,
                    bracketed = true,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                ) {
                    DuduText(
                        stringResource(
                            if (showTools) R.string.files_editor_hide_tools
                            else R.string.files_editor_tools
                        ),
                        style = typography.labelSmall,
                        color = colors.accent,
                    )
                }
                DuduText(
                    stringResource(
                        R.string.files_edit_hint,
                        formatFileSize(value.text.toByteArray(Charsets.UTF_8).size.toLong()),
                    ),
                    style = typography.bodySmall,
                    color = colors.textMuted,
                )
            }
            if (showTools) {
                DuduTextField(
                    value = findQuery,
                    onValueChange = {
                        findQuery = it
                        toolMessage = null
                        toolError = false
                    },
                    label = "",
                    placeholder = stringResource(R.string.files_editor_find_placeholder),
                    showLabel = false,
                    singleLine = true,
                    autoFocus = false,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    DuduTextField(
                        value = replaceText,
                        onValueChange = { replaceText = it },
                        label = "",
                        placeholder = stringResource(R.string.files_editor_replace_placeholder),
                        showLabel = false,
                        singleLine = true,
                        autoFocus = false,
                        modifier = Modifier.weight(1f),
                    )
                    DuduButton(
                        onClick = {
                            if (findQuery.isNotEmpty()) {
                                val matches = TextSearch.countMatches(value.text, findQuery)
                                value = TextFieldValue(TextSearch.replaceAll(value.text, findQuery, replaceText))
                                toolMessage =
                                    context.getString(R.string.files_editor_replaced, matches)
                                toolError = false
                            }
                        },
                        enabled = findQuery.isNotEmpty(),
                        variant = DuduButtonVariant.Outlined,
                        bracketed = true,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 5.dp),
                    ) {
                        DuduText(
                            stringResource(R.string.files_editor_replace_all),
                            style = typography.labelSmall,
                            color = if (findQuery.isNotEmpty()) colors.accent else colors.textMuted,
                        )
                    }
                }
                if (findQuery.isNotEmpty()) {
                    DuduText(
                        stringResource(R.string.files_editor_match_count, matchCount),
                        style = typography.labelSmall,
                        color = colors.textMuted,
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    DuduTextField(
                        value = lineInput,
                        onValueChange = { lineInput = it.filter(Char::isDigit) },
                        label = "",
                        placeholder = stringResource(R.string.files_editor_line_placeholder),
                        showLabel = false,
                        singleLine = true,
                        autoFocus = false,
                        modifier = Modifier.weight(1f),
                    )
                    DuduButton(
                        onClick = {
                            val offset =
                                TextSearch.lineStartOffset(
                                    value.text,
                                    lineInput.toIntOrNull() ?: 0,
                                )
                            if (offset != null) {
                                value = value.copy(selection = TextRange(offset))
                                toolMessage = null
                                toolError = false
                            } else {
                                toolMessage =
                                    context.getString(R.string.files_editor_invalid_line)
                                toolError = true
                            }
                        },
                        variant = DuduButtonVariant.Outlined,
                        bracketed = true,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 5.dp),
                    ) {
                        DuduText(
                            stringResource(R.string.files_editor_go_line),
                            style = typography.labelSmall,
                            color = colors.accent,
                        )
                    }
                }
                toolMessage?.let { message ->
                    DuduText(
                        message,
                        style = typography.bodySmall,
                        color = if (toolError) colors.error else colors.success,
                    )
                }
            }
        }
    }
}

private class SyntaxHighlightTransformation(
    private val tokens: List<SyntaxToken>,
    private val colors: DuduColorPalette,
) : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        if (tokens.isEmpty()) return TransformedText(text, OffsetMapping.Identity)
        val builder = AnnotatedString.Builder(text)
        tokens.forEach { token ->
            if (token.start >= 0 && token.end <= text.length && token.start < token.end) {
                val color =
                    when (token.kind) {
                        SyntaxTokenKind.Comment -> colors.textMuted
                        SyntaxTokenKind.String -> colors.success
                        SyntaxTokenKind.Number -> colors.warning
                        SyntaxTokenKind.Keyword -> colors.accent
                    }
                builder.addStyle(SpanStyle(color = color), token.start, token.end)
            }
        }
        return TransformedText(builder.toAnnotatedString(), OffsetMapping.Identity)
    }
}
