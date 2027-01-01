package me.whynbnb.dudu.ui.screens.Settings

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt
import me.whynbnb.dudu.R
import me.whynbnb.dudu.data.repository.SettingsRepository
import me.whynbnb.dudu.ui.components.DuduButton
import me.whynbnb.dudu.ui.components.DuduButtonVariant
import me.whynbnb.dudu.ui.components.DuduSegmentedControl
import me.whynbnb.dudu.ui.components.DuduText
import me.whynbnb.dudu.ui.components.DuduTextField
import me.whynbnb.dudu.ui.screens.SessionBrowser.SessionPickerStyle
import me.whynbnb.dudu.ui.screens.Terminal.TerminalTabMode
import me.whynbnb.dudu.ui.screens.Terminal.TerminalTabPlacement
import me.whynbnb.dudu.ui.screens.Terminal.TerminalToolboxMode
import me.whynbnb.dudu.ui.terminal.BuiltinShortcutStore
import me.whynbnb.dudu.ui.terminal.KeyboardAccessoryBar
import me.whynbnb.dudu.ui.terminal.ModifierState
import me.whynbnb.dudu.ui.terminal.ResolvedAccessoryEntry
import me.whynbnb.dudu.ui.terminal.TerminalAccessoryLayoutStore
import me.whynbnb.dudu.ui.terminal.TerminalCustomActionStore
import me.whynbnb.dudu.ui.terminal.TerminalCustomKeyGroup
import me.whynbnb.dudu.ui.theme.DuduColors
import me.whynbnb.dudu.ui.theme.DuduShapes
import me.whynbnb.dudu.ui.theme.DuduTypography

enum class TerminalSettingsPage(@StringRes val labelRes: Int) {
    Display(R.string.settings_terminal_page_display),
    Tabs(R.string.settings_terminal_page_tabs),
    Keys(R.string.settings_terminal_page_keys),
    Floating(R.string.settings_terminal_page_floating),
    Clipboard(R.string.settings_terminal_page_clipboard),
}

@Composable
internal fun TerminalDisplaySettingsPage(
    darkThemeName: String,
    onDarkThemeSelected: (String) -> Unit,
    lightThemeName: String,
    onLightThemeSelected: (String) -> Unit,
    themeMode: me.whynbnb.dudu.ui.theme.ThemeMode,
    currentFont: String,
    onFontSelected: (String) -> Unit,
    currentTerminalFontSize: Float,
    onTerminalFontSizeChanged: (Float) -> Unit,
    keepScreenAwake: Boolean,
    onKeepScreenAwakeChanged: (Boolean) -> Unit,
    hideStatusBar: Boolean,
    onHideStatusBarChanged: (Boolean) -> Unit,
    hideNavigationBar: Boolean,
    onHideNavigationBarChanged: (Boolean) -> Unit,
    disableAutocorrect: Boolean,
    onDisableAutocorrectChanged: (Boolean) -> Unit,
    currentTerminalScrollbackLines: Int = 1000,
    onTerminalScrollbackLinesChanged: (Int) -> Unit = {},
    bellVibrateEnabled: Boolean = true,
    onBellVibrateEnabledChanged: (Boolean) -> Unit = {},
    bellSoundEnabled: Boolean = false,
    onBellSoundEnabledChanged: (Boolean) -> Unit = {},
    showAdvanced: Boolean = false,
    onShowAdvancedChange: (Boolean) -> Unit = {},
) {
    val colors = DuduColors.current
    val typography = DuduTypography.current

    TerminalThemeSection(
        darkThemeName = darkThemeName,
        onDarkThemeSelected = onDarkThemeSelected,
        lightThemeName = lightThemeName,
        onLightThemeSelected = onLightThemeSelected,
        themeMode = themeMode,
    )
    FontSelectorSection(currentFont = currentFont, onFontSelected = onFontSelected)

    val scrollbackOptions = remember { listOf(500, 1000, 2000, 5000, 10000) }
    val scrollbackLabels = remember(scrollbackOptions) {
        scrollbackOptions.associateWith { value ->
            if (value >= 1000) "${value / 1000}k" else value.toString()
        }
    }
    val currentScrollback =
        scrollbackOptions.minByOrNull { kotlin.math.abs(it - currentTerminalScrollbackLines) }
            ?: SettingsRepository.DEFAULT_TERMINAL_SCROLLBACK_LINES
    SettingsGroup(title = stringResource(R.string.settings_terminal_header)) {
        SettingsCustomRow(
            title = stringResource(R.string.settings_font_size),
            onReset =
                if (currentTerminalFontSize != SettingsRepository.DEFAULT_TERMINAL_FONT_SIZE) {
                    {
                        onTerminalFontSizeChanged(
                            SettingsRepository.DEFAULT_TERMINAL_FONT_SIZE,
                        )
                    }
                } else {
                    null
                },
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    DuduButton(
                        onClick = {
                            onTerminalFontSizeChanged(
                                (currentTerminalFontSize.roundToInt() - 1)
                                    .coerceAtLeast(
                                        SettingsRepository.MIN_TERMINAL_FONT_SIZE.toInt(),
                                    )
                                    .toFloat(),
                            )
                        },
                        variant = DuduButtonVariant.Ghost,
                        backgroundColor = colors.surfaceVariant,
                        enabled =
                            currentTerminalFontSize.roundToInt() >
                                SettingsRepository.MIN_TERMINAL_FONT_SIZE.toInt(),
                        contentPadding = PaddingValues(0.dp),
                        modifier = Modifier.width(36.dp),
                    ) {
                        DuduText(
                            "−",
                            style = typography.title,
                            color =
                                if (currentTerminalFontSize.roundToInt() >
                                    SettingsRepository.MIN_TERMINAL_FONT_SIZE.toInt()
                                ) {
                                    colors.textPrimary
                                } else {
                                    colors.disabledText
                                },
                        )
                    }
                    DuduTextField(
                        value = "${currentTerminalFontSize.toInt()}",
                        onValueChange = { value ->
                            val digits = value.filter { it.isDigit() }
                            if (digits.isNotEmpty()) {
                                val parsed =
                                    digits.toIntOrNull()
                                        ?: SettingsRepository.MIN_TERMINAL_FONT_SIZE.toInt()
                                onTerminalFontSizeChanged(
                                    parsed
                                        .coerceIn(
                                            SettingsRepository.MIN_TERMINAL_FONT_SIZE.toInt(),
                                            SettingsRepository.MAX_TERMINAL_FONT_SIZE.toInt(),
                                        )
                                        .toFloat(),
                                )
                            }
                        },
                        label = "",
                        showLabel = false,
                        singleLine = true,
                        modifier = Modifier.width(56.dp),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        autoFocus = false,
                        textAlign = TextAlign.Center,
                    )
                    DuduButton(
                        onClick = {
                            onTerminalFontSizeChanged(
                                (currentTerminalFontSize.roundToInt() + 1)
                                    .coerceAtMost(
                                        SettingsRepository.MAX_TERMINAL_FONT_SIZE.toInt(),
                                    )
                                    .toFloat(),
                            )
                        },
                        variant = DuduButtonVariant.Ghost,
                        backgroundColor = colors.surfaceVariant,
                        enabled =
                            currentTerminalFontSize.roundToInt() <
                                SettingsRepository.MAX_TERMINAL_FONT_SIZE.toInt(),
                        contentPadding = PaddingValues(0.dp),
                        modifier = Modifier.width(36.dp),
                    ) {
                        DuduText(
                            "+",
                            style = typography.title,
                            color =
                                if (currentTerminalFontSize.roundToInt() <
                                    SettingsRepository.MAX_TERMINAL_FONT_SIZE.toInt()
                                ) {
                                    colors.textPrimary
                                } else {
                                    colors.disabledText
                                },
                        )
                    }
                }
            }
        }
        SettingsCustomRow(
            title = stringResource(R.string.settings_scrollback),
            description = stringResource(R.string.settings_scrollback_hint),
            onReset =
                if (currentScrollback != SettingsRepository.DEFAULT_TERMINAL_SCROLLBACK_LINES) {
                    {
                        onTerminalScrollbackLinesChanged(
                            SettingsRepository.DEFAULT_TERMINAL_SCROLLBACK_LINES,
                        )
                    }
                } else {
                    null
                },
        ) {
            DuduSegmentedControl(
                options = scrollbackOptions,
                labels = scrollbackLabels,
                selected = currentScrollback,
                onSelect = onTerminalScrollbackLinesChanged,
            )
        }
        SettingsSwitchRow(
            title = stringResource(R.string.settings_bell_vibrate),
            description = stringResource(R.string.settings_bell_vibrate_hint),
            checked = bellVibrateEnabled,
            onCheckedChange = onBellVibrateEnabledChanged,
            onReset = if (!bellVibrateEnabled) {
                { onBellVibrateEnabledChanged(true) }
            } else {
                null
            },
        )
        SettingsSwitchRow(
            title = stringResource(R.string.settings_bell_sound),
            description = stringResource(R.string.settings_bell_sound_hint),
            checked = bellSoundEnabled,
            onCheckedChange = onBellSoundEnabledChanged,
            onReset = if (bellSoundEnabled) {
                { onBellSoundEnabledChanged(false) }
            } else {
                null
            },
        )
    }

    SettingsGroup(title = stringResource(R.string.settings_screen_header)) {
        SettingsSwitchRow(
            title = stringResource(R.string.settings_keep_screen_awake),
            description = stringResource(R.string.settings_keep_screen_awake_hint),
            checked = keepScreenAwake,
            onCheckedChange = onKeepScreenAwakeChanged,
            onReset = if (keepScreenAwake) {
                { onKeepScreenAwakeChanged(false) }
            } else {
                null
            },
        )
    }

    SettingsGroup(title = stringResource(R.string.settings_input_header)) {
        SettingsSwitchRow(
            title = stringResource(R.string.settings_disable_autocorrect),
            description = stringResource(R.string.settings_disable_autocorrect_hint),
            checked = disableAutocorrect,
            onCheckedChange = onDisableAutocorrectChanged,
            onReset = if (disableAutocorrect) {
                { onDisableAutocorrectChanged(false) }
            } else {
                null
            },
        )
    }

    SettingsAdvancedArea(
        showAdvanced = showAdvanced,
        onShowAdvancedChange = onShowAdvancedChange,
    ) {
        SettingsGroup(
            title = stringResource(R.string.settings_immersive_header),
            badge = stringResource(R.string.settings_advanced_badge),
        ) {
            SettingsSwitchRow(
                title = stringResource(R.string.settings_hide_status_bar),
                description = stringResource(R.string.settings_hide_status_bar_hint),
                checked = hideStatusBar,
                onCheckedChange = onHideStatusBarChanged,
                onReset = if (hideStatusBar) {
                    { onHideStatusBarChanged(false) }
                } else {
                    null
                },
            )
            SettingsSwitchRow(
                title = stringResource(R.string.settings_hide_navigation_bar),
                description = stringResource(R.string.settings_hide_navigation_bar_hint),
                checked = hideNavigationBar,
                onCheckedChange = onHideNavigationBarChanged,
                onReset = if (hideNavigationBar) {
                    { onHideNavigationBarChanged(false) }
                } else {
                    null
                },
            )
        }
    }
}

@Composable
internal fun TerminalTabsSettingsPage(
    currentTabMode: TerminalTabMode,
    onTabModeChanged: (TerminalTabMode) -> Unit,
    currentTabPlacement: TerminalTabPlacement = TerminalTabPlacement.Top,
    onTabPlacementChanged: (TerminalTabPlacement) -> Unit = {},
    tabStripHidden: Boolean,
    onTabStripHiddenChanged: (Boolean) -> Unit,
    currentSessionPickerStyle: SessionPickerStyle,
    onSessionPickerStyleChanged: (SessionPickerStyle) -> Unit,
    localShellEnabled: Boolean,
    onLocalShellEnabledChanged: (Boolean) -> Unit,
    autoReconnect: Boolean,
    onAutoReconnectChanged: (Boolean) -> Unit,
    restoreTabsEnabled: Boolean = true,
    onRestoreTabsEnabledChanged: (Boolean) -> Unit = {},
    showAdvanced: Boolean = false,
    onShowAdvancedChange: (Boolean) -> Unit = {},
) {
    SettingsGroup(title = stringResource(R.string.settings_tabs_header)) {
        SettingsCustomRow(
            title = stringResource(R.string.settings_tab_interface),
            onReset = if (currentTabMode != TerminalTabMode.Strip) {
                { onTabModeChanged(TerminalTabMode.Strip) }
            } else {
                null
            },
        ) {
            DuduSegmentedControl(
                options = TerminalTabMode.entries,
                labels =
                    mapOf(
                        TerminalTabMode.Classic to
                            stringResource(R.string.settings_tab_mode_palette),
                        TerminalTabMode.Strip to
                            stringResource(R.string.settings_tab_mode_strip),
                    ),
                selected = currentTabMode,
                onSelect = onTabModeChanged,
            )
        }
        if (currentTabMode == TerminalTabMode.Strip) {
            SettingsCustomRow(
                title = stringResource(R.string.settings_tab_position),
                onReset = if (currentTabPlacement != TerminalTabPlacement.Top) {
                    { onTabPlacementChanged(TerminalTabPlacement.Top) }
                } else {
                    null
                },
            ) {
                DuduSegmentedControl(
                    options = TerminalTabPlacement.entries,
                    labels =
                        mapOf(
                            TerminalTabPlacement.Top to
                                stringResource(R.string.settings_tab_position_top),
                            TerminalTabPlacement.Bottom to
                                stringResource(R.string.settings_tab_position_bottom),
                            TerminalTabPlacement.Sidebar to
                                stringResource(R.string.settings_tab_position_sidebar),
                        ),
                    selected = currentTabPlacement,
                    onSelect = onTabPlacementChanged,
                )
            }
        }
        SettingsSwitchRow(
            title = stringResource(R.string.settings_hide_tab_strip),
            description = stringResource(R.string.settings_hide_tab_strip_hint),
            checked = tabStripHidden,
            onCheckedChange = onTabStripHiddenChanged,
            enabled = currentTabMode == TerminalTabMode.Strip,
            onReset = if (tabStripHidden) {
                { onTabStripHiddenChanged(false) }
            } else {
                null
            },
        )
    }

    SettingsGroup(title = stringResource(R.string.settings_sessions_header)) {
        SettingsSwitchRow(
            title = stringResource(R.string.settings_auto_reconnect),
            description = stringResource(R.string.settings_auto_reconnect_hint),
            checked = autoReconnect,
            onCheckedChange = onAutoReconnectChanged,
            onReset = if (autoReconnect) {
                { onAutoReconnectChanged(false) }
            } else {
                null
            },
        )
        SettingsSwitchRow(
            title = stringResource(R.string.settings_restore_tabs),
            description = stringResource(R.string.settings_restore_tabs_hint),
            checked = restoreTabsEnabled,
            onCheckedChange = onRestoreTabsEnabledChanged,
            onReset = if (!restoreTabsEnabled) {
                { onRestoreTabsEnabledChanged(true) }
            } else {
                null
            },
        )
        SettingsCustomRow(
            title = stringResource(R.string.settings_session_picker),
            description = stringResource(R.string.settings_session_picker_hint),
            onReset = if (currentSessionPickerStyle != SessionPickerStyle.Panel) {
                { onSessionPickerStyleChanged(SessionPickerStyle.Panel) }
            } else {
                null
            },
        ) {
            DuduSegmentedControl(
                options = SessionPickerStyle.entries,
                labels =
                    mapOf(
                        SessionPickerStyle.Panel to
                            stringResource(R.string.settings_session_picker_panel),
                        SessionPickerStyle.Browser to
                            stringResource(R.string.settings_session_picker_browser),
                    ),
                selected = currentSessionPickerStyle,
                onSelect = onSessionPickerStyleChanged,
            )
        }
        SettingsSwitchRow(
            title = stringResource(R.string.settings_enable_local_shell),
            description = stringResource(R.string.settings_enable_local_shell_hint),
            checked = localShellEnabled,
            onCheckedChange = onLocalShellEnabledChanged,
            onReset = if (!localShellEnabled) {
                { onLocalShellEnabledChanged(true) }
            } else {
                null
            },
        )
    }
}

@Composable
internal fun TerminalKeysSettingsPage(
    currentAccessoryLayoutIds: List<String>,
    onEditAccessoryLayout: () -> Unit,
    accessoryBarSingleRow: Boolean,
    onAccessoryBarSingleRowChanged: (Boolean) -> Unit,
    accessoryBarOnlyWithKeyboard: Boolean,
    onAccessoryBarOnlyWithKeyboardChanged: (Boolean) -> Unit,
    hideAccessoryBar: Boolean,
    onHideAccessoryBarChanged: (Boolean) -> Unit,
    accessoryOneShotModifiers: Boolean,
    onAccessoryOneShotModifiersChanged: (Boolean) -> Unit,
    currentTerminalCustomKeyGroups: List<TerminalCustomKeyGroup>,
    onEditCustomActions: () -> Unit,
    showCustomActionsFab: Boolean,
    onShowCustomActionsFabChanged: (Boolean) -> Unit,
    builtinShortcuts: Map<String, String>,
    onEditDuduCommands: () -> Unit,
    commandSnippetCount: Int = 0,
    onEditCommandSnippets: () -> Unit = {},
    onResetAccessoryLayout: () -> Unit = {},
    onResetCustomActions: () -> Unit = {},
    onResetDuduCommands: () -> Unit = {},
    onResetCommandSnippets: () -> Unit = {},
    showAdvanced: Boolean = false,
    onShowAdvancedChange: (Boolean) -> Unit = {},
) {
    val colors = DuduColors.current
    val typography = DuduTypography.current
    val selectedEntries: List<ResolvedAccessoryEntry> =
        remember(currentAccessoryLayoutIds) {
            TerminalAccessoryLayoutStore.resolveSelectedLayout(currentAccessoryLayoutIds)
        }
    val accessoryLayoutIsDefault =
        TerminalAccessoryLayoutStore.normalizeIds(currentAccessoryLayoutIds) ==
            TerminalAccessoryLayoutStore.defaultLayoutIds()
    val customActionsAreDefault =
        currentTerminalCustomKeyGroups == TerminalCustomActionStore.defaultGroups()
    val duduCommandsAreDefault = builtinShortcuts == BuiltinShortcutStore.defaults

    SettingsGroup(title = stringResource(R.string.settings_accessory_header)) {
        SettingsActionRow(
            title = stringResource(R.string.settings_accessory_keys),
            description =
                if (selectedEntries.isEmpty()) {
                    stringResource(R.string.settings_no_keys_enabled)
                } else {
                    pluralStringResource(
                        R.plurals.settings_keys_enabled,
                        selectedEntries.size,
                        selectedEntries.size,
                    )
                },
            actionLabel = stringResource(R.string.action_customize),
            onAction = onEditAccessoryLayout,
            onReset = if (!accessoryLayoutIsDefault) onResetAccessoryLayout else null,
        )
        SettingsSwitchRow(
            title = stringResource(R.string.settings_single_row_bar),
            description = stringResource(R.string.settings_single_row_bar_hint),
            checked = accessoryBarSingleRow,
            onCheckedChange = onAccessoryBarSingleRowChanged,
            onReset = if (accessoryBarSingleRow) {
                { onAccessoryBarSingleRowChanged(false) }
            } else {
                null
            },
        )
        SettingsSwitchRow(
            title = stringResource(R.string.settings_bar_only_with_keyboard),
            description = stringResource(R.string.settings_bar_only_with_keyboard_hint),
            checked = accessoryBarOnlyWithKeyboard,
            onCheckedChange = onAccessoryBarOnlyWithKeyboardChanged,
            onReset = if (accessoryBarOnlyWithKeyboard) {
                { onAccessoryBarOnlyWithKeyboardChanged(false) }
            } else {
                null
            },
        )
        SettingsSwitchRow(
            title = stringResource(R.string.settings_hide_accessory_bar),
            description = stringResource(R.string.settings_hide_accessory_bar_hint),
            checked = hideAccessoryBar,
            onCheckedChange = onHideAccessoryBarChanged,
            onReset = if (hideAccessoryBar) {
                { onHideAccessoryBarChanged(false) }
            } else {
                null
            },
        )
        SettingsSwitchRow(
            title = stringResource(R.string.settings_one_shot_modifiers),
            description = stringResource(R.string.settings_one_shot_modifiers_hint),
            checked = accessoryOneShotModifiers,
            onCheckedChange = onAccessoryOneShotModifiersChanged,
            onReset = if (accessoryOneShotModifiers) {
                { onAccessoryOneShotModifiersChanged(false) }
            } else {
                null
            },
        )
        if (selectedEntries.isEmpty()) {
            SettingsNote(stringResource(R.string.settings_choose_keys_hint))
        } else {
            SettingsPreviewContainer {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(colors.surfaceVariant, DuduShapes.small)
                        .padding(vertical = 4.dp),
                ) {
                    KeyboardAccessoryBar(
                        entries = selectedEntries,
                        modifierState = ModifierState(),
                        onAction = {},
                        useSingleRow = accessoryBarSingleRow,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }

    SettingsAdvancedArea(
        showAdvanced = showAdvanced,
        onShowAdvancedChange = onShowAdvancedChange,
    ) {
        SettingsGroup(
            title = stringResource(R.string.settings_shortcuts_header),
            description = stringResource(R.string.settings_create_quick_keys),
            badge = stringResource(R.string.settings_advanced_badge),
        ) {
            val actionCount = currentTerminalCustomKeyGroups.sumOf { it.actions.size }
            SettingsActionRow(
                title = stringResource(R.string.settings_custom_actions),
                description =
                    if (actionCount == 0) {
                        stringResource(R.string.settings_no_custom_actions)
                    } else {
                        pluralStringResource(
                            R.plurals.settings_actions_count,
                            actionCount,
                            actionCount,
                        )
                    },
                actionLabel = stringResource(R.string.action_customize),
                onAction = onEditCustomActions,
                onReset = if (!customActionsAreDefault) onResetCustomActions else null,
            )
            SettingsSwitchRow(
                title = stringResource(R.string.settings_show_actions_button),
                description = stringResource(R.string.settings_show_actions_button_hint),
                checked = showCustomActionsFab,
                onCheckedChange = onShowCustomActionsFabChanged,
                onReset = if (!showCustomActionsFab) {
                    { onShowCustomActionsFabChanged(true) }
                } else {
                    null
                },
            )
        }

        SettingsGroup(
            title = stringResource(R.string.command_snippets_editor_title),
            description = stringResource(R.string.settings_command_snippets_hint),
            badge = stringResource(R.string.settings_advanced_badge),
        ) {
            SettingsActionRow(
                title = stringResource(R.string.settings_command_snippets_title),
                description =
                    if (commandSnippetCount == 0) {
                        stringResource(R.string.command_snippets_empty)
                    } else {
                        pluralStringResource(
                            R.plurals.settings_snippets_count,
                            commandSnippetCount,
                            commandSnippetCount,
                        )
                    },
                actionLabel = stringResource(R.string.action_manage),
                onAction = onEditCommandSnippets,
                onReset = if (commandSnippetCount > 0) onResetCommandSnippets else null,
            )
        }

        SettingsGroup(
            title = stringResource(R.string.settings_dudu_commands),
            description = stringResource(R.string.settings_assign_shortcuts_hint),
            badge = stringResource(R.string.settings_advanced_badge),
        ) {
            val boundCount = builtinShortcuts.count { it.value.isNotEmpty() }
            SettingsActionRow(
                title = stringResource(R.string.settings_shortcut_bindings),
                description =
                    if (boundCount == 0) {
                        stringResource(R.string.settings_no_shortcuts)
                    } else {
                        pluralStringResource(
                            R.plurals.settings_shortcuts_count,
                            boundCount,
                            boundCount,
                        )
                    },
                actionLabel = stringResource(R.string.action_customize),
                onAction = onEditDuduCommands,
                onReset = if (!duduCommandsAreDefault) onResetDuduCommands else null,
            )
        }
    }
}

@Composable
internal fun TerminalFloatingSettingsPage(
    floatingToolboxEnabled: Boolean,
    onFloatingToolboxEnabledChanged: (Boolean) -> Unit,
    floatingControlsMode: Boolean,
    onFloatingControlsModeChanged: (Boolean) -> Unit,
    toolboxMode: TerminalToolboxMode = TerminalToolboxMode.Floating,
    onToolboxModeChanged: (TerminalToolboxMode) -> Unit = {},
    toolboxOrder: List<String> = me.whynbnb.dudu.ui.screens.Terminal.TerminalToolboxStore.defaultOrder,
    toolboxHiddenIds: Set<String> = emptySet(),
    onToolboxOrderChanged: (List<String>) -> Unit = {},
    onToolboxItemHiddenChanged: (String, Boolean) -> Unit = { _, _ -> },
    onResetToolboxCustomization: () -> Unit = {},
    showAdvanced: Boolean = false,
    onShowAdvancedChange: (Boolean) -> Unit = {},
) {
    val toolboxModeLabels =
        mapOf(
            TerminalToolboxMode.Floating to stringResource(R.string.settings_toolbox_mode_floating),
            TerminalToolboxMode.SidebarLeft to stringResource(R.string.settings_toolbox_mode_left),
            TerminalToolboxMode.SidebarRight to stringResource(R.string.settings_toolbox_mode_right),
        )
    SettingsGroup(title = stringResource(R.string.settings_floating_header)) {
        SettingsSwitchRow(
            title = stringResource(R.string.settings_floating_toolbox),
            description = stringResource(R.string.settings_floating_toolbox_hint),
            checked = floatingToolboxEnabled,
            onCheckedChange = onFloatingToolboxEnabledChanged,
            onReset = if (!floatingToolboxEnabled) {
                { onFloatingToolboxEnabledChanged(true) }
            } else {
                null
            },
        )
        SettingsCustomRow(
            title = stringResource(R.string.settings_toolbox_style),
            description = stringResource(R.string.settings_toolbox_style_hint),
            onReset = if (toolboxMode != TerminalToolboxMode.Floating) {
                { onToolboxModeChanged(TerminalToolboxMode.Floating) }
            } else {
                null
            },
        ) {
            DuduSegmentedControl(
                options = TerminalToolboxMode.entries,
                labels = toolboxModeLabels,
                selected = toolboxMode,
                onSelect = onToolboxModeChanged,
            )
        }
        SettingsSwitchRow(
            title = stringResource(R.string.settings_floating_controls_mode),
            description = stringResource(R.string.settings_floating_controls_mode_hint),
            checked = floatingControlsMode,
            onCheckedChange = onFloatingControlsModeChanged,
            onReset = if (!floatingControlsMode) {
                { onFloatingControlsModeChanged(true) }
            } else {
                null
            },
        )
    }
    SettingsAdvancedArea(
        showAdvanced = showAdvanced,
        onShowAdvancedChange = onShowAdvancedChange,
    ) {
        SettingsGroup(
            title = stringResource(R.string.settings_toolbox_items),
            description = stringResource(R.string.settings_toolbox_items_hint),
            badge = stringResource(R.string.settings_advanced_badge),
        ) {
            TerminalToolboxItemsCustomizer(
                order = toolboxOrder,
                hiddenIds = toolboxHiddenIds,
                onOrderChange = onToolboxOrderChanged,
                onHiddenChange = onToolboxItemHiddenChanged,
            )
            SettingsActionRow(
                title = stringResource(R.string.settings_toolbox_reset),
                description = stringResource(R.string.settings_toolbox_reset_hint),
                actionLabel = stringResource(R.string.action_reset),
                onAction = onResetToolboxCustomization,
            )
        }
    }
}

@Composable
internal fun TerminalClipboardSettingsPage(
    remoteClipboardWriteEnabled: Boolean,
    onRemoteClipboardWriteEnabledChanged: (Boolean) -> Unit,
    clipboardHistoryEnabled: Boolean,
    onClipboardHistoryEnabledChanged: (Boolean) -> Unit,
    clipboardAutoClearSeconds: Int = 0,
    onClipboardAutoClearSecondsChanged: (Int) -> Unit = {},
    showAdvanced: Boolean = false,
    onShowAdvancedChange: (Boolean) -> Unit = {},
) {
    val clearOptions = remember { listOf(0, 15, 30, 60, 120) }
    val clearLabels =
        mapOf(
            0 to stringResource(R.string.settings_clipboard_auto_clear_off),
            15 to "15s",
            30 to "30s",
            60 to "1m",
            120 to "2m",
        )
    SettingsGroup(title = stringResource(R.string.settings_clipboard_header)) {
        SettingsSwitchRow(
            title = stringResource(R.string.settings_clipboard_history),
            description = stringResource(R.string.settings_clipboard_history_hint),
            checked = clipboardHistoryEnabled,
            onCheckedChange = onClipboardHistoryEnabledChanged,
            onReset = if (!clipboardHistoryEnabled) {
                { onClipboardHistoryEnabledChanged(true) }
            } else {
                null
            },
        )
        SettingsCustomRow(
            title = stringResource(R.string.settings_clipboard_auto_clear),
            description = stringResource(R.string.settings_clipboard_auto_clear_hint),
            onReset =
                if (clipboardAutoClearSeconds != SettingsRepository.DEFAULT_CLIPBOARD_AUTO_CLEAR_SECONDS) {
                    {
                        onClipboardAutoClearSecondsChanged(
                            SettingsRepository.DEFAULT_CLIPBOARD_AUTO_CLEAR_SECONDS,
                        )
                    }
                } else {
                    null
                },
        ) {
            DuduSegmentedControl(
                options = clearOptions,
                labels = clearLabels,
                selected =
                    clearOptions.minByOrNull {
                        kotlin.math.abs(it - clipboardAutoClearSeconds)
                    } ?: 0,
                onSelect = onClipboardAutoClearSecondsChanged,
            )
        }
    }
    SettingsAdvancedArea(
        showAdvanced = showAdvanced,
        onShowAdvancedChange = onShowAdvancedChange,
    ) {
        SettingsGroup(
            title = stringResource(R.string.settings_remote_clipboard_header),
            badge = stringResource(R.string.settings_advanced_badge),
        ) {
            SettingsSwitchRow(
                title = stringResource(R.string.settings_allow_remote_clipboard),
                description = stringResource(R.string.settings_allow_remote_clipboard_hint),
                checked = remoteClipboardWriteEnabled,
                onCheckedChange = onRemoteClipboardWriteEnabledChanged,
                onReset = if (remoteClipboardWriteEnabled) {
                    { onRemoteClipboardWriteEnabledChanged(false) }
                } else {
                    null
                },
            )
        }
    }
}
