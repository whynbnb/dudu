package me.whynbnb.dudu.data.repository

import android.content.Context
import android.content.SharedPreferences
import me.whynbnb.dudu.model.MultiplexerOpenMode
import me.whynbnb.dudu.service.logging.DiagnosticLog
import me.whynbnb.dudu.service.terminal.TabSessionPersistence
import me.whynbnb.dudu.ui.screens.SessionBrowser.SessionPickerStyle
import me.whynbnb.dudu.ui.screens.Terminal.TerminalTabMode
import me.whynbnb.dudu.ui.screens.Terminal.TerminalTabPlacement
import me.whynbnb.dudu.ui.screens.Terminal.TerminalToolboxMode
import me.whynbnb.dudu.ui.screens.Terminal.TerminalToolboxStore
import me.whynbnb.dudu.ui.terminal.BuiltinShortcutStore
import me.whynbnb.dudu.ui.terminal.TerminalAccessoryLayoutStore
import me.whynbnb.dudu.ui.theme.AppLanguage
import me.whynbnb.dudu.ui.theme.DuduFontOption
import me.whynbnb.dudu.ui.theme.ThemeMode
import me.whynbnb.dudu.ui.terminal.TerminalCustomActionStore
import me.whynbnb.dudu.ui.terminal.CommandSnippet
import me.whynbnb.dudu.ui.terminal.CommandSnippetStore
import me.whynbnb.dudu.ui.terminal.TerminalCustomKeyGroup
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray

class SettingsRepository(context: Context) {

    private val appContext = context.applicationContext

    private val legacyTerminalPrefs: SharedPreferences =
        context.getSharedPreferences(LEGACY_TERMINAL_PREFS, Context.MODE_PRIVATE)

    private val prefs: SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _themeName = MutableStateFlow(prefs.getString(KEY_THEME, DEFAULT_THEME) ?: DEFAULT_THEME)
    val themeName: StateFlow<String> = _themeName.asStateFlow()

    private val _language = MutableStateFlow(
        AppLanguage.fromCode(prefs.getString(KEY_LANGUAGE, DEFAULT_LANGUAGE)).code,
    )
    val language: StateFlow<String> = _language.asStateFlow()

    private val _fontName = MutableStateFlow(
        normalizeFontId(prefs.getString(KEY_FONT, DEFAULT_FONT)),
    )
    val fontName: StateFlow<String> = _fontName.asStateFlow()

    private val _accessoryLayoutIds = MutableStateFlow(loadAccessoryLayoutIds())
    val accessoryLayoutIds: StateFlow<List<String>> = _accessoryLayoutIds.asStateFlow()

    private val _terminalCustomKeyGroups = MutableStateFlow(loadTerminalCustomKeyGroups())
    val terminalCustomKeyGroups: StateFlow<List<TerminalCustomKeyGroup>> = _terminalCustomKeyGroups.asStateFlow()

    private val _commandSnippets = MutableStateFlow(loadCommandSnippets())
    val commandSnippets: StateFlow<List<CommandSnippet>> = _commandSnippets.asStateFlow()

    private val _promptHistory = MutableStateFlow(loadPromptHistory())
    val promptHistory: StateFlow<List<String>> = _promptHistory.asStateFlow()

    private val _showCustomActionsFab = MutableStateFlow(prefs.getBoolean(KEY_SHOW_CUSTOM_ACTIONS_FAB, true))
    val showCustomActionsFab: StateFlow<Boolean> = _showCustomActionsFab.asStateFlow()

    private val _floatingToolboxEnabled =
        MutableStateFlow(prefs.getBoolean(KEY_FLOATING_TOOLBOX_ENABLED, true))
    val floatingToolboxEnabled: StateFlow<Boolean> = _floatingToolboxEnabled.asStateFlow()

    private val _floatingControlsMode =
        MutableStateFlow(prefs.getBoolean(KEY_FLOATING_CONTROLS_MODE, true))
    val floatingControlsMode: StateFlow<Boolean> = _floatingControlsMode.asStateFlow()

    private val _terminalToolboxMode =
        MutableStateFlow(
            parseToolboxMode(prefs.getString(KEY_TOOLBOX_MODE, TerminalToolboxMode.Floating.name)),
        )
    val terminalToolboxMode: StateFlow<TerminalToolboxMode> = _terminalToolboxMode.asStateFlow()

    private val _toolboxOrder =
        MutableStateFlow(TerminalToolboxStore.parseOrder(prefs.getString(KEY_TOOLBOX_ORDER, null)))
    val toolboxOrder: StateFlow<List<String>> = _toolboxOrder.asStateFlow()

    private val _toolboxHiddenIds =
        MutableStateFlow(TerminalToolboxStore.parseHidden(prefs.getString(KEY_TOOLBOX_HIDDEN, null)))
    val toolboxHiddenIds: StateFlow<Set<String>> = _toolboxHiddenIds.asStateFlow()

    private val _tabStripHidden = MutableStateFlow(prefs.getBoolean(KEY_TAB_STRIP_HIDDEN, false))
    val tabStripHidden: StateFlow<Boolean> = _tabStripHidden.asStateFlow()

    private val _floatingToolboxX =
        MutableStateFlow(
            prefs.getFloat(KEY_FLOATING_TOOLBOX_X, DEFAULT_FLOATING_TOOLBOX_X).coerceIn(0f, 1f),
        )
    val floatingToolboxX: StateFlow<Float> = _floatingToolboxX.asStateFlow()

    private val _floatingToolboxY =
        MutableStateFlow(
            prefs.getFloat(KEY_FLOATING_TOOLBOX_Y, DEFAULT_FLOATING_TOOLBOX_Y).coerceIn(0f, 1f),
        )
    val floatingToolboxY: StateFlow<Float> = _floatingToolboxY.asStateFlow()

    private val _builtinShortcuts = MutableStateFlow(loadBuiltinShortcuts())
    val builtinShortcuts: StateFlow<Map<String, String>> = _builtinShortcuts.asStateFlow()

    private val _accessoryBarSingleRow = MutableStateFlow(prefs.getBoolean(KEY_ACCESSORY_BAR_SINGLE_ROW, false))
    val accessoryBarSingleRow: StateFlow<Boolean> = _accessoryBarSingleRow.asStateFlow()

    private val _accessoryBarOnlyWithKeyboard =
        MutableStateFlow(prefs.getBoolean(KEY_ACCESSORY_BAR_ONLY_WITH_KEYBOARD, false))
    val accessoryBarOnlyWithKeyboard: StateFlow<Boolean> = _accessoryBarOnlyWithKeyboard.asStateFlow()

    private val _hideAccessoryBar = MutableStateFlow(prefs.getBoolean(KEY_HIDE_ACCESSORY_BAR, false))
    val hideAccessoryBar: StateFlow<Boolean> = _hideAccessoryBar.asStateFlow()

    private val _accessoryOneShotModifiers =
        MutableStateFlow(prefs.getBoolean(KEY_ACCESSORY_ONE_SHOT_MODIFIERS, false))
    val accessoryOneShotModifiers: StateFlow<Boolean> = _accessoryOneShotModifiers.asStateFlow()

    private val _appLockEnabled = MutableStateFlow(prefs.getBoolean(KEY_APP_LOCK_ENABLED, false))
    val appLockEnabled: StateFlow<Boolean> = _appLockEnabled.asStateFlow()

    private val _appLockDelaySeconds =
        MutableStateFlow(prefs.getInt(KEY_APP_LOCK_DELAY_SECONDS, DEFAULT_APP_LOCK_DELAY_SECONDS))
    val appLockDelaySeconds: StateFlow<Int> = _appLockDelaySeconds.asStateFlow()

    private val _requireAuthOnConnect = MutableStateFlow(prefs.getBoolean(KEY_REQUIRE_AUTH_ON_CONNECT, false))
    val requireAuthOnConnect: StateFlow<Boolean> = _requireAuthOnConnect.asStateFlow()

    private val _localShellEnabled = MutableStateFlow(prefs.getBoolean(KEY_LOCAL_SHELL_ENABLED, true))
    val localShellEnabled: StateFlow<Boolean> = _localShellEnabled.asStateFlow()

    private val _keepScreenAwake = MutableStateFlow(prefs.getBoolean(KEY_KEEP_SCREEN_AWAKE, false))
    val keepScreenAwake: StateFlow<Boolean> = _keepScreenAwake.asStateFlow()

    private val _hideStatusBar = MutableStateFlow(prefs.getBoolean(KEY_HIDE_STATUS_BAR, false))
    val hideStatusBar: StateFlow<Boolean> = _hideStatusBar.asStateFlow()

    private val _hideNavigationBar = MutableStateFlow(prefs.getBoolean(KEY_HIDE_NAVIGATION_BAR, false))
    val hideNavigationBar: StateFlow<Boolean> = _hideNavigationBar.asStateFlow()

    private val _hideScreenContents = MutableStateFlow(prefs.getBoolean(KEY_HIDE_SCREEN_CONTENTS, false))
    val hideScreenContents: StateFlow<Boolean> = _hideScreenContents.asStateFlow()

    private val _remoteClipboardWriteEnabled =
        MutableStateFlow(prefs.getBoolean(KEY_REMOTE_CLIPBOARD_WRITE_ENABLED, false))
    val remoteClipboardWriteEnabled: StateFlow<Boolean> = _remoteClipboardWriteEnabled.asStateFlow()
    private val _disableAutocorrect = MutableStateFlow(prefs.getBoolean(KEY_DISABLE_AUTOCORRECT, false))
    val disableAutocorrect: StateFlow<Boolean> = _disableAutocorrect.asStateFlow()

    private val _clipboardHistoryEnabled =
        MutableStateFlow(prefs.getBoolean(KEY_CLIPBOARD_HISTORY_ENABLED, true))
    val clipboardHistoryEnabled: StateFlow<Boolean> = _clipboardHistoryEnabled.asStateFlow()

    private val _clipboardAutoClearSeconds =
        MutableStateFlow(
            prefs.getInt(KEY_CLIPBOARD_AUTO_CLEAR_SECONDS, DEFAULT_CLIPBOARD_AUTO_CLEAR_SECONDS)
                .coerceIn(0, 3600)
        )
    val clipboardAutoClearSeconds: StateFlow<Int> = _clipboardAutoClearSeconds.asStateFlow()

    private val _autoReconnectEnabled =
        MutableStateFlow(prefs.getBoolean(KEY_AUTO_RECONNECT_ENABLED, false))
    val autoReconnectEnabled: StateFlow<Boolean> = _autoReconnectEnabled.asStateFlow()

    private val _restoreTabsEnabled = MutableStateFlow(prefs.getBoolean(KEY_RESTORE_TABS_ENABLED, true))
    val restoreTabsEnabled: StateFlow<Boolean> = _restoreTabsEnabled.asStateFlow()

    private val _terminalTabMode = MutableStateFlow(
        parseTabMode(prefs.getString(KEY_TAB_MODE, TerminalTabMode.Strip.name)),
    )
    val terminalTabMode: StateFlow<TerminalTabMode> = _terminalTabMode.asStateFlow()

    private val _terminalTabPlacement = MutableStateFlow(
        parseTabPlacement(prefs.getString(KEY_TAB_PLACEMENT, TerminalTabPlacement.Top.name)),
    )
    val terminalTabPlacement: StateFlow<TerminalTabPlacement> = _terminalTabPlacement.asStateFlow()

    private val _sessionPickerStyle = MutableStateFlow(
        parseSessionPickerStyle(prefs.getString(KEY_SESSION_PICKER_STYLE, null)),
    )
    val sessionPickerStyle: StateFlow<SessionPickerStyle> = _sessionPickerStyle.asStateFlow()

    private val _themeMode = MutableStateFlow(parseThemeMode(prefs.getString(KEY_THEME_MODE, DEFAULT_THEME_MODE.name)))
    val themeMode: StateFlow<ThemeMode> = _themeMode.asStateFlow()

    private val _lightThemeName = MutableStateFlow(
        prefs.getString(KEY_LIGHT_THEME, DEFAULT_LIGHT_THEME) ?: DEFAULT_LIGHT_THEME,
    )
    val lightThemeName: StateFlow<String> = _lightThemeName.asStateFlow()

    private val _diagnosticLoggingEnabled =
        MutableStateFlow(prefs.getBoolean(KEY_DIAGNOSTIC_LOGGING_ENABLED, false))
    val diagnosticLoggingEnabled: StateFlow<Boolean> = _diagnosticLoggingEnabled.asStateFlow()

    private val _settingsAdvancedVisible =
        MutableStateFlow(prefs.getBoolean(KEY_SETTINGS_ADVANCED_VISIBLE, false))
    val settingsAdvancedVisible: StateFlow<Boolean> = _settingsAdvancedVisible.asStateFlow()

    init {
        DiagnosticLog.configure(appContext, _diagnosticLoggingEnabled.value)
    }

    private val _terminalFontSize = MutableStateFlow(
        loadTerminalFontSize(),
    )
    val terminalFontSize: StateFlow<Float> = _terminalFontSize.asStateFlow()

    private val _terminalScrollbackLines = MutableStateFlow(
        prefs.getInt(KEY_TERMINAL_SCROLLBACK_LINES, DEFAULT_TERMINAL_SCROLLBACK_LINES)
            .coerceIn(MIN_TERMINAL_SCROLLBACK_LINES, MAX_TERMINAL_SCROLLBACK_LINES),
    )
    val terminalScrollbackLines: StateFlow<Int> = _terminalScrollbackLines.asStateFlow()

    private val _bellVibrateEnabled = MutableStateFlow(prefs.getBoolean(KEY_BELL_VIBRATE_ENABLED, true))
    val bellVibrateEnabled: StateFlow<Boolean> = _bellVibrateEnabled.asStateFlow()

    private val _bellSoundEnabled = MutableStateFlow(prefs.getBoolean(KEY_BELL_SOUND_ENABLED, false))
    val bellSoundEnabled: StateFlow<Boolean> = _bellSoundEnabled.asStateFlow()

    private val _ipv4Only = MutableStateFlow(prefs.getBoolean(KEY_IPV4_ONLY, false))
    val ipv4Only: StateFlow<Boolean> = _ipv4Only.asStateFlow()

    private val _reconnectMaxAttempts = MutableStateFlow(
        prefs.getInt(KEY_RECONNECT_MAX_ATTEMPTS, DEFAULT_RECONNECT_MAX_ATTEMPTS)
            .coerceIn(1, 20)
    )
    val reconnectMaxAttempts: StateFlow<Int> = _reconnectMaxAttempts.asStateFlow()

    private val _sshKeepaliveSeconds = MutableStateFlow(
        prefs.getInt(KEY_SSH_KEEPALIVE_SECONDS, DEFAULT_SSH_KEEPALIVE_SECONDS)
            .coerceIn(0, 3600)
    )
    val sshKeepaliveSeconds: StateFlow<Int> = _sshKeepaliveSeconds.asStateFlow()

    /** Re-reads every setting from preferences, e.g. after importing a backup. */
    fun reload() {
        _themeName.value = prefs.getString(KEY_THEME, DEFAULT_THEME) ?: DEFAULT_THEME
        _language.value = AppLanguage.fromCode(prefs.getString(KEY_LANGUAGE, DEFAULT_LANGUAGE)).code
        _fontName.value = normalizeFontId(prefs.getString(KEY_FONT, DEFAULT_FONT))
        _accessoryLayoutIds.value = loadAccessoryLayoutIds()
        _terminalCustomKeyGroups.value = loadTerminalCustomKeyGroups()
        _commandSnippets.value = loadCommandSnippets()
        _promptHistory.value = loadPromptHistory()
        _showCustomActionsFab.value = prefs.getBoolean(KEY_SHOW_CUSTOM_ACTIONS_FAB, true)
        _floatingToolboxEnabled.value = prefs.getBoolean(KEY_FLOATING_TOOLBOX_ENABLED, true)
        _floatingControlsMode.value = prefs.getBoolean(KEY_FLOATING_CONTROLS_MODE, true)
        _terminalToolboxMode.value =
            parseToolboxMode(prefs.getString(KEY_TOOLBOX_MODE, TerminalToolboxMode.Floating.name))
        _toolboxOrder.value =
            TerminalToolboxStore.parseOrder(prefs.getString(KEY_TOOLBOX_ORDER, null))
        _toolboxHiddenIds.value =
            TerminalToolboxStore.parseHidden(prefs.getString(KEY_TOOLBOX_HIDDEN, null))
        _tabStripHidden.value = prefs.getBoolean(KEY_TAB_STRIP_HIDDEN, false)
        _floatingToolboxX.value =
            prefs.getFloat(KEY_FLOATING_TOOLBOX_X, DEFAULT_FLOATING_TOOLBOX_X).coerceIn(0f, 1f)
        _floatingToolboxY.value =
            prefs.getFloat(KEY_FLOATING_TOOLBOX_Y, DEFAULT_FLOATING_TOOLBOX_Y).coerceIn(0f, 1f)
        _builtinShortcuts.value = loadBuiltinShortcuts()
        _accessoryBarSingleRow.value = prefs.getBoolean(KEY_ACCESSORY_BAR_SINGLE_ROW, false)
        _accessoryBarOnlyWithKeyboard.value =
            prefs.getBoolean(KEY_ACCESSORY_BAR_ONLY_WITH_KEYBOARD, false)
        _hideAccessoryBar.value = prefs.getBoolean(KEY_HIDE_ACCESSORY_BAR, false)
        _accessoryOneShotModifiers.value =
            prefs.getBoolean(KEY_ACCESSORY_ONE_SHOT_MODIFIERS, false)
        _appLockEnabled.value = prefs.getBoolean(KEY_APP_LOCK_ENABLED, false)
        _appLockDelaySeconds.value =
            prefs.getInt(KEY_APP_LOCK_DELAY_SECONDS, DEFAULT_APP_LOCK_DELAY_SECONDS)
        _requireAuthOnConnect.value = prefs.getBoolean(KEY_REQUIRE_AUTH_ON_CONNECT, false)
        _localShellEnabled.value = prefs.getBoolean(KEY_LOCAL_SHELL_ENABLED, true)
        _keepScreenAwake.value = prefs.getBoolean(KEY_KEEP_SCREEN_AWAKE, false)
        _hideStatusBar.value = prefs.getBoolean(KEY_HIDE_STATUS_BAR, false)
        _hideNavigationBar.value = prefs.getBoolean(KEY_HIDE_NAVIGATION_BAR, false)
        _hideScreenContents.value = prefs.getBoolean(KEY_HIDE_SCREEN_CONTENTS, false)
        _remoteClipboardWriteEnabled.value =
            prefs.getBoolean(KEY_REMOTE_CLIPBOARD_WRITE_ENABLED, false)
        _disableAutocorrect.value = prefs.getBoolean(KEY_DISABLE_AUTOCORRECT, false)
        _clipboardHistoryEnabled.value = prefs.getBoolean(KEY_CLIPBOARD_HISTORY_ENABLED, true)
        _clipboardAutoClearSeconds.value =
            prefs.getInt(KEY_CLIPBOARD_AUTO_CLEAR_SECONDS, DEFAULT_CLIPBOARD_AUTO_CLEAR_SECONDS)
                .coerceIn(0, 3600)
        _autoReconnectEnabled.value = prefs.getBoolean(KEY_AUTO_RECONNECT_ENABLED, false)
        _restoreTabsEnabled.value = prefs.getBoolean(KEY_RESTORE_TABS_ENABLED, true)
        _terminalTabMode.value = parseTabMode(prefs.getString(KEY_TAB_MODE, TerminalTabMode.Strip.name))
        _terminalTabPlacement.value =
            parseTabPlacement(prefs.getString(KEY_TAB_PLACEMENT, TerminalTabPlacement.Top.name))
        _sessionPickerStyle.value =
            parseSessionPickerStyle(prefs.getString(KEY_SESSION_PICKER_STYLE, null))
        _themeMode.value = parseThemeMode(prefs.getString(KEY_THEME_MODE, DEFAULT_THEME_MODE.name))
        _lightThemeName.value =
            prefs.getString(KEY_LIGHT_THEME, DEFAULT_LIGHT_THEME) ?: DEFAULT_LIGHT_THEME
        _terminalFontSize.value = loadTerminalFontSize()
        _diagnosticLoggingEnabled.value =
            prefs.getBoolean(KEY_DIAGNOSTIC_LOGGING_ENABLED, false)
        DiagnosticLog.configure(appContext, _diagnosticLoggingEnabled.value)
        _settingsAdvancedVisible.value =
            prefs.getBoolean(KEY_SETTINGS_ADVANCED_VISIBLE, false)
        _terminalScrollbackLines.value =
            prefs.getInt(KEY_TERMINAL_SCROLLBACK_LINES, DEFAULT_TERMINAL_SCROLLBACK_LINES)
                .coerceIn(MIN_TERMINAL_SCROLLBACK_LINES, MAX_TERMINAL_SCROLLBACK_LINES)
        _bellVibrateEnabled.value = prefs.getBoolean(KEY_BELL_VIBRATE_ENABLED, true)
        _bellSoundEnabled.value = prefs.getBoolean(KEY_BELL_SOUND_ENABLED, false)
        _ipv4Only.value = prefs.getBoolean(KEY_IPV4_ONLY, false)
        _reconnectMaxAttempts.value =
            prefs.getInt(KEY_RECONNECT_MAX_ATTEMPTS, DEFAULT_RECONNECT_MAX_ATTEMPTS)
                .coerceIn(1, 20)
        _sshKeepaliveSeconds.value =
            prefs.getInt(KEY_SSH_KEEPALIVE_SECONDS, DEFAULT_SSH_KEEPALIVE_SECONDS)
                .coerceIn(0, 3600)
    }

    fun setTheme(name: String) {
        prefs.edit().putString(KEY_THEME, name).apply()
        _themeName.value = name
    }

    fun setLanguage(code: String) {
        val normalized = AppLanguage.fromCode(code).code
        prefs.edit().putString(KEY_LANGUAGE, normalized).apply()
        _language.value = normalized
    }

    fun setFont(name: String) {
        val normalized = normalizeFontId(name)
        prefs.edit().putString(KEY_FONT, normalized).apply()
        _fontName.value = normalized
    }

    private fun normalizeFontId(name: String?): String {
        val option = DuduFontOption.fromId(name)
        if (option == DuduFontOption.Custom && !me.whynbnb.dudu.ui.theme.DuduFontStorage.hasCustomFont(appContext)) {
            return DuduFontOption.default.id
        }
        return option.id
    }

    fun setAccessoryLayoutIds(ids: List<String>) {
        val normalized = TerminalAccessoryLayoutStore.normalizeIds(ids)
        prefs.edit().putString(KEY_ACCESSORY_LAYOUT, normalized.joinToString(separator = ",")).apply()
        _accessoryLayoutIds.value = normalized
    }

    fun setCommandSnippets(snippets: List<CommandSnippet>) {
        val normalized = CommandSnippetStore.normalize(snippets)
        prefs.edit().putString(KEY_COMMAND_SNIPPETS, CommandSnippetStore.serialize(normalized)).apply()
        _commandSnippets.value = normalized
    }

    fun recordPromptHistory(text: String) {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return
        val updated = (listOf(trimmed) + _promptHistory.value.filter { it != trimmed }).take(MAX_PROMPT_HISTORY)
        savePromptHistory(updated)
        _promptHistory.value = updated
    }

    fun clearPromptHistory() {
        savePromptHistory(emptyList())
        _promptHistory.value = emptyList()
    }

    private fun loadPromptHistory(): List<String> {
        val stored = prefs.getString(KEY_PROMPT_HISTORY, null) ?: return emptyList()
        return runCatching {
            val array = JSONArray(stored)
            buildList {
                for (index in 0 until array.length()) {
                    val item = array.optString(index).trim()
                    if (item.isNotEmpty()) add(item)
                }
            }.take(MAX_PROMPT_HISTORY)
        }
            .getOrDefault(emptyList())
    }

    private fun savePromptHistory(items: List<String>) {
        val array = JSONArray()
        items.forEach { array.put(it) }
        prefs.edit().putString(KEY_PROMPT_HISTORY, array.toString()).apply()
    }

    fun setTerminalCustomKeyGroups(groups: List<TerminalCustomKeyGroup>) {
        val normalized = TerminalCustomActionStore.normalize(groups)
        val serialized = TerminalCustomActionStore.serialize(normalized)
        prefs.edit().putString(KEY_TERMINAL_CUSTOM_ACTIONS, serialized).apply()
        _terminalCustomKeyGroups.value = normalized
    }

    fun setShowCustomActionsFab(visible: Boolean) {
        prefs.edit().putBoolean(KEY_SHOW_CUSTOM_ACTIONS_FAB, visible).apply()
        _showCustomActionsFab.value = visible
    }

    fun setFloatingToolboxEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_FLOATING_TOOLBOX_ENABLED, enabled).apply()
        _floatingToolboxEnabled.value = enabled
    }

    fun setFloatingControlsMode(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_FLOATING_CONTROLS_MODE, enabled).apply()
        _floatingControlsMode.value = enabled
    }

    fun setTerminalToolboxMode(mode: TerminalToolboxMode) {
        prefs.edit().putString(KEY_TOOLBOX_MODE, mode.name).apply()
        _terminalToolboxMode.value = mode
    }

    fun setToolboxOrder(ids: List<String>) {
        val normalized = TerminalToolboxStore.normalizeOrder(ids)
        prefs.edit()
            .putString(KEY_TOOLBOX_ORDER, TerminalToolboxStore.serialize(normalized))
            .apply()
        _toolboxOrder.value = normalized
    }

    fun setToolboxItemHidden(id: String, hidden: Boolean) {
        val updated =
            TerminalToolboxStore.normalizeHidden(
                if (hidden) _toolboxHiddenIds.value + id else _toolboxHiddenIds.value - id,
            )
        prefs.edit()
            .putString(
                KEY_TOOLBOX_HIDDEN,
                TerminalToolboxStore.serialize(updated.sorted()),
            )
            .apply()
        _toolboxHiddenIds.value = updated
    }

    fun resetToolboxCustomization() {
        setToolboxOrder(TerminalToolboxStore.defaultOrder)
        prefs.edit().remove(KEY_TOOLBOX_HIDDEN).apply()
        _toolboxHiddenIds.value = emptySet()
    }

    fun setTabStripHidden(hidden: Boolean) {
        prefs.edit().putBoolean(KEY_TAB_STRIP_HIDDEN, hidden).apply()
        _tabStripHidden.value = hidden
    }

    fun setFloatingToolboxPosition(x: Float, y: Float) {
        val clampedX = x.coerceIn(0f, 1f)
        val clampedY = y.coerceIn(0f, 1f)
        prefs.edit()
            .putFloat(KEY_FLOATING_TOOLBOX_X, clampedX)
            .putFloat(KEY_FLOATING_TOOLBOX_Y, clampedY)
            .apply()
        _floatingToolboxX.value = clampedX
        _floatingToolboxY.value = clampedY
    }

    fun setBuiltinShortcuts(shortcuts: Map<String, String>) {
        val normalized = BuiltinShortcutStore.normalize(shortcuts)
        prefs.edit().putString(KEY_BUILTIN_SHORTCUTS, BuiltinShortcutStore.serialize(normalized)).apply()
        _builtinShortcuts.value = normalized
    }

    fun setAccessoryBarSingleRow(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_ACCESSORY_BAR_SINGLE_ROW, enabled).apply()
        _accessoryBarSingleRow.value = enabled
    }

    fun setAccessoryBarOnlyWithKeyboard(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_ACCESSORY_BAR_ONLY_WITH_KEYBOARD, enabled).apply()
        _accessoryBarOnlyWithKeyboard.value = enabled
    }

    fun setHideAccessoryBar(hidden: Boolean) {
        prefs.edit().putBoolean(KEY_HIDE_ACCESSORY_BAR, hidden).apply()
        _hideAccessoryBar.value = hidden
    }

    fun setAccessoryOneShotModifiers(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_ACCESSORY_ONE_SHOT_MODIFIERS, enabled).apply()
        _accessoryOneShotModifiers.value = enabled
    }

    fun setTerminalTabMode(mode: TerminalTabMode) {
        prefs.edit().putString(KEY_TAB_MODE, mode.name).apply()
        _terminalTabMode.value = mode
    }

    fun setTerminalTabPlacement(placement: TerminalTabPlacement) {
        prefs.edit().putString(KEY_TAB_PLACEMENT, placement.name).apply()
        _terminalTabPlacement.value = placement
    }

    fun setSessionPickerStyle(style: SessionPickerStyle) {
        prefs.edit().putString(KEY_SESSION_PICKER_STYLE, style.name).apply()
        _sessionPickerStyle.value = style
    }

    fun multiplexerOpenModeForHost(hostId: Long?): MultiplexerOpenMode {
        if (hostId == null) return MultiplexerOpenMode.Reuse
        val raw = prefs.getString(KEY_MULTIPLEXER_OPEN_MODE_PREFIX + hostId, null)
        return if (raw == MultiplexerOpenMode.New.name) MultiplexerOpenMode.New else MultiplexerOpenMode.Reuse
    }

    fun setMultiplexerOpenModeForHost(hostId: Long, mode: MultiplexerOpenMode) {
        prefs.edit().putString(KEY_MULTIPLEXER_OPEN_MODE_PREFIX + hostId, mode.name).apply()
    }

    fun setAppLockEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_APP_LOCK_ENABLED, enabled).apply()
        _appLockEnabled.value = enabled
    }

    fun setAppLockDelaySeconds(seconds: Int) {
        val clamped = seconds.coerceIn(0, 3600)
        prefs.edit().putInt(KEY_APP_LOCK_DELAY_SECONDS, clamped).apply()
        _appLockDelaySeconds.value = clamped
    }

    fun setRequireAuthOnConnect(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_REQUIRE_AUTH_ON_CONNECT, enabled).apply()
        _requireAuthOnConnect.value = enabled
    }

    fun setLocalShellEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_LOCAL_SHELL_ENABLED, enabled).apply()
        _localShellEnabled.value = enabled
    }

    fun setKeepScreenAwake(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_KEEP_SCREEN_AWAKE, enabled).apply()
        _keepScreenAwake.value = enabled
    }

    fun setHideStatusBar(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_HIDE_STATUS_BAR, enabled).apply()
        _hideStatusBar.value = enabled
    }

    fun setHideNavigationBar(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_HIDE_NAVIGATION_BAR, enabled).apply()
        _hideNavigationBar.value = enabled
    }

    fun setHideScreenContents(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_HIDE_SCREEN_CONTENTS, enabled).apply()
        _hideScreenContents.value = enabled
    }

    fun setRemoteClipboardWriteEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_REMOTE_CLIPBOARD_WRITE_ENABLED, enabled).apply()
        _remoteClipboardWriteEnabled.value = enabled
    }

    fun setDisableAutocorrect(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_DISABLE_AUTOCORRECT, enabled).apply()
        _disableAutocorrect.value = enabled
    }

    fun setClipboardHistoryEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_CLIPBOARD_HISTORY_ENABLED, enabled).apply()
        _clipboardHistoryEnabled.value = enabled
    }

    fun setClipboardAutoClearSeconds(seconds: Int) {
        val clamped = seconds.coerceIn(0, 3600)
        prefs.edit().putInt(KEY_CLIPBOARD_AUTO_CLEAR_SECONDS, clamped).apply()
        _clipboardAutoClearSeconds.value = clamped
    }

    fun setAutoReconnectEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_AUTO_RECONNECT_ENABLED, enabled).apply()
        _autoReconnectEnabled.value = enabled
    }

    fun setRestoreTabsEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_RESTORE_TABS_ENABLED, enabled).apply()
        _restoreTabsEnabled.value = enabled
        if (!enabled) TabSessionPersistence.clear(appContext)
    }

    fun setThemeMode(mode: ThemeMode) {
        prefs.edit().putString(KEY_THEME_MODE, mode.name).apply()
        _themeMode.value = mode
    }

    fun setLightTheme(name: String) {
        prefs.edit().putString(KEY_LIGHT_THEME, name).apply()
        _lightThemeName.value = name
    }

    fun setTerminalFontSize(sizeSp: Float) {
        val clamped = sizeSp.coerceIn(MIN_TERMINAL_FONT_SIZE, MAX_TERMINAL_FONT_SIZE)
        prefs.edit()
            .putFloat(KEY_TERMINAL_FONT_SIZE, clamped)
            .putBoolean(KEY_TERMINAL_FONT_SIZE_CUSTOMIZED, true)
            .apply()
        _terminalFontSize.value = clamped
    }

    fun setIpv4Only(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_IPV4_ONLY, enabled).apply()
        _ipv4Only.value = enabled
    }

    fun setReconnectMaxAttempts(attempts: Int) {
        val clamped = attempts.coerceIn(1, 20)
        prefs.edit().putInt(KEY_RECONNECT_MAX_ATTEMPTS, clamped).apply()
        _reconnectMaxAttempts.value = clamped
    }

    fun setSshKeepaliveSeconds(seconds: Int) {
        val clamped = seconds.coerceIn(0, 3600)
        prefs.edit().putInt(KEY_SSH_KEEPALIVE_SECONDS, clamped).apply()
        _sshKeepaliveSeconds.value = clamped
    }

    fun setDiagnosticLoggingEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_DIAGNOSTIC_LOGGING_ENABLED, enabled).apply()
        _diagnosticLoggingEnabled.value = enabled
        DiagnosticLog.configure(appContext, enabled)
    }

    fun setSettingsAdvancedVisible(visible: Boolean) {
        prefs.edit().putBoolean(KEY_SETTINGS_ADVANCED_VISIBLE, visible).apply()
        _settingsAdvancedVisible.value = visible
    }

    fun setTerminalScrollbackLines(lines: Int) {
        val clamped = lines.coerceIn(MIN_TERMINAL_SCROLLBACK_LINES, MAX_TERMINAL_SCROLLBACK_LINES)
        prefs.edit().putInt(KEY_TERMINAL_SCROLLBACK_LINES, clamped).apply()
        _terminalScrollbackLines.value = clamped
    }

    fun setBellVibrateEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_BELL_VIBRATE_ENABLED, enabled).apply()
        _bellVibrateEnabled.value = enabled
    }

    fun setBellSoundEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_BELL_SOUND_ENABLED, enabled).apply()
        _bellSoundEnabled.value = enabled
    }

    private fun loadTerminalFontSize(): Float {
        val stored =
            if (prefs.getBoolean(KEY_TERMINAL_FONT_SIZE_CUSTOMIZED, false)) {
                prefs.getFloat(KEY_TERMINAL_FONT_SIZE, DEFAULT_TERMINAL_FONT_SIZE)
            } else {
                legacyTerminalPrefs.getFloat(KEY_TERMINAL_FONT_SIZE, DEFAULT_TERMINAL_FONT_SIZE)
            }
        return stored.coerceIn(MIN_TERMINAL_FONT_SIZE, MAX_TERMINAL_FONT_SIZE)
    }

    private fun loadAccessoryLayoutIds(): List<String> {
        val stored = prefs.getString(KEY_ACCESSORY_LAYOUT, null)
            ?: return TerminalAccessoryLayoutStore.defaultLayoutIds()
        if (stored.isBlank()) {
            return emptyList()
        }
        return TerminalAccessoryLayoutStore.normalizeIds(
            stored.split(',').map(String::trim).filter(String::isNotEmpty),
        )
    }

    private fun loadCommandSnippets(): List<CommandSnippet> =
        CommandSnippetStore.parse(prefs.getString(KEY_COMMAND_SNIPPETS, null))

    private fun loadTerminalCustomKeyGroups(): List<TerminalCustomKeyGroup> {
        val stored = prefs.getString(KEY_TERMINAL_CUSTOM_ACTIONS, null)
        return TerminalCustomActionStore.parse(stored)
    }

    private fun loadBuiltinShortcuts(): Map<String, String> {
        val stored = prefs.getString(KEY_BUILTIN_SHORTCUTS, null)
        return BuiltinShortcutStore.parse(stored)
    }

    companion object {
        private const val KEY_THEME = "theme_name"
        private const val KEY_LANGUAGE = "language"
        private const val KEY_FONT = "font_name"
        private const val KEY_ACCESSORY_LAYOUT = "terminal_accessory_layout"
        private const val KEY_TERMINAL_CUSTOM_ACTIONS = "terminal_custom_actions"
        private const val KEY_SHOW_CUSTOM_ACTIONS_FAB = "show_custom_actions_fab"
        private const val KEY_FLOATING_TOOLBOX_ENABLED = "floating_toolbox_enabled"
        private const val KEY_FLOATING_CONTROLS_MODE = "floating_controls_mode"
        private const val KEY_TOOLBOX_MODE = "terminal_toolbox_mode"
        private const val KEY_TOOLBOX_ORDER = "terminal_toolbox_order"
        private const val KEY_TOOLBOX_HIDDEN = "terminal_toolbox_hidden"
        private const val KEY_TAB_STRIP_HIDDEN = "tab_strip_hidden"
        private const val KEY_FLOATING_TOOLBOX_X = "floating_toolbox_x"
        private const val KEY_FLOATING_TOOLBOX_Y = "floating_toolbox_y"
        const val DEFAULT_FLOATING_TOOLBOX_X = 0.94f
        const val DEFAULT_FLOATING_TOOLBOX_Y = 0.62f
        private const val KEY_BUILTIN_SHORTCUTS = "builtin_shortcuts"
        private const val KEY_ACCESSORY_BAR_SINGLE_ROW = "terminal_accessory_bar_single_row"
        private const val KEY_ACCESSORY_BAR_ONLY_WITH_KEYBOARD = "terminal_accessory_bar_only_with_keyboard"
        private const val KEY_HIDE_ACCESSORY_BAR = "terminal_hide_accessory_bar"
        private const val KEY_ACCESSORY_ONE_SHOT_MODIFIERS = "terminal_accessory_one_shot_modifiers"
        private const val KEY_TAB_MODE = "terminal_tab_mode"
        private const val KEY_TAB_PLACEMENT = "terminal_tab_placement"
        private const val KEY_SESSION_PICKER_STYLE = "session_picker_style"
        private const val KEY_MULTIPLEXER_OPEN_MODE_PREFIX = "multiplexer_open_mode_"
        private const val KEY_APP_LOCK_ENABLED = "app_lock_enabled"
        private const val KEY_REQUIRE_AUTH_ON_CONNECT = "require_auth_on_connect"
        private const val KEY_LOCAL_SHELL_ENABLED = "local_shell_enabled"
        private const val KEY_KEEP_SCREEN_AWAKE = "keep_screen_awake"
        private const val KEY_HIDE_STATUS_BAR = "terminal_hide_status_bar"
        private const val KEY_HIDE_NAVIGATION_BAR = "terminal_hide_navigation_bar"
        private const val KEY_HIDE_SCREEN_CONTENTS = "hide_screen_contents"
        private const val KEY_REMOTE_CLIPBOARD_WRITE_ENABLED = "remote_clipboard_write_enabled"

        private const val KEY_DISABLE_AUTOCORRECT = "disable_autocorrect"
        private const val KEY_CLIPBOARD_HISTORY_ENABLED = "clipboard_history_enabled"
        private const val KEY_AUTO_RECONNECT_ENABLED = "auto_reconnect_enabled"
        private const val KEY_RESTORE_TABS_ENABLED = "restore_tabs_enabled"
        private const val KEY_DIAGNOSTIC_LOGGING_ENABLED = "diagnostic_logging_enabled"
        private const val KEY_SETTINGS_ADVANCED_VISIBLE = "settings_advanced_visible"
        private const val KEY_IPV4_ONLY = "ipv4_only"
        private const val KEY_RECONNECT_MAX_ATTEMPTS = "reconnect_max_attempts"
        private const val KEY_SSH_KEEPALIVE_SECONDS = "ssh_keepalive_seconds"
        private const val KEY_APP_LOCK_DELAY_SECONDS = "app_lock_delay_seconds"
        private const val KEY_CLIPBOARD_AUTO_CLEAR_SECONDS = "clipboard_auto_clear_seconds"
        private const val KEY_COMMAND_SNIPPETS = "command_snippets"
        private const val KEY_PROMPT_HISTORY = "prompt_history"
        private const val MAX_PROMPT_HISTORY = 30
        private const val KEY_THEME_MODE = "theme_mode"
        private const val KEY_LIGHT_THEME = "light_theme_name"
        private const val KEY_TERMINAL_FONT_SIZE = "terminal_font_size_sp"
        private const val KEY_TERMINAL_FONT_SIZE_CUSTOMIZED = "terminal_font_size_customized"
        private const val KEY_TERMINAL_SCROLLBACK_LINES = "terminal_scrollback_lines"
        private const val KEY_BELL_VIBRATE_ENABLED = "terminal_bell_vibrate"
        private const val KEY_BELL_SOUND_ENABLED = "terminal_bell_sound"
        private const val LEGACY_TERMINAL_PREFS = "dudu_terminal"
        const val PREFS_NAME = "dudu_settings"
        const val DEFAULT_THEME = "Catppuccin Mocha"
        const val DEFAULT_LIGHT_THEME = "Catppuccin Latte"
        const val DEFAULT_LANGUAGE = "system"
        val DEFAULT_THEME_MODE = ThemeMode.System
        const val DEFAULT_FONT = "jetbrains_mono"
        const val DEFAULT_TERMINAL_FONT_SIZE = 14f
        const val MIN_TERMINAL_FONT_SIZE = 6f
        const val MAX_TERMINAL_FONT_SIZE = 72f
        const val DEFAULT_TERMINAL_SCROLLBACK_LINES = 1000
        const val MIN_TERMINAL_SCROLLBACK_LINES = 200
        const val MAX_TERMINAL_SCROLLBACK_LINES = 10000
        const val DEFAULT_RECONNECT_MAX_ATTEMPTS = 8
        const val DEFAULT_SSH_KEEPALIVE_SECONDS = 30
        const val DEFAULT_APP_LOCK_DELAY_SECONDS = 0
        const val DEFAULT_CLIPBOARD_AUTO_CLEAR_SECONDS = 0

        fun readLanguage(context: Context): String {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            return AppLanguage.fromCode(prefs.getString(KEY_LANGUAGE, DEFAULT_LANGUAGE)).code
        }

        @Volatile
        private var instance: SettingsRepository? = null

        fun getInstance(context: Context): SettingsRepository {
            return instance ?: synchronized(this) {
                instance ?: SettingsRepository(context.applicationContext).also { instance = it }
            }
        }

        private fun parseThemeMode(value: String?): ThemeMode =
            ThemeMode.entries.find { it.name == value } ?: DEFAULT_THEME_MODE

        private fun parseSessionPickerStyle(value: String?): SessionPickerStyle =
            SessionPickerStyle.entries.find { it.name == value } ?: SessionPickerStyle.Panel

        private fun parseTabMode(value: String?): TerminalTabMode =
            try {
                TerminalTabMode.valueOf(value ?: TerminalTabMode.Strip.name)
            } catch (_: IllegalArgumentException) {
                TerminalTabMode.Strip
            }

        private fun parseTabPlacement(value: String?): TerminalTabPlacement =
            TerminalTabPlacement.entries.find { it.name == value } ?: TerminalTabPlacement.Top

        private fun parseToolboxMode(value: String?): TerminalToolboxMode =
            TerminalToolboxMode.entries.find { it.name == value } ?: TerminalToolboxMode.Floating

    }
}
