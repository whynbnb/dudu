package me.whynbnb.dudu.ui.screens.Settings

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import me.whynbnb.dudu.R
import me.whynbnb.dudu.data.repository.SettingsRepository
import me.whynbnb.dudu.ui.components.DuduButton
import me.whynbnb.dudu.ui.components.DuduButtonVariant
import me.whynbnb.dudu.ui.components.DuduSectionHeader
import me.whynbnb.dudu.ui.components.DuduText
import me.whynbnb.dudu.ui.theme.DuduColors
import me.whynbnb.dudu.ui.theme.DuduFontOption
import me.whynbnb.dudu.ui.theme.DuduFontStorage
import me.whynbnb.dudu.ui.theme.DuduShapes
import me.whynbnb.dudu.ui.theme.DuduTypography

@Composable
internal fun FontSelectorSection(
    currentFont: String,
    onFontSelected: (String) -> Unit,
) {
    val colors = DuduColors.current
    val typography = DuduTypography.current
    val context = LocalContext.current
    val current = remember(currentFont) { DuduFontOption.fromId(currentFont) }
    var expanded by remember { mutableStateOf(false) }
    var customFontAvailable by remember { mutableStateOf(DuduFontStorage.hasCustomFont(context)) }
    val fontPicker =
        rememberLauncherForActivityResult(contract = ActivityResultContracts.OpenDocument()) { uri ->
            if (uri == null) return@rememberLauncherForActivityResult
            if (DuduFontStorage.install(context, uri)) {
                customFontAvailable = true
                onFontSelected(DuduFontOption.Custom.id)
                expanded = false
                Toast.makeText(
                    context,
                    context.getString(R.string.settings_font_imported),
                    Toast.LENGTH_SHORT,
                ).show()
            } else {
                Toast.makeText(
                    context,
                    context.getString(R.string.settings_font_import_failed),
                    Toast.LENGTH_SHORT,
                ).show()
            }
        }

    SettingsGroup(
        title = stringResource(R.string.settings_font_header),
        onReset =
            if (currentFont != SettingsRepository.DEFAULT_FONT) {
                { onFontSelected(SettingsRepository.DEFAULT_FONT) }
            } else {
                null
            },
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            DuduButton(
                onClick = { expanded = !expanded },
                variant = DuduButtonVariant.Outlined,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    DuduText(
                        if (current == DuduFontOption.Custom) {
                            stringResource(R.string.settings_font_custom)
                        } else {
                            current.label
                        },
                        style = typography.label,
                        modifier = Modifier.padding(start = 2.dp),
                    )
                    me.whynbnb.dudu.ui.components.DuduIcon(
                        me.whynbnb.dudu.ui.components.DuduIcon.ChevronDown,
                        color = colors.textMuted,
                        size = 18.dp,
                    )
                }
            }

            AnimatedVisibility(visible = expanded, enter = expandVertically(), exit = shrinkVertically()) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp), modifier = Modifier.fillMaxWidth()) {
                    DuduFontOption.entries.filter { it != DuduFontOption.Custom }.forEach { option ->
                        val isSelected = option == current
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(DuduShapes.small)
                                .background(if (isSelected) colors.accent.copy(alpha = 0.12f) else colors.surfaceVariant.copy(alpha = 0.55f))
                                .clickable {
                                    onFontSelected(option.id)
                                    expanded = false
                                }
                                .padding(horizontal = 10.dp, vertical = 7.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                DuduText(
                                    option.label,
                                    style = typography.label,
                                    color = if (isSelected) colors.accent else colors.textPrimary,
                                )
                                if (isSelected) {
                                    me.whynbnb.dudu.ui.components.DuduIcon(
                                        me.whynbnb.dudu.ui.components.DuduIcon.Check,
                                        color = colors.accent,
                                        size = 18.dp,
                                    )
                                }
                            }
                        }
                    }
                    if (customFontAvailable) {
                        val isSelected = current == DuduFontOption.Custom
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(DuduShapes.small)
                                .background(if (isSelected) colors.accent.copy(alpha = 0.12f) else colors.surfaceVariant.copy(alpha = 0.55f))
                                .clickable {
                                    onFontSelected(DuduFontOption.Custom.id)
                                    expanded = false
                                }
                                .padding(horizontal = 10.dp, vertical = 7.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                DuduText(
                                    stringResource(R.string.settings_font_custom),
                                    style = typography.label,
                                    color = if (isSelected) colors.accent else colors.textPrimary,
                                )
                                if (isSelected) {
                                    me.whynbnb.dudu.ui.components.DuduIcon(
                                        me.whynbnb.dudu.ui.components.DuduIcon.Check,
                                        color = colors.accent,
                                        size = 18.dp,
                                    )
                                }
                            }
                        }
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(DuduShapes.small)
                            .clickable {
                                fontPicker.launch(arrayOf("*/*"))
                            }
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                    ) {
                        DuduText(
                            stringResource(R.string.settings_font_import),
                            style = typography.label,
                            color = colors.accent,
                        )
                    }
                }
            }
        }
    }
}
