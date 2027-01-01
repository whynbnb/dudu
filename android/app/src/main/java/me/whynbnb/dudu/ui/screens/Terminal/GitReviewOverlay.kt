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
internal fun GitReviewOverlay(
    state: GitReviewState,
    onRefresh: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = DuduColors.current
    val typography = DuduTypography.current
    val monoStyle = typography.labelSmall.copy(fontFamily = FontFamily.Monospace)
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
                    .widthIn(max = 620.dp)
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
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                DuduText(
                    text = stringResource(R.string.git_review_title),
                    style = typography.title,
                    modifier = Modifier.weight(1f),
                )
                DuduButton(
                    onClick = onRefresh,
                    enabled = !state.isLoading,
                    variant = DuduButtonVariant.Ghost,
                    bracketed = true,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 3.dp),
                ) {
                    DuduText(
                        stringResource(R.string.git_review_refresh),
                        style = typography.labelSmall,
                        color = if (state.isLoading) colors.textMuted else colors.accent,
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
            when {
                state.isLoading -> {
                    DuduText(
                        text = stringResource(R.string.git_review_loading),
                        style = typography.bodySmall,
                        color = colors.textMuted,
                    )
                }
                state.error != null -> {
                    DuduText(
                        text = state.error,
                        style = monoStyle,
                        color = colors.error,
                    )
                }
                else -> {
                    if (!state.branch.isNullOrBlank()) {
                        DuduText(
                            text = state.branch,
                            style = monoStyle,
                            color = colors.accent,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    if (state.changes.isEmpty()) {
                        DuduText(
                            text = stringResource(R.string.git_review_clean),
                            style = typography.bodySmall,
                            color = colors.success,
                        )
                    } else {
                        Column(
                            modifier =
                                Modifier.fillMaxWidth()
                                    .heightIn(max = 180.dp)
                                    .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            state.changes.forEach { change ->
                                Row(
                                    modifier =
                                        Modifier.fillMaxWidth()
                                            .clip(DuduShapes.small)
                                            .background(colors.surfaceVariant)
                                            .padding(horizontal = 8.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    DuduText(
                                        text = change.status,
                                        style = monoStyle,
                                        color =
                                            if (change.status.contains('D')) colors.error
                                            else if (change.status.contains('?')) colors.textMuted
                                            else colors.warning,
                                    )
                                    DuduText(
                                        text = change.path,
                                        style = monoStyle,
                                        color = colors.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                            }
                        }
                    }
                    if (state.diff.isNotBlank()) {
                        DuduText(
                            text = stringResource(R.string.git_review_diff_title),
                            style = typography.labelSmall,
                            color = colors.textMuted,
                        )
                        Column(
                            modifier =
                                Modifier.fillMaxWidth()
                                    .heightIn(max = 280.dp)
                                    .verticalScroll(rememberScrollState())
                                    .clip(DuduShapes.small)
                                    .background(colors.surfaceVariant)
                                    .border(1.dp, colors.border, DuduShapes.small)
                                    .padding(8.dp),
                        ) {
                            DuduText(
                                text = state.diff,
                                style = monoStyle,
                                color = colors.textPrimary,
                            )
                        }
                    } else if (state.changes.isNotEmpty()) {
                        DuduText(
                            text = stringResource(R.string.git_review_diff_empty),
                            style = typography.bodySmall,
                            color = colors.textMuted,
                        )
                    }
                }
            }
        }
    }
}
