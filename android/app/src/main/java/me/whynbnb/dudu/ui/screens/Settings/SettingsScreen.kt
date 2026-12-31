package me.whynbnb.dudu.ui.screens.Settings

import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import me.whynbnb.dudu.R
import me.whynbnb.dudu.ui.components.DuduButton
import me.whynbnb.dudu.ui.components.DuduButtonVariant
import me.whynbnb.dudu.ui.components.DuduText
import me.whynbnb.dudu.ui.screens.Keys.KeysContent
import me.whynbnb.dudu.ui.screens.Keys.KeysViewModel
import me.whynbnb.dudu.ui.screens.SessionBrowser.SessionPickerStyle
import me.whynbnb.dudu.ui.screens.Terminal.TerminalTabMode
import me.whynbnb.dudu.ui.terminal.TerminalCustomKeyGroup
import me.whynbnb.dudu.ui.theme.DuduColors
import me.whynbnb.dudu.ui.theme.DuduShapes
import me.whynbnb.dudu.ui.theme.DuduTypography
import me.whynbnb.dudu.ui.theme.ThemeMode

enum class SettingsCategory(@StringRes val labelRes: Int) {
    Appearance(R.string.settings_category_appearance),
    Terminal(R.string.settings_category_terminal),
    Keys(R.string.settings_category_keys),
    Network(R.string.settings_category_network),
    Security(R.string.settings_category_security),
}

private val SettingsWideLayoutBreakpoint = 640.dp
private val SettingsContentMaxWidth = 760.dp

@Composable
fun SettingsScreen(
    currentTheme: String,
    currentFont: String,
    appLockEnabled: Boolean,
    requireAuthOnConnect: Boolean,
    localShellEnabled: Boolean,
    keepScreenAwake: Boolean,
    hideStatusBar: Boolean,
    hideNavigationBar: Boolean,
    hideScreenContents: Boolean,
    disableAutocorrect: Boolean,
    remoteClipboardWriteEnabled: Boolean,
    clipboardHistoryEnabled: Boolean = true,
    autoReconnect: Boolean = false,
    currentAccessoryLayoutIds: List<String>,
    accessoryBarSingleRow: Boolean,
    accessoryBarOnlyWithKeyboard: Boolean,
    hideAccessoryBar: Boolean,
    floatingToolboxEnabled: Boolean = true,
    floatingControlsMode: Boolean = true,
    tabStripHidden: Boolean = false,
    accessoryOneShotModifiers: Boolean,
    currentTerminalCustomKeyGroups: List<TerminalCustomKeyGroup>,
    showCustomActionsFab: Boolean,
    onShowCustomActionsFabChanged: (Boolean) -> Unit,
    builtinShortcuts: Map<String, String> = emptyMap(),
    onBuiltinShortcutsChanged: (Map<String, String>) -> Unit = {},
    currentTabMode: TerminalTabMode = TerminalTabMode.Strip,
    onTabModeChanged: (TerminalTabMode) -> Unit = {},
    currentSessionPickerStyle: SessionPickerStyle = SessionPickerStyle.Panel,
    onSessionPickerStyleChanged: (SessionPickerStyle) -> Unit = {},
    themeMode: ThemeMode,
    lightThemeName: String,
    onThemeSelected: (String) -> Unit,
    onThemeModeChanged: (ThemeMode) -> Unit,
    onLightThemeSelected: (String) -> Unit,
    onFontSelected: (String) -> Unit,
    onAppLockEnabledChanged: (Boolean) -> Unit,
    onRequireAuthOnConnectChanged: (Boolean) -> Unit,
    onLocalShellEnabledChanged: (Boolean) -> Unit,
    onKeepScreenAwakeChanged: (Boolean) -> Unit,
    onHideStatusBarChanged: (Boolean) -> Unit,
    onHideNavigationBarChanged: (Boolean) -> Unit,
    onHideScreenContentsChanged: (Boolean) -> Unit,
    onDisableAutocorrectChanged: (Boolean) -> Unit,
    onRemoteClipboardWriteEnabledChanged: (Boolean) -> Unit,
    onClipboardHistoryEnabledChanged: (Boolean) -> Unit = {},
    onAutoReconnectChanged: (Boolean) -> Unit = {},
    onAccessoryLayoutChanged: (List<String>) -> Unit,
    onAccessoryBarSingleRowChanged: (Boolean) -> Unit,
    onAccessoryBarOnlyWithKeyboardChanged: (Boolean) -> Unit,
    onHideAccessoryBarChanged: (Boolean) -> Unit,
    onFloatingToolboxEnabledChanged: (Boolean) -> Unit = {},
    onFloatingControlsModeChanged: (Boolean) -> Unit = {},
    onTabStripHiddenChanged: (Boolean) -> Unit = {},
    onAccessoryOneShotModifiersChanged: (Boolean) -> Unit,
    currentTerminalFontSize: Float = 14f,
    onTerminalFontSizeChanged: (Float) -> Unit = {},
    onTerminalCustomActionsChanged: (List<TerminalCustomKeyGroup>) -> Unit,
    backupViewModel: SettingsBackupViewModel? = null,
    keysViewModel: KeysViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = DuduColors.current
    val typography = DuduTypography.current
    var selectedCategory by remember { mutableStateOf(SettingsCategory.Appearance) }
    var selectedTerminalPage by remember { mutableStateOf(TerminalSettingsPage.Display) }
    var showAccessoryEditor by remember { mutableStateOf(false) }
    var showCustomActionEditor by remember { mutableStateOf(false) }
    var showDuduCommandsEditor by remember { mutableStateOf(false) }
    var showBackupSheet by remember { mutableStateOf(false) }

    BackHandler(enabled = true) {
        when {
            showBackupSheet -> {
                backupViewModel?.dismissSheet()
                showBackupSheet = false
            }
            showCustomActionEditor -> showCustomActionEditor = false
            showDuduCommandsEditor -> showDuduCommandsEditor = false
            showAccessoryEditor -> showAccessoryEditor = false
            else -> onBack()
        }
    }

    val pageContent: @Composable () -> Unit = {
        when (selectedCategory) {
            SettingsCategory.Appearance -> {
                ThemeSelectorSection(
                    darkThemeName = currentTheme,
                    onDarkThemeSelected = onThemeSelected,
                    lightThemeName = lightThemeName,
                    onLightThemeSelected = onLightThemeSelected,
                    themeMode = themeMode,
                    onThemeModeChanged = onThemeModeChanged,
                )
                Spacer(modifier = Modifier.height(16.dp))
                FontSelectorSection(currentFont = currentFont, onFontSelected = onFontSelected)
            }
            SettingsCategory.Terminal -> {
                when (selectedTerminalPage) {
                    TerminalSettingsPage.Display ->
                        TerminalDisplaySettingsPage(
                            currentTerminalFontSize = currentTerminalFontSize,
                            onTerminalFontSizeChanged = onTerminalFontSizeChanged,
                            keepScreenAwake = keepScreenAwake,
                            onKeepScreenAwakeChanged = onKeepScreenAwakeChanged,
                            hideStatusBar = hideStatusBar,
                            onHideStatusBarChanged = onHideStatusBarChanged,
                            hideNavigationBar = hideNavigationBar,
                            onHideNavigationBarChanged = onHideNavigationBarChanged,
                            disableAutocorrect = disableAutocorrect,
                            onDisableAutocorrectChanged = onDisableAutocorrectChanged,
                        )
                    TerminalSettingsPage.Tabs ->
                        TerminalTabsSettingsPage(
                            currentTabMode = currentTabMode,
                            onTabModeChanged = onTabModeChanged,
                            tabStripHidden = tabStripHidden,
                            onTabStripHiddenChanged = onTabStripHiddenChanged,
                            currentSessionPickerStyle = currentSessionPickerStyle,
                            onSessionPickerStyleChanged = onSessionPickerStyleChanged,
                            localShellEnabled = localShellEnabled,
                            onLocalShellEnabledChanged = onLocalShellEnabledChanged,
                            autoReconnect = autoReconnect,
                            onAutoReconnectChanged = onAutoReconnectChanged,
                        )
                    TerminalSettingsPage.Keys ->
                        TerminalKeysSettingsPage(
                            currentAccessoryLayoutIds = currentAccessoryLayoutIds,
                            onEditAccessoryLayout = { showAccessoryEditor = true },
                            accessoryBarSingleRow = accessoryBarSingleRow,
                            onAccessoryBarSingleRowChanged = onAccessoryBarSingleRowChanged,
                            accessoryBarOnlyWithKeyboard = accessoryBarOnlyWithKeyboard,
                            onAccessoryBarOnlyWithKeyboardChanged =
                                onAccessoryBarOnlyWithKeyboardChanged,
                            hideAccessoryBar = hideAccessoryBar,
                            onHideAccessoryBarChanged = onHideAccessoryBarChanged,
                            accessoryOneShotModifiers = accessoryOneShotModifiers,
                            onAccessoryOneShotModifiersChanged = onAccessoryOneShotModifiersChanged,
                            currentTerminalCustomKeyGroups = currentTerminalCustomKeyGroups,
                            onEditCustomActions = { showCustomActionEditor = true },
                            showCustomActionsFab = showCustomActionsFab,
                            onShowCustomActionsFabChanged = onShowCustomActionsFabChanged,
                            builtinShortcuts = builtinShortcuts,
                            onEditDuduCommands = { showDuduCommandsEditor = true },
                        )
                    TerminalSettingsPage.Floating ->
                        TerminalFloatingSettingsPage(
                            floatingToolboxEnabled = floatingToolboxEnabled,
                            onFloatingToolboxEnabledChanged = onFloatingToolboxEnabledChanged,
                            floatingControlsMode = floatingControlsMode,
                            onFloatingControlsModeChanged = onFloatingControlsModeChanged,
                        )
                    TerminalSettingsPage.Clipboard ->
                        TerminalClipboardSettingsPage(
                            remoteClipboardWriteEnabled = remoteClipboardWriteEnabled,
                            onRemoteClipboardWriteEnabledChanged =
                                onRemoteClipboardWriteEnabledChanged,
                            clipboardHistoryEnabled = clipboardHistoryEnabled,
                            onClipboardHistoryEnabledChanged = onClipboardHistoryEnabledChanged,
                        )
                }
            }
            SettingsCategory.Keys -> KeysContent(vm = keysViewModel)
            SettingsCategory.Network -> TailnetSettingsSection()
            SettingsCategory.Security -> {
                SettingsGroup(title = stringResource(R.string.settings_security_header)) {
                    SettingsSwitchRow(
                        title = stringResource(R.string.settings_lock_app_on_open),
                        checked = appLockEnabled,
                        onCheckedChange = onAppLockEnabledChanged,
                    )
                    SettingsSwitchRow(
                        title = stringResource(R.string.settings_verify_before_connect),
                        description = stringResource(R.string.settings_verify_before_connect_hint),
                        checked = requireAuthOnConnect,
                        onCheckedChange = onRequireAuthOnConnectChanged,
                    )
                    SettingsSwitchRow(
                        title = stringResource(R.string.settings_hide_screen_contents),
                        description = stringResource(R.string.settings_hide_screen_contents_hint),
                        checked = hideScreenContents,
                        onCheckedChange = onHideScreenContentsChanged,
                    )
                }
                SettingsGroup(title = stringResource(R.string.settings_backup_header)) {
                    SettingsActionRow(
                        title = stringResource(R.string.settings_backup_title),
                        description = stringResource(R.string.settings_backup_hint),
                        actionLabel = stringResource(R.string.action_manage),
                        onAction = { showBackupSheet = true },
                    )
                }
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .imePadding(),
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            if (maxWidth >= SettingsWideLayoutBreakpoint) {
                Row(modifier = Modifier.fillMaxSize()) {
                    SettingsSidebar(
                        selectedCategory = selectedCategory,
                        selectedTerminalPage = selectedTerminalPage,
                        onSelectCategory = { selectedCategory = it },
                        onSelectTerminalPage = { page ->
                            selectedCategory = SettingsCategory.Terminal
                            selectedTerminalPage = page
                        },
                        onBack = onBack,
                        modifier = Modifier
                            .width(228.dp)
                            .fillMaxHeight()
                            .background(colors.surfaceVariant),
                    )
                    Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                        val pageTitle =
                            if (selectedCategory == SettingsCategory.Terminal) {
                                "${stringResource(selectedCategory.labelRes)} / " +
                                    stringResource(selectedTerminalPage.labelRes)
                            } else {
                                stringResource(selectedCategory.labelRes)
                            }
                        DuduText(
                            text = pageTitle,
                            style = typography.headline,
                            modifier = Modifier.padding(
                                start = 28.dp,
                                end = 28.dp,
                                top = 20.dp,
                                bottom = 8.dp,
                            ),
                        )
                        SettingsPageList(
                            pageKey =
                                if (selectedCategory == SettingsCategory.Terminal) {
                                    "${selectedCategory.name}:${selectedTerminalPage.name}"
                                } else {
                                    selectedCategory.name
                                },
                            horizontalPadding = 28.dp,
                            modifier = Modifier.weight(1f),
                            content = pageContent,
                        )
                    }
                }
            } else {
                Column(modifier = Modifier.fillMaxSize()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        DuduText(stringResource(R.string.settings_title), style = typography.headline)
                        SettingsCloseButton(onBack)
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        SettingsCategory.entries.forEach { category ->
                            SettingsPhoneChip(
                                label = stringResource(category.labelRes),
                                selected = category == selectedCategory,
                                onClick = { selectedCategory = category },
                            )
                        }
                    }
                    if (selectedCategory == SettingsCategory.Terminal) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(start = 16.dp, end = 16.dp, top = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            TerminalSettingsPage.entries.forEach { page ->
                                SettingsPhoneChip(
                                    label = stringResource(page.labelRes),
                                    selected = page == selectedTerminalPage,
                                    onClick = { selectedTerminalPage = page },
                                    secondary = true,
                                )
                            }
                        }
                    }
                    SettingsPageList(
                        pageKey =
                            if (selectedCategory == SettingsCategory.Terminal) {
                                "${selectedCategory.name}:${selectedTerminalPage.name}"
                            } else {
                                selectedCategory.name
                            },
                        horizontalPadding = 16.dp,
                        modifier = Modifier.weight(1f),
                        content = pageContent,
                    )
                }
            }
        }
    }

    AccessoryLayoutEditorSheet(
        visible = showAccessoryEditor,
        selectedIds = currentAccessoryLayoutIds,
        onSave = {
            onAccessoryLayoutChanged(it)
            showAccessoryEditor = false
        },
        onDismiss = { showAccessoryEditor = false },
    )

    TerminalCustomActionsEditorSheet(
        visible = showCustomActionEditor,
        initialGroups = currentTerminalCustomKeyGroups,
        onSave = onTerminalCustomActionsChanged,
        onDismiss = { showCustomActionEditor = false },
    )

    DuduCommandsEditorSheet(
        visible = showDuduCommandsEditor,
        builtinShortcuts = builtinShortcuts,
        onSave = {
            onBuiltinShortcutsChanged(it)
            showDuduCommandsEditor = false
        },
        onDismiss = { showDuduCommandsEditor = false },
    )

    if (backupViewModel != null) {
        SshBackupSheet(
            visible = showBackupSheet,
            viewModel = backupViewModel,
            onDismiss = { showBackupSheet = false },
        )
    }
}

@Composable
private fun SettingsPageList(
    pageKey: String,
    horizontalPadding: androidx.compose.ui.unit.Dp,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val contentState = key(pageKey) { rememberLazyListState() }
    LazyColumn(
        modifier = modifier.fillMaxWidth(),
        state = contentState,
        contentPadding = PaddingValues(
            start = horizontalPadding,
            end = horizontalPadding,
            top = 12.dp,
            bottom = 24.dp,
        ),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        item {
            Column(
                modifier = Modifier.fillMaxWidth().widthIn(max = SettingsContentMaxWidth),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                content()
            }
        }
    }
}

@Composable
private fun SettingsSidebar(
    selectedCategory: SettingsCategory,
    selectedTerminalPage: TerminalSettingsPage,
    onSelectCategory: (SettingsCategory) -> Unit,
    onSelectTerminalPage: (TerminalSettingsPage) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = DuduColors.current
    val typography = DuduTypography.current
    Column(modifier = modifier.padding(horizontal = 12.dp, vertical = 14.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            DuduText(stringResource(R.string.settings_title), style = typography.headline)
            SettingsCloseButton(onBack)
        }
        Spacer(modifier = Modifier.height(16.dp))
        Column(
            modifier = Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            SettingsCategory.entries.forEach { category ->
                SettingsSidebarItem(
                    label = stringResource(category.labelRes),
                    selected = category == selectedCategory,
                    onClick = { onSelectCategory(category) },
                )
                if (category == SettingsCategory.Terminal) {
                    TerminalSettingsPage.entries.forEach { page ->
                        SettingsSidebarItem(
                            label = stringResource(page.labelRes),
                            selected =
                                selectedCategory == SettingsCategory.Terminal &&
                                    selectedTerminalPage == page,
                            onClick = { onSelectTerminalPage(page) },
                            subItem = true,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsSidebarItem(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    subItem: Boolean = false,
) {
    val colors = DuduColors.current
    val typography = DuduTypography.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(DuduShapes.small)
            .background(if (selected) colors.accent.copy(alpha = 0.16f) else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(
                start = if (subItem) 22.dp else 12.dp,
                end = 10.dp,
                top = if (subItem) 7.dp else 10.dp,
                bottom = if (subItem) 7.dp else 10.dp,
            ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        DuduText(
            text = label,
            style = if (subItem) typography.bodySmall else typography.label,
            color =
                when {
                    selected -> colors.accent
                    subItem -> colors.textSecondary
                    else -> colors.textPrimary
                },
            maxLines = 1,
        )
    }
}

@Composable
private fun SettingsPhoneChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    secondary: Boolean = false,
) {
    val colors = DuduColors.current
    val typography = DuduTypography.current
    DuduButton(
        onClick = onClick,
        variant = DuduButtonVariant.Ghost,
        backgroundColor = if (selected) colors.accent.copy(alpha = 0.16f) else null,
        contentPadding = PaddingValues(
            horizontal = if (secondary) 10.dp else 12.dp,
            vertical = if (secondary) 6.dp else 8.dp,
        ),
    ) {
        DuduText(
            text = label,
            style = if (secondary) typography.labelSmall else typography.label,
            color = if (selected) colors.accent else colors.textSecondary,
            maxLines = 1,
        )
    }
}

@Composable
private fun SettingsCloseButton(onBack: () -> Unit) {
    val colors = DuduColors.current
    val typography = DuduTypography.current
    DuduButton(
        onClick = onBack,
        variant = DuduButtonVariant.Ghost,
        bracketed = true,
        borderColor = colors.textMuted,
        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
    ) {
        DuduText("x", style = typography.label, color = colors.textMuted)
    }
}
