package me.whynbnb.dudu.ui.screens.Settings

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import me.whynbnb.dudu.R
import me.whynbnb.dudu.ui.components.DuduButton
import me.whynbnb.dudu.ui.components.DuduButtonVariant
import me.whynbnb.dudu.ui.components.DuduCard
import me.whynbnb.dudu.ui.components.DuduIcon
import me.whynbnb.dudu.ui.components.DuduIconButton
import me.whynbnb.dudu.ui.components.DuduSwitch
import me.whynbnb.dudu.ui.components.DuduText
import me.whynbnb.dudu.ui.theme.DuduColors
import me.whynbnb.dudu.ui.theme.DuduShapes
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
    badge: String? = null,
    onReset: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = DuduColors.current
    val typography = DuduTypography.current

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(1.dp),
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    DuduText(
                        text = title,
                        style = typography.labelSmall.copy(fontSize = 13.sp),
                        color = colors.textSecondary,
                    )
                    if (badge != null) {
                        SettingsBadge(badge)
                    }
                }
                if (description != null) {
                    DuduText(
                        text = description,
                        style = typography.bodySmall,
                        color = colors.textMuted,
                    )
                }
            }
            if (onReset != null) {
                SettingsResetButton(onClick = onReset)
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
internal fun SettingsBadge(text: String) {
    val colors = DuduColors.current
    val typography = DuduTypography.current
    Box(
        modifier =
            Modifier
                .clip(DuduShapes.pill)
                .background(colors.accent.copy(alpha = 0.14f))
                .padding(horizontal = 7.dp, vertical = 2.dp),
    ) {
        DuduText(
            text = text,
            style = typography.labelSmall.copy(fontSize = 10.sp),
            color = colors.accent,
        )
    }
}

@Composable
internal fun SettingsResetButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    DuduIconButton(
        icon = DuduIcon.Refresh,
        contentDescription = stringResource(R.string.settings_reset_default),
        onClick = onClick,
        modifier = modifier,
        tint = DuduColors.current.textMuted,
        buttonSize = 40.dp,
        iconSize = 16.dp,
    )
}

@Composable
internal fun SettingsAdvancedArea(
    showAdvanced: Boolean,
    onShowAdvancedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    if (showAdvanced) {
        Column(
            modifier = modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            content = content,
        )
    } else {
        SettingsGroup(
            title = stringResource(R.string.settings_advanced_title),
            description = stringResource(R.string.settings_advanced_collapsed_hint),
            badge = stringResource(R.string.settings_advanced_off),
            modifier = modifier,
        ) {
            SettingsActionRow(
                title = stringResource(R.string.settings_advanced_hidden_title),
                description = stringResource(R.string.settings_advanced_hidden_hint),
                actionLabel = stringResource(R.string.settings_advanced_show),
                onAction = { onShowAdvancedChange(true) },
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
    onReset: (() -> Unit)? = null,
) {
    val colors = DuduColors.current
    val typography = DuduTypography.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled) { onCheckedChange(!checked) }
            .padding(horizontal = 14.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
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
        if (onReset != null) {
            SettingsResetButton(onClick = onReset)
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
    onReset: (() -> Unit)? = null,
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
        if (onReset != null) {
            SettingsResetButton(onClick = onReset)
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
    onReset: (() -> Unit)? = null,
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
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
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
            if (onReset != null) {
                SettingsResetButton(onClick = onReset)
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
