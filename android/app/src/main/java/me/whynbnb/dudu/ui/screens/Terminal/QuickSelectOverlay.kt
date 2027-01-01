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
import me.whynbnb.dudu.ui.components.DuduText
import me.whynbnb.dudu.ui.theme.DuduColors
import me.whynbnb.dudu.ui.theme.DuduShapes
import me.whynbnb.dudu.ui.theme.DuduTypography

@Composable
internal fun QuickSelectOverlay(
    items: List<QuickSelectItem>,
    onOpen: (QuickSelectItem) -> Unit,
    onCopy: (QuickSelectItem) -> Unit,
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
                    .widthIn(max = 560.dp)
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
                    text = stringResource(R.string.quick_select_title),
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
            if (items.isEmpty()) {
                DuduText(
                    text = stringResource(R.string.quick_select_empty),
                    style = typography.bodySmall,
                    color = colors.textMuted,
                )
            } else {
                Column(
                    modifier =
                        Modifier.fillMaxWidth()
                            .heightIn(max = 420.dp)
                            .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    items.forEach { item ->
                        Row(
                            modifier =
                                Modifier.fillMaxWidth()
                                    .clip(DuduShapes.small)
                                    .background(colors.surfaceVariant)
                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            DuduText(
                                text = item.text,
                                style =
                                    typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                                color = colors.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            if (item.kind == QuickSelectKind.Url ||
                                item.kind == QuickSelectKind.Localhost ||
                                (item.kind == QuickSelectKind.Ip && item.text.contains(':'))
                            ) {
                                DuduButton(
                                    onClick = { onOpen(item) },
                                    variant = DuduButtonVariant.Ghost,
                                    bracketed = true,
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 3.dp),
                                ) {
                                    DuduText(
                                        stringResource(R.string.quick_select_open),
                                        style = typography.labelSmall,
                                        color = colors.accent,
                                    )
                                }
                            }
                            DuduButton(
                                onClick = { onCopy(item) },
                                variant = DuduButtonVariant.Ghost,
                                bracketed = true,
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 3.dp),
                            ) {
                                DuduText(
                                    stringResource(R.string.quick_select_copy),
                                    style = typography.labelSmall,
                                    color = colors.textSecondary,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
