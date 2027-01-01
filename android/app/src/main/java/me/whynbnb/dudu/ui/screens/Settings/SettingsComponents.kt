package me.whynbnb.dudu.ui.screens.Settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import me.whynbnb.dudu.ui.components.DuduButton
import me.whynbnb.dudu.ui.components.DuduButtonVariant
import me.whynbnb.dudu.ui.components.DuduCard
import me.whynbnb.dudu.ui.components.DuduSwitch
import me.whynbnb.dudu.ui.components.DuduText
import me.whynbnb.dudu.ui.theme.DuduColors
import me.whynbnb.dudu.ui.theme.DuduTypography

/**
 * A readable settings group: a clear group title above one soft card that
 * holds related rows. Rows are separated by spacing instead of heavy rules.
 */
@Composable
internal fun SettingsGroup(
    title: String,
    modifier: Modifier = Modifier,
    description: String? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = DuduColors.current
    val typography = DuduTypography.current

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
            DuduText(
                text = title,
                style = typography.labelSmall.copy(fontSize = 13.sp),
                color = colors.textSecondary,
            )
            if (description != null) {
                DuduText(
                    text = description,
                    style = typography.bodySmall,
                    color = colors.textMuted,
                )
            }
        }
        DuduCard(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                content = content,
            )
        }
    }
}

@Composable
internal fun SettingsSwitchRow(
    title: String,
    description: String? = null,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    enabled: Boolean = true,
) {
    val colors = DuduColors.current
    val typography = DuduTypography.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled) { onCheckedChange(!checked) }
            .padding(horizontal = 14.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(1.dp),
        ) {
            DuduText(
                text = title,
                style = typography.body,
                color = if (enabled) colors.textPrimary else colors.textMuted,
            )
            if (description != null) {
                DuduText(
                    text = description,
                    style = typography.bodySmall,
                    color = colors.textMuted,
                )
            }
        }
        DuduSwitch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            enabled = enabled,
        )
    }
}

@Composable
internal fun SettingsActionRow(
    title: String,
    description: String? = null,
    actionLabel: String,
    onAction: () -> Unit,
    actionColor: Color? = null,
) {
    val colors = DuduColors.current
    val typography = DuduTypography.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 9.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(1.dp),
        ) {
            DuduText(title, style = typography.body)
            if (description != null) {
                DuduText(
                    text = description,
                    style = typography.bodySmall,
                    color = colors.textMuted,
                )
            }
        }
        DuduButton(
            onClick = onAction,
            variant = DuduButtonVariant.Ghost,
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 5.dp),
        ) {
            DuduText(
                text = actionLabel,
                style = typography.label,
                color = actionColor ?: colors.accent,
            )
        }
    }
}

@Composable
internal fun SettingsCustomRow(
    title: String,
    description: String? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = DuduColors.current
    val typography = DuduTypography.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 9.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
            DuduText(title, style = typography.body)
            if (description != null) {
                DuduText(
                    text = description,
                    style = typography.bodySmall,
                    color = colors.textMuted,
                )
            }
        }
        content()
    }
}

@Composable
internal fun SettingsNote(
    text: String,
    modifier: Modifier = Modifier,
) {
    val colors = DuduColors.current
    val typography = DuduTypography.current
    DuduText(
        text = text,
        style = typography.bodySmall,
        color = colors.textMuted,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 8.dp),
    )
}

@Composable
internal fun SettingsPreviewContainer(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 8.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(0.dp),
        ) {
            content()
        }
    }
}
