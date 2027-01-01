package me.whynbnb.dudu.ui.screens.Terminal

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import me.whynbnb.dudu.R
import me.whynbnb.dudu.service.terminal.TabColorTag
import me.whynbnb.dudu.service.terminal.TabSession
import me.whynbnb.dudu.ui.components.DuduButton
import me.whynbnb.dudu.ui.components.DuduButtonVariant
import me.whynbnb.dudu.ui.components.DuduDialog
import me.whynbnb.dudu.ui.components.DuduText
import me.whynbnb.dudu.ui.components.DuduTextField
import me.whynbnb.dudu.ui.theme.DuduColorPalette
import me.whynbnb.dudu.ui.theme.DuduColors
import me.whynbnb.dudu.ui.theme.DuduTypography

internal fun tabColorTagColor(tag: TabColorTag, colors: DuduColorPalette): Color =
    when (tag) {
        TabColorTag.Accent -> colors.accent
        TabColorTag.Blue -> colors.accentSecondary
        TabColorTag.Green -> colors.success
        TabColorTag.Orange -> colors.warning
        TabColorTag.Red -> colors.error
    }

@Composable
internal fun TabOptionsDialog(
    tab: TabSession,
    onDismiss: () -> Unit,
    onApply: (title: String?, colorTag: TabColorTag?, pinned: Boolean) -> Unit,
) {
    val colors = DuduColors.current
    val typography = DuduTypography.current
    val customTitle by tab.customTitle.collectAsStateWithLifecycle()
    val colorTag by tab.colorTag.collectAsStateWithLifecycle()
    val pinned by tab.pinned.collectAsStateWithLifecycle()
    var title by remember(tab.id) { mutableStateOf(customTitle.orEmpty()) }
    var selectedColor by remember(tab.id) { mutableStateOf(colorTag) }
    var pinnedState by remember(tab.id) { mutableStateOf(pinned) }
    val autoLabel = terminalTabDisplayLabel(tab)
    DuduDialog(
        title = stringResource(R.string.tab_options_title),
        confirmLabel = stringResource(R.string.action_save),
        dismissLabel = stringResource(R.string.action_cancel),
        onConfirm = {
            onApply(title.trim().takeIf { it.isNotEmpty() }, selectedColor, pinnedState)
        },
        onDismiss = onDismiss,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            DuduTextField(
                value = title,
                onValueChange = { title = it },
                label = stringResource(R.string.tab_name_label),
                placeholder = autoLabel,
                singleLine = true,
                autoFocus = true,
            )
            DuduText(
                text = stringResource(R.string.tab_name_hint),
                style = typography.bodySmall,
                color = colors.textMuted,
            )
            DuduText(
                text = stringResource(R.string.tab_color_label),
                style = typography.labelSmall,
                color = colors.textSecondary,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ColorSwatch(
                    selected = selectedColor == null,
                    color = null,
                    description = stringResource(R.string.tab_color_default),
                    onClick = { selectedColor = null },
                )
                TabColorTag.entries.forEach { tag ->
                    ColorSwatch(
                        selected = selectedColor == tag,
                        color = tabColorTagColor(tag, colors),
                        description = stringResource(tabColorTagLabel(tag)),
                        onClick = { selectedColor = tag },
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                DuduText(
                    text = stringResource(R.string.tab_pin_label),
                    style = typography.label,
                    color = colors.textSecondary,
                )
                DuduButton(
                    onClick = { pinnedState = !pinnedState },
                    variant =
                        if (pinnedState) DuduButtonVariant.Filled
                        else DuduButtonVariant.Outlined,
                    bracketed = true,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 5.dp),
                ) {
                    DuduText(
                        text =
                            stringResource(
                                if (pinnedState) R.string.tab_pinned else R.string.tab_pin
                            ),
                        style = typography.labelSmall,
                        color = if (pinnedState) colors.onAccent else colors.accent,
                    )
                }
            }
        }
    }
}

@Composable
private fun ColorSwatch(
    selected: Boolean,
    color: Color?,
    description: String,
    onClick: () -> Unit,
) {
    val colors = DuduColors.current
    Box(
        modifier =
            Modifier.size(30.dp)
                .clip(CircleShape)
                .background(color ?: colors.surfaceVariant)
                .border(
                    if (selected) 2.dp else 1.dp,
                    if (selected) colors.accent else colors.border,
                    CircleShape,
                )
                .semantics { contentDescription = description }
                .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        if (color == null) {
            DuduText(
                text = "–",
                style = DuduTypography.current.labelSmall,
                color = colors.textMuted,
            )
        }
    }
}

private fun tabColorTagLabel(tag: TabColorTag): Int =
    when (tag) {
        TabColorTag.Accent -> R.string.tab_color_accent
        TabColorTag.Blue -> R.string.tab_color_blue
        TabColorTag.Green -> R.string.tab_color_green
        TabColorTag.Orange -> R.string.tab_color_orange
        TabColorTag.Red -> R.string.tab_color_red
    }
