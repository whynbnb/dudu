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
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.ui.unit.sp
import me.whynbnb.dudu.R
import me.whynbnb.dudu.ui.components.DuduButton
import me.whynbnb.dudu.ui.components.DuduButtonVariant
import me.whynbnb.dudu.ui.components.DuduIcon
import me.whynbnb.dudu.ui.components.DuduIconButton
import me.whynbnb.dudu.ui.components.DuduSegmentedControl
import me.whynbnb.dudu.ui.components.DuduText
import me.whynbnb.dudu.ui.components.DuduTextField
import me.whynbnb.dudu.ui.screens.Guide.GuideCatalog
import me.whynbnb.dudu.ui.screens.Keys.KeysContent
import me.whynbnb.dudu.ui.screens.Keys.KeysViewModel
import me.whynbnb.dudu.ui.screens.SessionBrowser.SessionPickerStyle
import me.whynbnb.dudu.ui.screens.Terminal.TerminalTabMode
import me.whynbnb.dudu.ui.screens.Terminal.TerminalTabPlacement
import me.whynbnb.dudu.ui.screens.Terminal.TerminalToolboxMode
import me.whynbnb.dudu.ui.screens.Terminal.TerminalToolboxStore
import me.whynbnb.dudu.ui.terminal.BuiltinShortcutStore
import me.whynbnb.dudu.ui.terminal.TerminalAccessoryLayoutStore
import me.whynbnb.dudu.ui.terminal.TerminalCustomActionStore
import me.whynbnb.dudu.ui.terminal.TerminalCustomKeyGroup
import me.whynbnb.dudu.ui.theme.DuduColors
import me.whynbnb.dudu.ui.theme.DuduLayout
import me.whynbnb.dudu.ui.theme.DuduShapes
import me.whynbnb.dudu.ui.theme.DuduTypography
import me.whynbnb.dudu.ui.theme.ThemeMode

enum class SettingsCategory(@StringRes val labelRes: Int) {
    Appearance(R.string.settings_category_appearance),
    Terminal(R.string.settings_category_terminal),
    Keys(R.string.settings_category_keys),
    Network(R.string.settings_category_network),
    Security(R.string.settings_category_security),
    Help(R.string.settings_category_help),
    About(R.string.settings_category_about),
}

private val SettingsWideLayoutBreakpoint = DuduLayout.SettingsWideBreakpoint
private val SettingsContentMaxWidth = DuduLayout.ContentMaxWidth

@Composable
fun SettingsScreen(
    currentTheme: String,
    currentFont: String,
    appLockEnabled: Boolean,
    appLockDelaySeconds: Int = 0,
    onAppLockDelaySecondsChanged: (Int) -> Unit = {},
    requireAuthOnConnect: Boolean,
    localShellEnabled: Boolean,
    keepScreenAwake: Boolean,
    hideStatusBar: Boolean,
    hideNavigationBar: Boolean,
    hideScreenContents: Boolean,
    disableAutocorrect: Boolean,
    remoteClipboardWriteEnabled: Boolean,
    clipboardHistoryEnabled: Boolean = true,
    clipboardAutoClearSeconds: Int = 0,
    onClipboardAutoClearSecondsChanged: (Int) -> Unit = {},
    autoReconnect: Boolean = false,
    restoreTabsEnabled: Boolean = true,
    onRestoreTabsEnabledChanged: (Boolean) -> Unit = {},
    diagnosticLoggingEnabled: Boolean = false,
    onDiagnosticLoggingEnabledChanged: (Boolean) -> Unit = {},
    settingsAdvancedVisible: Boolean = false,
    onSettingsAdvancedVisibleChanged: (Boolean) -> Unit = {},
    ipv4Only: Boolean = false,
    onIpv4OnlyChanged: (Boolean) -> Unit = {},
    reconnectMaxAttempts: Int = 8,
    onReconnectMaxAttemptsChanged: (Int) -> Unit = {},
    sshKeepaliveSeconds: Int = 30,
    onSshKeepaliveSecondsChanged: (Int) -> Unit = {},
    currentAccessoryLayoutIds: List<String>,
    accessoryBarSingleRow: Boolean,
    accessoryBarOnlyWithKeyboard: Boolean,
    hideAccessoryBar: Boolean,
    floatingToolboxEnabled: Boolean = true,
    floatingControlsMode: Boolean = true,
    toolboxMode: TerminalToolboxMode = TerminalToolboxMode.Floating,
    toolboxOrder: List<String> = TerminalToolboxStore.defaultOrder,
    toolboxHiddenIds: Set<String> = emptySet(),
    tabStripHidden: Boolean = false,
    accessoryOneShotModifiers: Boolean,
    currentTerminalCustomKeyGroups: List<TerminalCustomKeyGroup>,
    showCustomActionsFab: Boolean,
    onShowCustomActionsFabChanged: (Boolean) -> Unit,
    builtinShortcuts: Map<String, String> = emptyMap(),
    onBuiltinShortcutsChanged: (Map<String, String>) -> Unit = {},
    commandSnippets: List<me.whynbnb.dudu.ui.terminal.CommandSnippet> = emptyList(),
    onCommandSnippetsChanged: (List<me.whynbnb.dudu.ui.terminal.CommandSnippet>) -> Unit = {},
    currentTabMode: TerminalTabMode = TerminalTabMode.Strip,
    onTabModeChanged: (TerminalTabMode) -> Unit = {},
    currentTabPlacement: TerminalTabPlacement = TerminalTabPlacement.Top,
    onTabPlacementChanged: (TerminalTabPlacement) -> Unit = {},
    currentSessionPickerStyle: SessionPickerStyle = SessionPickerStyle.Panel,
    onSessionPickerStyleChanged: (SessionPickerStyle) -> Unit = {},
    themeMode: ThemeMode,
    lightThemeName: String,
    onThemeSelected: (String) -> Unit,
    onThemeModeChanged: (ThemeMode) -> Unit,
    onLightThemeSelected: (String) -> Unit,
    currentLanguage: String = "system",
    onLanguageSelected: (String) -> Unit = {},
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
    onToolboxModeChanged: (TerminalToolboxMode) -> Unit = {},
    onToolboxOrderChanged: (List<String>) -> Unit = {},
    onToolboxItemHiddenChanged: (String, Boolean) -> Unit = { _, _ -> },
    onResetToolboxCustomization: () -> Unit = {},
    onTabStripHiddenChanged: (Boolean) -> Unit = {},
    onAccessoryOneShotModifiersChanged: (Boolean) -> Unit,
    currentTerminalFontSize: Float = 14f,
    onTerminalFontSizeChanged: (Float) -> Unit = {},
    currentTerminalScrollbackLines: Int = 1000,
    onTerminalScrollbackLinesChanged: (Int) -> Unit = {},
    bellVibrateEnabled: Boolean = true,
    onBellVibrateEnabledChanged: (Boolean) -> Unit = {},
    bellSoundEnabled: Boolean = false,
    onBellSoundEnabledChanged: (Boolean) -> Unit = {},
    onTerminalCustomActionsChanged: (List<TerminalCustomKeyGroup>) -> Unit,
    backupViewModel: SettingsBackupViewModel? = null,
    keysViewModel: KeysViewModel,
    onOpenGuide: (String?) -> Unit = {},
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
    var showSnippetsEditor by remember { mutableStateOf(false) }
    var showBackupSheet by remember { mutableStateOf(false) }
    var showKnownHosts by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    val trimmedSearch = searchQuery.trim()
    val searchEntries = settingsSearchEntries()
    val searchResults =
        if (trimmedSearch.isEmpty()) {
            emptyList()
        } else {
            searchEntries.filter { entry ->
                entry.title.contains(trimmedSearch, ignoreCase = true) ||
                    entry.description?.contains(trimmedSearch, ignoreCase = true) == true ||
                    entry.scope.contains(trimmedSearch, ignoreCase = true)
            }
        }

    BackHandler(enabled = true) {
        when {
            searchQuery.isNotEmpty() -> searchQuery = ""
            showBackupSheet -> {
                backupViewModel?.dismissSheet()
                showBackupSheet = false
            }
            showCustomActionEditor -> showCustomActionEditor = false
            showDuduCommandsEditor -> showDuduCommandsEditor = false
            showSnippetsEditor -> showSnippetsEditor = false
            showAccessoryEditor -> showAccessoryEditor = false
            else -> onBack()
        }
    }

    val pageContent: @Composable () -> Unit = {
        if (trimmedSearch.isNotEmpty()) {
            SettingsSearchResults(
                results = searchResults,
                onSelect = { entry ->
                    selectedCategory = entry.category
                    entry.terminalPage?.let { selectedTerminalPage = it }
                    if (entry.advanced && !settingsAdvancedVisible) {
                        onSettingsAdvancedVisibleChanged(true)
                    }
                    searchQuery = ""
                },
            )
        } else when (selectedCategory) {
            SettingsCategory.Appearance -> {
                AppearanceThemeModeSection(
                    themeMode = themeMode,
                    onThemeModeChanged = onThemeModeChanged,
                )
                LanguageSettingsSection(
                    language = currentLanguage,
                    onLanguageSelected = onLanguageSelected,
                )
            }
            SettingsCategory.Terminal -> {
                when (selectedTerminalPage) {
                    TerminalSettingsPage.Display ->
                        TerminalDisplaySettingsPage(
                            darkThemeName = currentTheme,
                            onDarkThemeSelected = onThemeSelected,
                            lightThemeName = lightThemeName,
                            onLightThemeSelected = onLightThemeSelected,
                            themeMode = themeMode,
                            currentFont = currentFont,
                            onFontSelected = onFontSelected,
                            currentTerminalFontSize = currentTerminalFontSize,
                            onTerminalFontSizeChanged = onTerminalFontSizeChanged,
                            currentTerminalScrollbackLines = currentTerminalScrollbackLines,
                            onTerminalScrollbackLinesChanged = onTerminalScrollbackLinesChanged,
                            bellVibrateEnabled = bellVibrateEnabled,
                            onBellVibrateEnabledChanged = onBellVibrateEnabledChanged,
                            bellSoundEnabled = bellSoundEnabled,
                            onBellSoundEnabledChanged = onBellSoundEnabledChanged,
                            keepScreenAwake = keepScreenAwake,
                            onKeepScreenAwakeChanged = onKeepScreenAwakeChanged,
                            hideStatusBar = hideStatusBar,
                            onHideStatusBarChanged = onHideStatusBarChanged,
                            hideNavigationBar = hideNavigationBar,
                            onHideNavigationBarChanged = onHideNavigationBarChanged,
                            disableAutocorrect = disableAutocorrect,
                            onDisableAutocorrectChanged = onDisableAutocorrectChanged,
                            showAdvanced = settingsAdvancedVisible,
                            onShowAdvancedChange = onSettingsAdvancedVisibleChanged,
                        )
                    TerminalSettingsPage.Tabs ->
                        TerminalTabsSettingsPage(
                            currentTabMode = currentTabMode,
                            onTabModeChanged = onTabModeChanged,
                            currentTabPlacement = currentTabPlacement,
                            onTabPlacementChanged = onTabPlacementChanged,
                            tabStripHidden = tabStripHidden,
                            onTabStripHiddenChanged = onTabStripHiddenChanged,
                            currentSessionPickerStyle = currentSessionPickerStyle,
                            onSessionPickerStyleChanged = onSessionPickerStyleChanged,
                            localShellEnabled = localShellEnabled,
                            onLocalShellEnabledChanged = onLocalShellEnabledChanged,
                            autoReconnect = autoReconnect,
                            onAutoReconnectChanged = onAutoReconnectChanged,
                            restoreTabsEnabled = restoreTabsEnabled,
                            onRestoreTabsEnabledChanged = onRestoreTabsEnabledChanged,
                            showAdvanced = settingsAdvancedVisible,
                            onShowAdvancedChange = onSettingsAdvancedVisibleChanged,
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
                            commandSnippetCount = commandSnippets.size,
                            onEditCommandSnippets = { showSnippetsEditor = true },
                            onResetAccessoryLayout = {
                                onAccessoryLayoutChanged(TerminalAccessoryLayoutStore.defaultLayoutIds())
                            },
                            onResetCustomActions = {
                                onTerminalCustomActionsChanged(
                                    TerminalCustomActionStore.defaultGroups(),
                                )
                            },
                            onResetDuduCommands = {
                                onBuiltinShortcutsChanged(BuiltinShortcutStore.defaults)
                            },
                            onResetCommandSnippets = { onCommandSnippetsChanged(emptyList()) },
                            showAdvanced = settingsAdvancedVisible,
                            onShowAdvancedChange = onSettingsAdvancedVisibleChanged,
                        )
                    TerminalSettingsPage.Floating ->
                        TerminalFloatingSettingsPage(
                            floatingToolboxEnabled = floatingToolboxEnabled,
                            onFloatingToolboxEnabledChanged = onFloatingToolboxEnabledChanged,
                            floatingControlsMode = floatingControlsMode,
                            onFloatingControlsModeChanged = onFloatingControlsModeChanged,
                            toolboxMode = toolboxMode,
                            onToolboxModeChanged = onToolboxModeChanged,
                            toolboxOrder = toolboxOrder,
                            toolboxHiddenIds = toolboxHiddenIds,
                            onToolboxOrderChanged = onToolboxOrderChanged,
                            onToolboxItemHiddenChanged = onToolboxItemHiddenChanged,
                            onResetToolboxCustomization = onResetToolboxCustomization,
                            showAdvanced = settingsAdvancedVisible,
                            onShowAdvancedChange = onSettingsAdvancedVisibleChanged,
                        )
                    TerminalSettingsPage.Clipboard ->
                        TerminalClipboardSettingsPage(
                            remoteClipboardWriteEnabled = remoteClipboardWriteEnabled,
                            onRemoteClipboardWriteEnabledChanged =
                                onRemoteClipboardWriteEnabledChanged,
                            clipboardHistoryEnabled = clipboardHistoryEnabled,
                            onClipboardHistoryEnabledChanged = onClipboardHistoryEnabledChanged,
                            clipboardAutoClearSeconds = clipboardAutoClearSeconds,
                            onClipboardAutoClearSecondsChanged = onClipboardAutoClearSecondsChanged,
                            showAdvanced = settingsAdvancedVisible,
                            onShowAdvancedChange = onSettingsAdvancedVisibleChanged,
                        )
                }
            }
            SettingsCategory.Keys -> KeysContent(vm = keysViewModel)
            SettingsCategory.Network -> {
                ConnectionTuningSection(
                    ipv4Only = ipv4Only,
                    onIpv4OnlyChanged = onIpv4OnlyChanged,
                    reconnectAttempts = reconnectMaxAttempts,
                    onReconnectAttemptsChanged = onReconnectMaxAttemptsChanged,
                    keepaliveSeconds = sshKeepaliveSeconds,
                    onKeepaliveSecondsChanged = onSshKeepaliveSecondsChanged,
                )
                SettingsAdvancedArea(
                    showAdvanced = settingsAdvancedVisible,
                    onShowAdvancedChange = onSettingsAdvancedVisibleChanged,
                ) {
                    TailnetSettingsSection()
                    SshConfigImportSection()
                    DiagnosticsSection(
                        enabled = diagnosticLoggingEnabled,
                        onEnabledChanged = onDiagnosticLoggingEnabledChanged,
                    )
                }
            }
            SettingsCategory.Help -> {
                SettingsGroup(
                    title = stringResource(R.string.guide_settings_header),
                ) {
                    SettingsActionRow(
                        title = stringResource(R.string.guide_settings_open_title),
                        description = stringResource(R.string.guide_settings_open_hint),
                        actionLabel = stringResource(R.string.action_open),
                        onAction = { onOpenGuide(null) },
                    )
                }
                SettingsGroup(title = stringResource(R.string.guide_settings_quick_header)) {
                    GuideCatalog.popularTopicIds.mapNotNull(GuideCatalog::topicById).forEach { topic ->
                        SettingsActionRow(
                            title = stringResource(topic.titleRes),
                            description = stringResource(topic.summaryRes),
                            actionLabel = stringResource(R.string.action_open),
                            onAction = { onOpenGuide(topic.id) },
                        )
                    }
                }
            }
            SettingsCategory.About -> {
                AboutSettingsPage()
            }
            SettingsCategory.Security -> {
                SettingsGroup(title = stringResource(R.string.settings_app_protection_header)) {
                    SettingsSwitchRow(
                        title = stringResource(R.string.settings_lock_app_on_open),
                        checked = appLockEnabled,
                        onCheckedChange = onAppLockEnabledChanged,
                        onReset = if (appLockEnabled) {
                            { onAppLockEnabledChanged(false) }
                        } else {
                            null
                        },
                    )
                    val lockDelayOptions =
                        remember { listOf(0, 15, 30, 60, 300) }
                    val lockDelayLabels =
                        mapOf(
                            0 to stringResource(R.string.settings_delay_immediate),
                            15 to "15s",
                            30 to "30s",
                            60 to "1m",
                            300 to "5m",
                        )
                    SettingsCustomRow(
                        title = stringResource(R.string.settings_app_lock_delay),
                        description = stringResource(R.string.settings_app_lock_delay_hint),
                        onReset =
                            if (appLockDelaySeconds != 0) {
                                { onAppLockDelaySecondsChanged(0) }
                            } else {
                                null
                            },
                    ) {
                        DuduSegmentedControl(
                            options = lockDelayOptions,
                            labels = lockDelayLabels,
                            selected =
                                lockDelayOptions.minByOrNull {
                                    kotlin.math.abs(it - appLockDelaySeconds)
                                } ?: 0,
                            onSelect = onAppLockDelaySecondsChanged,
                        )
                    }
                    SettingsSwitchRow(
                        title = stringResource(R.string.settings_verify_before_connect),
                        description = stringResource(R.string.settings_verify_before_connect_hint),
                        checked = requireAuthOnConnect,
                        onCheckedChange = onRequireAuthOnConnectChanged,
                        onReset = if (requireAuthOnConnect) {
                            { onRequireAuthOnConnectChanged(false) }
                        } else {
                            null
                        },
                    )
                    SettingsSwitchRow(
                        title = stringResource(R.string.settings_hide_screen_contents),
                        description = stringResource(R.string.settings_hide_screen_contents_hint),
                        checked = hideScreenContents,
                        onCheckedChange = onHideScreenContentsChanged,
                        onReset = if (hideScreenContents) {
                            { onHideScreenContentsChanged(false) }
                        } else {
                            null
                        },
                    )
                }
                SettingsAdvancedArea(
                    showAdvanced = settingsAdvancedVisible,
                    onShowAdvancedChange = onSettingsAdvancedVisibleChanged,
                ) {
                    SettingsGroup(
                        title = stringResource(R.string.settings_known_hosts_title),
                        badge = stringResource(R.string.settings_advanced_badge),
                    ) {
                        SettingsActionRow(
                            title = stringResource(R.string.settings_known_hosts_title),
                            description = stringResource(R.string.settings_known_hosts_hint),
                            actionLabel = stringResource(R.string.action_manage),
                            onAction = { showKnownHosts = true },
                        )
                    }
                    SettingsGroup(
                        title = stringResource(R.string.settings_backup_header),
                        badge = stringResource(R.string.settings_advanced_badge),
                    ) {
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
                            .width(212.dp)
                            .fillMaxHeight()
                            .background(colors.surface),
                    )
                    Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                        val pageTitle =
                            if (trimmedSearch.isNotEmpty()) {
                                stringResource(R.string.settings_search_results_title)
                            } else if (selectedCategory == SettingsCategory.Terminal) {
                                "${stringResource(selectedCategory.labelRes)} / " +
                                    stringResource(selectedTerminalPage.labelRes)
                            } else {
                                stringResource(selectedCategory.labelRes)
                            }
                        Box(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp),
                            contentAlignment = Alignment.TopCenter,
                        ) {
                            Column(
                                modifier =
                                    Modifier
                                        .widthIn(max = SettingsContentMaxWidth)
                                        .fillMaxWidth(),
                            ) {
                                DuduText(
                                    text = pageTitle,
                                    style = typography.headline,
                                    modifier = Modifier.padding(top = 14.dp, bottom = 4.dp),
                                )
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(bottom = 6.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    SettingsSearchBar(
                                        query = searchQuery,
                                        onQueryChange = { searchQuery = it },
                                        modifier = Modifier.weight(1f),
                                    )
                                    SettingsAdvancedToggle(
                                        visible = settingsAdvancedVisible,
                                        onToggle = onSettingsAdvancedVisibleChanged,
                                    )
                                }
                            }
                        }
                        SettingsPageList(
                            pageKey =
                                if (trimmedSearch.isNotEmpty()) {
                                    "search"
                                } else if (selectedCategory == SettingsCategory.Terminal) {
                                    "${selectedCategory.name}:${selectedTerminalPage.name}"
                                } else {
                                    selectedCategory.name
                                },
                            horizontalPadding = 24.dp,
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
                            .heightIn(min = 56.dp)
                            .padding(end = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        DuduIconButton(
                            icon = DuduIcon.Back,
                            contentDescription = stringResource(R.string.action_back),
                            onClick = onBack,
                        )
                        DuduText(
                            stringResource(R.string.settings_title),
                            style = typography.headline,
                            modifier = Modifier.padding(start = 2.dp),
                        )
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        SettingsSearchBar(
                            query = searchQuery,
                            onQueryChange = { searchQuery = it },
                            modifier = Modifier.weight(1f),
                        )
                        SettingsAdvancedToggle(
                            visible = settingsAdvancedVisible,
                            onToggle = onSettingsAdvancedVisibleChanged,
                        )
                    }
                    if (trimmedSearch.isEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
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
                                    .padding(start = 12.dp, end = 12.dp, top = 6.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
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
                    }
                    SettingsPageList(
                        pageKey =
                            if (trimmedSearch.isNotEmpty()) {
                                "search"
                            } else if (selectedCategory == SettingsCategory.Terminal) {
                                "${selectedCategory.name}:${selectedTerminalPage.name}"
                            } else {
                                selectedCategory.name
                            },
                        horizontalPadding = 12.dp,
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

    if (showSnippetsEditor) {
        CommandSnippetsEditorDialog(
            initialSnippets = commandSnippets,
            onSave = onCommandSnippetsChanged,
            onDismiss = { showSnippetsEditor = false },
        )
    }

    KnownHostsDialog(
        visible = showKnownHosts,
        onDismiss = { showKnownHosts = false },
    )

    if (backupViewModel != null) {
        SshBackupSheet(
            visible = showBackupSheet,
            viewModel = backupViewModel,
            onDismiss = { showBackupSheet = false },
        )
    }
}

private data class SettingsSearchEntry(
    val title: String,
    val description: String?,
    val category: SettingsCategory,
    val terminalPage: TerminalSettingsPage? = null,
    val scope: String,
    val advanced: Boolean = false,
)

@Composable
private fun settingsSearchEntries(): List<SettingsSearchEntry> {
    @Composable
    fun entry(
        @StringRes titleRes: Int,
        @StringRes descriptionRes: Int?,
        category: SettingsCategory,
        page: TerminalSettingsPage? = null,
        advanced: Boolean = false,
    ): SettingsSearchEntry {
        val scope =
            buildString {
                append(stringResource(category.labelRes))
                page?.let {
                    append(" / ")
                    append(stringResource(it.labelRes))
                }
            }
        return SettingsSearchEntry(
            title = stringResource(titleRes),
            description = descriptionRes?.let { stringResource(it) },
            category = category,
            terminalPage = page,
            scope = scope,
            advanced = advanced,
        )
    }

    return listOf(
        entry(R.string.settings_app_theme_header, null, SettingsCategory.Appearance),
        entry(R.string.settings_language_header, null, SettingsCategory.Appearance),
        entry(R.string.settings_terminal_theme_header, null, SettingsCategory.Terminal, TerminalSettingsPage.Display),
        entry(R.string.settings_font_header, null, SettingsCategory.Terminal, TerminalSettingsPage.Display),
        entry(R.string.settings_font_size, null, SettingsCategory.Terminal, TerminalSettingsPage.Display),
        entry(R.string.settings_scrollback, R.string.settings_scrollback_hint, SettingsCategory.Terminal, TerminalSettingsPage.Display),
        entry(R.string.settings_bell_vibrate, R.string.settings_bell_vibrate_hint, SettingsCategory.Terminal, TerminalSettingsPage.Display),
        entry(R.string.settings_bell_sound, R.string.settings_bell_sound_hint, SettingsCategory.Terminal, TerminalSettingsPage.Display),
        entry(R.string.settings_keep_screen_awake, R.string.settings_keep_screen_awake_hint, SettingsCategory.Terminal, TerminalSettingsPage.Display),
        entry(R.string.settings_hide_status_bar, R.string.settings_hide_status_bar_hint, SettingsCategory.Terminal, TerminalSettingsPage.Display, advanced = true),
        entry(R.string.settings_hide_navigation_bar, R.string.settings_hide_navigation_bar_hint, SettingsCategory.Terminal, TerminalSettingsPage.Display, advanced = true),
        entry(R.string.settings_disable_autocorrect, R.string.settings_disable_autocorrect_hint, SettingsCategory.Terminal, TerminalSettingsPage.Display),
        entry(R.string.settings_tab_interface, null, SettingsCategory.Terminal, TerminalSettingsPage.Tabs),
        entry(R.string.settings_tab_position, null, SettingsCategory.Terminal, TerminalSettingsPage.Tabs),
        entry(R.string.settings_hide_tab_strip, R.string.settings_hide_tab_strip_hint, SettingsCategory.Terminal, TerminalSettingsPage.Tabs),
        entry(R.string.settings_session_picker, R.string.settings_session_picker_hint, SettingsCategory.Terminal, TerminalSettingsPage.Tabs),
        entry(R.string.settings_enable_local_shell, R.string.settings_enable_local_shell_hint, SettingsCategory.Terminal, TerminalSettingsPage.Tabs),
        entry(R.string.settings_auto_reconnect, R.string.settings_auto_reconnect_hint, SettingsCategory.Terminal, TerminalSettingsPage.Tabs),
        entry(R.string.settings_restore_tabs, R.string.settings_restore_tabs_hint, SettingsCategory.Terminal, TerminalSettingsPage.Tabs),
        entry(R.string.settings_accessory_keys, R.string.settings_choose_keys_hint_short, SettingsCategory.Terminal, TerminalSettingsPage.Keys),
        entry(R.string.settings_single_row_bar, R.string.settings_single_row_bar_hint, SettingsCategory.Terminal, TerminalSettingsPage.Keys),
        entry(R.string.settings_bar_only_with_keyboard, R.string.settings_bar_only_with_keyboard_hint, SettingsCategory.Terminal, TerminalSettingsPage.Keys),
        entry(R.string.settings_hide_accessory_bar, R.string.settings_hide_accessory_bar_hint, SettingsCategory.Terminal, TerminalSettingsPage.Keys),
        entry(R.string.settings_one_shot_modifiers, R.string.settings_one_shot_modifiers_hint, SettingsCategory.Terminal, TerminalSettingsPage.Keys),
        entry(R.string.settings_custom_actions, null, SettingsCategory.Terminal, TerminalSettingsPage.Keys, advanced = true),
        entry(R.string.settings_show_actions_button, R.string.settings_show_actions_button_hint, SettingsCategory.Terminal, TerminalSettingsPage.Keys, advanced = true),
        entry(R.string.settings_dudu_commands, null, SettingsCategory.Terminal, TerminalSettingsPage.Keys),
        entry(R.string.settings_command_snippets_title, R.string.settings_command_snippets_hint, SettingsCategory.Terminal, TerminalSettingsPage.Keys, advanced = true),
        entry(R.string.settings_shortcut_bindings, null, SettingsCategory.Terminal, TerminalSettingsPage.Keys, advanced = true),
        entry(R.string.settings_floating_toolbox, R.string.settings_floating_toolbox_hint, SettingsCategory.Terminal, TerminalSettingsPage.Floating),
        entry(R.string.settings_toolbox_style, R.string.settings_toolbox_style_hint, SettingsCategory.Terminal, TerminalSettingsPage.Floating),
        entry(R.string.settings_floating_controls_mode, R.string.settings_floating_controls_mode_hint, SettingsCategory.Terminal, TerminalSettingsPage.Floating),
        entry(R.string.settings_toolbox_items, R.string.settings_toolbox_items_hint, SettingsCategory.Terminal, TerminalSettingsPage.Floating, advanced = true),
        entry(R.string.settings_allow_remote_clipboard, R.string.settings_allow_remote_clipboard_hint, SettingsCategory.Terminal, TerminalSettingsPage.Clipboard, advanced = true),
        entry(R.string.settings_clipboard_history, R.string.settings_clipboard_history_hint, SettingsCategory.Terminal, TerminalSettingsPage.Clipboard),
        entry(R.string.settings_clipboard_auto_clear, R.string.settings_clipboard_auto_clear_hint, SettingsCategory.Terminal, TerminalSettingsPage.Clipboard),
        entry(R.string.settings_category_keys, null, SettingsCategory.Keys),
        entry(R.string.settings_ipv4_only, R.string.settings_ipv4_only_hint, SettingsCategory.Network),
        entry(R.string.settings_reconnect_attempts, R.string.settings_reconnect_attempts_hint, SettingsCategory.Network),
        entry(R.string.settings_ssh_keepalive, R.string.settings_ssh_keepalive_hint, SettingsCategory.Network),
        entry(R.string.settings_import_ssh_config_title, R.string.settings_import_ssh_config_hint, SettingsCategory.Network, advanced = true),
        entry(R.string.settings_tailnet_header, null, SettingsCategory.Network, advanced = true),
        entry(R.string.settings_diagnostic_logging, R.string.settings_diagnostic_logging_hint, SettingsCategory.Network, advanced = true),
        entry(R.string.settings_lock_app_on_open, null, SettingsCategory.Security),
        entry(R.string.settings_app_lock_delay, R.string.settings_app_lock_delay_hint, SettingsCategory.Security),
        entry(R.string.settings_verify_before_connect, R.string.settings_verify_before_connect_hint, SettingsCategory.Security),
        entry(R.string.settings_hide_screen_contents, R.string.settings_hide_screen_contents_hint, SettingsCategory.Security),
        entry(R.string.settings_known_hosts_title, R.string.settings_known_hosts_hint, SettingsCategory.Security, advanced = true),
        entry(R.string.settings_backup_title, R.string.settings_backup_hint, SettingsCategory.Security, advanced = true),
        entry(R.string.guide_settings_open_title, R.string.guide_settings_open_hint, SettingsCategory.Help),
        entry(R.string.settings_category_about, R.string.about_description, SettingsCategory.About),
        entry(R.string.about_github_title, R.string.about_github_hint, SettingsCategory.About),
        entry(R.string.about_license_title, R.string.about_license_hint, SettingsCategory.About),
    )
}

@Composable
private fun SettingsAdvancedToggle(
    visible: Boolean,
    onToggle: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = DuduColors.current
    val typography = DuduTypography.current
    DuduButton(
        onClick = { onToggle(!visible) },
        variant = DuduButtonVariant.Ghost,
        backgroundColor =
            if (visible) colors.accent.copy(alpha = 0.16f) else colors.surface,
        selected = visible,
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
        modifier = modifier,
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            DuduIcon(
                icon = DuduIcon.Tune,
                color = if (visible) colors.accent else colors.textSecondary,
                size = 15.dp,
            )
            DuduText(
                text = stringResource(R.string.settings_advanced_title),
                style = typography.labelSmall,
                color = if (visible) colors.accent else colors.textSecondary,
                maxLines = 1,
            )
            DuduText(
                text =
                    stringResource(
                        if (visible) R.string.settings_advanced_on
                        else R.string.settings_advanced_off,
                    ),
                style = typography.labelSmall,
                color = if (visible) colors.accent else colors.textMuted,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun SettingsSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = DuduColors.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(DuduShapes.medium)
            .background(colors.surface)
            .padding(horizontal = 10.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        DuduIcon(
            icon = DuduIcon.Search,
            color = colors.textMuted,
            size = 18.dp,
        )
        DuduTextField(
            value = query,
            onValueChange = onQueryChange,
            label = "",
            placeholder = stringResource(R.string.settings_search_placeholder),
            singleLine = true,
            showLabel = false,
            autoFocus = false,
            modifier = Modifier.weight(1f),
        )
        if (query.isNotEmpty()) {
            DuduIconButton(
                icon = DuduIcon.Close,
                contentDescription = stringResource(R.string.action_cancel),
                onClick = { onQueryChange("") },
                buttonSize = 40.dp,
                iconSize = 18.dp,
            )
        }
    }
}

@Composable
private fun SettingsSearchResults(
    results: List<SettingsSearchEntry>,
    onSelect: (SettingsSearchEntry) -> Unit,
) {
    val colors = DuduColors.current
    val typography = DuduTypography.current
    if (results.isEmpty()) {
        DuduText(
            text = stringResource(R.string.settings_search_empty),
            style = typography.body,
            color = colors.textMuted,
            modifier = Modifier.padding(vertical = 18.dp),
        )
        return
    }
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        results.forEach { entry ->
            me.whynbnb.dudu.ui.components.DuduCard(
                modifier = Modifier.fillMaxWidth().clickable { onSelect(entry) },
                background = colors.surface,
                border = colors.border.copy(alpha = 0.35f),
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    DuduText(
                        text = entry.title,
                        style = typography.body,
                        color = colors.textPrimary,
                    )
                    if (entry.description != null) {
                        DuduText(
                            text = entry.description,
                            style = typography.bodySmall,
                            color = colors.textSecondary,
                            maxLines = 2,
                        )
                    }
                    DuduText(
                        text = entry.scope,
                        style = typography.labelSmall,
                        color = colors.textMuted,
                    )
                }
            }
        }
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
            top = 8.dp,
            bottom = 20.dp,
        ),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        item {
            Column(
                modifier = Modifier.widthIn(max = SettingsContentMaxWidth).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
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
    Column(modifier = modifier.padding(horizontal = 10.dp, vertical = 10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            DuduIconButton(
                icon = DuduIcon.Back,
                contentDescription = stringResource(R.string.action_back),
                onClick = onBack,
                buttonSize = 40.dp,
                iconSize = 20.dp,
            )
            DuduText(
                stringResource(R.string.settings_title),
                style = typography.title.copy(fontSize = 19.sp),
                modifier = Modifier.padding(start = 2.dp),
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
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
            .heightIn(min = 44.dp)
            .clip(DuduShapes.pill)
            .background(if (selected) colors.accent.copy(alpha = 0.16f) else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(
                start = if (subItem) 24.dp else 12.dp,
                end = 10.dp,
                top = if (subItem) 6.dp else 9.dp,
                bottom = if (subItem) 6.dp else 9.dp,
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
        backgroundColor = if (selected) colors.accent.copy(alpha = 0.16f) else colors.surface,
        selected = selected,
        contentPadding = PaddingValues(
            horizontal = if (secondary) 9.dp else 10.dp,
            vertical = 7.dp,
        ),
    ) {
        DuduText(
            text = label,
            style = typography.labelSmall.copy(fontSize = if (secondary) 11.sp else 12.sp),
            color = if (selected) colors.accent else colors.textSecondary,
            maxLines = 1,
        )
    }
}
