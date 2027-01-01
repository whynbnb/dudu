package me.whynbnb.dudu.ui.screens.Terminal

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import me.whynbnb.dudu.R
import me.whynbnb.dudu.ui.components.DuduButton
import me.whynbnb.dudu.ui.components.DuduButtonVariant
import me.whynbnb.dudu.ui.components.DuduDialog
import me.whynbnb.dudu.ui.components.DuduText
import me.whynbnb.dudu.ui.screens.Files.FileBrowserEntry
import me.whynbnb.dudu.ui.screens.Files.FilePreviewKind
import me.whynbnb.dudu.ui.screens.Files.MarkdownBlock
import me.whynbnb.dudu.ui.screens.Files.MarkdownBlockType
import me.whynbnb.dudu.ui.screens.Files.MarkdownPreviewParser
import me.whynbnb.dudu.ui.theme.DuduColors
import me.whynbnb.dudu.ui.theme.DuduShapes
import me.whynbnb.dudu.ui.theme.DuduTypography

data class PendingFilePreview(
    val entry: FileBrowserEntry,
    val kind: FilePreviewKind,
    val bytes: ByteArray,
    val bitmap: Bitmap? = null,
) {
    val text: String
        get() = String(bytes, Charsets.UTF_8)
}

@Composable
internal fun FilePreviewDialog(
    preview: PendingFilePreview,
    onOpenExternal: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = DuduColors.current
    val typography = DuduTypography.current
    val monoStyle = typography.bodySmall.copy(fontFamily = FontFamily.Monospace)
    var markdownRendered by remember(preview.entry.path) { mutableStateOf(true) }

    DuduDialog(
        title = stringResource(R.string.files_preview_title, preview.entry.name),
        confirmLabel = stringResource(R.string.terminal_open_with),
        onConfirm = onOpenExternal,
        onDismiss = onDismiss,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            when (preview.kind) {
                FilePreviewKind.Image -> {
                    val bitmap = preview.bitmap
                    if (bitmap != null) {
                        Image(
                            bitmap = bitmap.asImageBitmap(),
                            contentDescription = preview.entry.name,
                            contentScale = ContentScale.Fit,
                            modifier =
                                Modifier.fillMaxWidth()
                                    .heightIn(max = 420.dp)
                                    .clip(DuduShapes.small)
                                    .background(colors.surfaceVariant)
                                    .border(1.dp, colors.border, DuduShapes.small),
                        )
                    } else {
                        DuduText(
                            stringResource(R.string.files_preview_image_failed),
                            style = typography.bodySmall,
                            color = colors.error,
                        )
                    }
                }
                FilePreviewKind.Markdown -> {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        previewModeButton(
                            label = stringResource(R.string.files_preview_rendered),
                            selected = markdownRendered,
                            onClick = { markdownRendered = true },
                        )
                        previewModeButton(
                            label = stringResource(R.string.files_preview_source),
                            selected = !markdownRendered,
                            onClick = { markdownRendered = false },
                        )
                    }
                    if (markdownRendered) {
                        val blocks =
                            remember(preview.entry.path, preview.bytes) {
                                MarkdownPreviewParser.parse(preview.text)
                            }
                        if (blocks.isEmpty()) {
                            DuduText(
                                stringResource(R.string.files_preview_empty),
                                style = typography.bodySmall,
                                color = colors.textMuted,
                            )
                        } else {
                            Column(
                                modifier =
                                    Modifier.fillMaxWidth()
                                        .heightIn(max = 360.dp)
                                        .verticalScroll(rememberScrollState()),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                blocks.forEach { block ->
                                    MarkdownBlockView(block, monoStyle)
                                }
                            }
                        }
                    } else {
                        PreviewText(preview.text, monoStyle)
                    }
                }
                FilePreviewKind.Text -> PreviewText(preview.text, monoStyle)
                FilePreviewKind.Unsupported -> Unit
            }
        }
    }
}

@Composable
private fun previewModeButton(label: String, selected: Boolean, onClick: () -> Unit) {
    val colors = DuduColors.current
    val typography = DuduTypography.current
    DuduButton(
        onClick = onClick,
        variant = if (selected) DuduButtonVariant.Filled else DuduButtonVariant.Outlined,
        bracketed = true,
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
    ) {
        DuduText(
            label,
            style = typography.labelSmall,
            color = if (selected) colors.onAccent else colors.textSecondary,
        )
    }
}

@Composable
private fun PreviewText(text: String, style: androidx.compose.ui.text.TextStyle) {
    val colors = DuduColors.current
    val typography = DuduTypography.current
    if (text.isEmpty()) {
        DuduText(
            stringResource(R.string.files_preview_empty),
            style = typography.bodySmall,
            color = colors.textMuted,
        )
        return
    }
    Column(
        modifier =
            Modifier.fillMaxWidth()
                .heightIn(max = 360.dp)
                .verticalScroll(rememberScrollState()),
    ) {
        DuduText(text, style = style, color = colors.textPrimary)
    }
}

@Composable
private fun MarkdownBlockView(
    block: MarkdownBlock,
    monoStyle: androidx.compose.ui.text.TextStyle,
) {
    val colors = DuduColors.current
    val typography = DuduTypography.current
    when (block.type) {
        MarkdownBlockType.Heading -> {
            val style =
                when (block.level) {
                    1 -> typography.headline
                    2 -> typography.title
                    else -> typography.label
                }
            DuduText(
                MarkdownPreviewParser.stripInlineMarkdown(block.text),
                style = style,
                color = colors.textPrimary,
            )
        }
        MarkdownBlockType.Paragraph ->
            DuduText(
                MarkdownPreviewParser.stripInlineMarkdown(block.text),
                style = typography.body,
                color = colors.textPrimary,
            )
        MarkdownBlockType.Bullet ->
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                DuduText("•", style = typography.body, color = colors.accent)
                DuduText(
                    MarkdownPreviewParser.stripInlineMarkdown(block.text),
                    style = typography.body,
                    color = colors.textPrimary,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        MarkdownBlockType.Ordered ->
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                DuduText(
                    "${block.level}.",
                    style = typography.body,
                    color = colors.accent,
                )
                DuduText(
                    MarkdownPreviewParser.stripInlineMarkdown(block.text),
                    style = typography.body,
                    color = colors.textPrimary,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        MarkdownBlockType.Quote -> {
            Row(
                modifier =
                    Modifier.fillMaxWidth()
                        .clip(DuduShapes.small)
                        .background(colors.surfaceVariant)
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Box(
                    modifier =
                        Modifier.width(3.dp)
                            .height(16.dp)
                            .background(colors.accent)
                )
                DuduText(
                    MarkdownPreviewParser.stripInlineMarkdown(block.text),
                    style = typography.bodySmall,
                    color = colors.textSecondary,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        MarkdownBlockType.Code -> {
            Box(
                modifier =
                    Modifier.fillMaxWidth()
                        .clip(DuduShapes.small)
                        .background(colors.surfaceVariant)
                        .border(1.dp, colors.border, DuduShapes.small)
                        .padding(8.dp),
            ) {
                DuduText(
                    block.text,
                    style = monoStyle,
                    color = colors.textPrimary,
                )
            }
        }
        MarkdownBlockType.Divider ->
            Box(
                modifier =
                    Modifier.fillMaxWidth()
                        .height(1.dp)
                        .background(colors.border)
            )
    }
}
