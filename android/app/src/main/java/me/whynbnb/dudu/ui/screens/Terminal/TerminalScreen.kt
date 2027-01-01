package me.whynbnb.dudu.ui.screens.Terminal

import android.app.Activity
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import me.whynbnb.dudu.data.repository.HostAppearancePreferences
import me.whynbnb.dudu.data.repository.HostDisplayStyle
import me.whynbnb.dudu.data.repository.SettingsRepository
import me.whynbnb.dudu.R
import me.whynbnb.dudu.model.AuthMethod
import me.whynbnb.dudu.model.HostProfile
import me.whynbnb.dudu.model.Transport
import me.whynbnb.dudu.service.terminal.SessionStatus
import me.whynbnb.dudu.service.terminal.TabSpec
import me.whynbnb.dudu.ui.components.DuduButton
import me.whynbnb.dudu.ui.components.DuduButtonVariant
import me.whynbnb.dudu.ui.components.DuduDialog
import me.whynbnb.dudu.ui.components.HostKeyPromptDialog
import me.whynbnb.dudu.ui.components.DuduText
import me.whynbnb.dudu.ui.components.DuduTextField
import me.whynbnb.dudu.ui.screens.Files.ConnectionTab
import me.whynbnb.dudu.ui.terminal.BuiltinCommand
import me.whynbnb.dudu.ui.terminal.DuduKeyBindings
import me.whynbnb.dudu.ui.terminal.CustomActionModifier
import me.whynbnb.dudu.ui.terminal.GhosttyKey
import me.whynbnb.dudu.ui.screens.Settings.shareDiagnosticLog
import me.whynbnb.dudu.ui.AppQuickAction
import me.whynbnb.dudu.ui.AppQuickActionStore
import me.whynbnb.dudu.ui.terminal.GhosttyKeyAction
import me.whynbnb.dudu.ui.terminal.ModifierState
import me.whynbnb.dudu.ui.terminal.TerminalAccessoryLayoutStore
import me.whynbnb.dudu.ui.terminal.decodeCustomActionValue
import me.whynbnb.dudu.ui.terminal.modifierStateForCustomAction
import me.whynbnb.dudu.ui.terminal.toGhosttyKey
import me.whynbnb.dudu.ui.theme.DuduColors
import me.whynbnb.dudu.ui.theme.DuduShapes
import me.whynbnb.dudu.ui.theme.DuduTypography
import me.whynbnb.dudu.ui.theme.GhosttyThemeRegistry
import me.whynbnb.dudu.ui.theme.resolveActiveThemeName
import me.whynbnb.dudu.ui.security.requireUserVerification
import me.whynbnb.dudu.ui.security.VerificationResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal fun TerminalViewModel.dispatchTextWithModifierState(
    text: String,
    modifierState: ModifierState,
) {
    val mods = modifierState.terminalMods()
    for (char in text) {
        val ghosttyKey =
            when (char) {
                '\r',
                '\n' -> GhosttyKey.enter
                '\t' -> GhosttyKey.tab
                else -> char.toGhosttyKey()
            }
        if (ghosttyKey != null) {
            val codepoint =
                when (char) {
                    '\r',
                    '\n',
                    '\t' -> 0
                    else -> char.code
                }
            onHardwareKey(ghosttyKey, codepoint, mods, GhosttyKeyAction.Press)
            onHardwareKey(ghosttyKey, codepoint, mods, GhosttyKeyAction.Release)
        } else {
            onTextInput(modifierState.applyToText(char.toString()))
        }
    }
}

@Composable
private fun NewTabHostPicker(
    currentHostName: String,
    otherHosts: List<HostProfile>,
    onCurrentHost: () -> Unit,
    onHostSelected: (Long) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = DuduColors.current
    val typography = DuduTypography.current
    val density = LocalDensity.current

    Popup(
        alignment = Alignment.TopEnd,
        offset = with(density) { IntOffset(0, 36.dp.roundToPx()) },
        onDismissRequest = onDismiss,
        properties = PopupProperties(focusable = true),
    ) {
        Column(
            modifier =
                Modifier.width(320.dp)
                    .clip(DuduShapes.dialog)
                    .background(colors.background)
                    .border(1.dp, colors.border, DuduShapes.dialog)
                    .padding(4.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            DuduButton(
                onClick = onCurrentHost,
                modifier = Modifier.fillMaxWidth(),
                variant = DuduButtonVariant.Ghost,
                bracketed = true,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
            ) {
                DuduText(
                    stringResource(R.string.terminal_new_session_on, currentHostName),
                    style = typography.label,
                    color = colors.textPrimary,
                )
            }

            if (otherHosts.isNotEmpty()) {
                Box(modifier = Modifier.height(4.dp))
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().weight(1f, fill = false),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    items(otherHosts, key = { it.id }) { host ->
                        DuduButton(
                            onClick = { onHostSelected(host.id) },
                            modifier = Modifier.fillMaxWidth(),
                            variant = DuduButtonVariant.Ghost,
                            bracketed = true,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                DuduText(
                                    host.name,
                                    style = typography.label,
                                    color = colors.textPrimary,
                                )
                                DuduText(
                                    host.transport.endpoint(host.username, host.host, host.port),
                                    style = typography.labelSmall,
                                    color = colors.textMuted,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun TerminalScreen(
    vm: TerminalViewModel,
    hostId: Long?,
    onOpenSettings: () -> Unit,
    onOpenHome: () -> Unit = {},
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    openLocalShell: Boolean = false,
    openTarget: String? = null,
    createTarget: Boolean = false,
    newConnection: Boolean = false,
) {
    val sessionState by vm.sessionChrome.collectAsStateWithLifecycle()
    val hasSnapshot by vm.hasSnapshot.collectAsStateWithLifecycle()
    val hosts by vm.hosts.collectAsStateWithLifecycle()
    val tabs by vm.tabs.collectAsStateWithLifecycle()
    val activeTabId by vm.activeTabId.collectAsStateWithLifecycle()
    val activeTab by vm.activeTab.collectAsStateWithLifecycle()
    val activeTabForHost =
        remember(activeTab, hostId, openLocalShell) {
            if (openLocalShell) {
                activeTab?.takeIf {
                    it.spec.hostId == null && it.spec.transport == Transport.LocalShell
                }
            } else {
                activeTab?.takeIf { it.spec.hostId == hostId }
            }
        }
    val selectedTab by vm.selectedTab.collectAsStateWithLifecycle()
    val filesSupported = activeTab?.spec?.transport?.supportsSftp ?: true
    val fileBrowserState by vm.fileBrowserState.collectAsStateWithLifecycle()
    val hostKeyPrompt by vm.hostKeyPrompt.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val hostAppearance = remember(context) { HostAppearancePreferences(context) }
    val hostStyles by hostAppearance.styles.collectAsStateWithLifecycle()
    val activeHostStyle =
        activeTab?.spec?.hostId?.let { hostStyles[it] } ?: HostDisplayStyle()
    val lifecycleOwner = LocalLifecycleOwner.current
    val colors = DuduColors.current
    val settingsRepo = remember(context) { SettingsRepository.getInstance(context) }
    val hideStatusBar by settingsRepo.hideStatusBar.collectAsStateWithLifecycle()
    val hideNavigationBar by settingsRepo.hideNavigationBar.collectAsStateWithLifecycle()
    val screenInsets =
        when {
            hideStatusBar && hideNavigationBar ->
                WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)
            hideStatusBar ->
                WindowInsets.safeDrawing.only(
                    WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom,
                )
            else -> WindowInsets.safeDrawing
        }
    val screenInsetsModifier = modifier.windowInsetsPadding(screenInsets)
    var lastSessionStatus by remember { mutableStateOf<SessionStatus?>(null) }
    val currentTheme by settingsRepo.themeName.collectAsStateWithLifecycle()
    val themeMode by settingsRepo.themeMode.collectAsStateWithLifecycle()
    val lightThemeName by settingsRepo.lightThemeName.collectAsStateWithLifecycle()
    val resolvedThemeName = resolveActiveThemeName(
        themeMode = themeMode,
        darkThemeName = currentTheme,
        lightThemeName = lightThemeName,
    )
    val tabMode by settingsRepo.terminalTabMode.collectAsStateWithLifecycle()
    val tabPlacement by settingsRepo.terminalTabPlacement.collectAsStateWithLifecycle()
    val currentAccessoryLayoutIds by settingsRepo.accessoryLayoutIds.collectAsStateWithLifecycle()
    val useSingleRowAccessoryBar by settingsRepo.accessoryBarSingleRow.collectAsStateWithLifecycle()
    val accessoryBarOnlyWithKeyboard by
        settingsRepo.accessoryBarOnlyWithKeyboard.collectAsStateWithLifecycle()
    val hideAccessoryBar by settingsRepo.hideAccessoryBar.collectAsStateWithLifecycle()
    val floatingToolboxEnabled by settingsRepo.floatingToolboxEnabled.collectAsStateWithLifecycle()
    val floatingControlsMode by settingsRepo.floatingControlsMode.collectAsStateWithLifecycle()
    val toolboxMode by settingsRepo.terminalToolboxMode.collectAsStateWithLifecycle()
    val floatingToolboxX by settingsRepo.floatingToolboxX.collectAsStateWithLifecycle()
    val floatingToolboxY by settingsRepo.floatingToolboxY.collectAsStateWithLifecycle()
    val toolboxOrder by settingsRepo.toolboxOrder.collectAsStateWithLifecycle()
    val toolboxHiddenIds by settingsRepo.toolboxHiddenIds.collectAsStateWithLifecycle()
    val tabStripHidden by settingsRepo.tabStripHidden.collectAsStateWithLifecycle()
    val accessoryOneShotModifiers by
        settingsRepo.accessoryOneShotModifiers.collectAsStateWithLifecycle()
    val currentTerminalCustomKeyGroups by
        settingsRepo.terminalCustomKeyGroups.collectAsStateWithLifecycle()
    val settingsFontSize by settingsRepo.terminalFontSize.collectAsStateWithLifecycle()
    val keepScreenAwake by settingsRepo.keepScreenAwake.collectAsStateWithLifecycle()
    val disableAutocorrect by settingsRepo.disableAutocorrect.collectAsStateWithLifecycle()
    val keepAwakeView = LocalView.current
    DisposableEffect(hideStatusBar, hideNavigationBar, keepAwakeView) {
        val window = (keepAwakeView.context as? Activity)?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, keepAwakeView) }
        val hiddenTypes =
            (if (hideStatusBar) WindowInsetsCompat.Type.statusBars() else 0) or
                (if (hideNavigationBar) WindowInsetsCompat.Type.navigationBars() else 0)
        if (hiddenTypes != 0 && controller != null) {
            controller.systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller.hide(hiddenTypes)
        }
        onDispose {
            if (hiddenTypes != 0) {
                controller?.show(hiddenTypes)
            }
        }
    }
    DisposableEffect(keepScreenAwake, keepAwakeView) {
        val window = (keepAwakeView.context as? Activity)?.window
        if (keepScreenAwake) {
            window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    val accessoryLayout =
        remember(currentAccessoryLayoutIds) {
            TerminalAccessoryLayoutStore.resolveSelectedLayout(currentAccessoryLayoutIds)
        }
    val ghosttyTheme =
        remember(context, resolvedThemeName) { GhosttyThemeRegistry.getTheme(context, resolvedThemeName) }
    val isDarkTheme = (ghosttyTheme?.background ?: colors.background).luminance() < 0.5f
    val ui = remember {
        TerminalScreenUiState(
            settingsFontSize.coerceIn(
                SettingsRepository.MIN_TERMINAL_FONT_SIZE,
                SettingsRepository.MAX_TERMINAL_FONT_SIZE,
            ),
        )
    }
    var showPassphrasePrompt by remember { mutableStateOf(false) }
    var passphraseInput by remember { mutableStateOf("") }
    var pendingTabSpec by remember { mutableStateOf<TabSpec?>(null) }
    var passphraseFromPicker by remember { mutableStateOf(false) }
    var hasSeenTabsForHost by remember(hostId, openLocalShell) { mutableStateOf(false) }
    LaunchedEffect(settingsFontSize) {
        ui.terminalFontSizeSp =
            settingsFontSize.coerceIn(
                SettingsRepository.MIN_TERMINAL_FONT_SIZE,
                SettingsRepository.MAX_TERMINAL_FONT_SIZE,
            )
    }
    val showCustomActionsFab by settingsRepo.showCustomActionsFab.collectAsStateWithLifecycle()
    val builtinShortcuts by settingsRepo.builtinShortcuts.collectAsStateWithLifecycle()
    val builtinCommandLabels =
        BuiltinCommand.entries.associateWith { stringResource(it.labelRes) }
    val duduKeys =
        remember(
            vm,
            tabMode,
            currentTerminalCustomKeyGroups,
            builtinShortcuts,
            showCustomActionsFab,
            builtinCommandLabels,
        ) {
            val isStrip = tabMode == TerminalTabMode.Strip
            val builtinCommandHandlers: Map<BuiltinCommand, () -> Unit> = mapOf(
                BuiltinCommand.Tabs to {
                    if (isStrip) {
                        ui.showGlobalTabManager = true
                    } else {
                        ui.showTabSheet = true
                    }
                },
                BuiltinCommand.NewTab to {
                    vm.duplicateActiveTab()
                    vm.selectConnectionTab(ConnectionTab.Terminal)
                    ui.showTabSheet = false
                },
                BuiltinCommand.Close to {
                    val activeId = vm.activeTabId.value
                    if (activeId != null) vm.closeTab(activeId)
                },
                BuiltinCommand.Actions to { settingsRepo.setShowCustomActionsFab(!showCustomActionsFab) },
                BuiltinCommand.Settings to { onOpenSettings() },
            )
            DuduKeyBindings.build(
                builtinShortcuts = builtinShortcuts,
                builtinLabels = builtinCommandLabels,
                builtinCommandHandlers = builtinCommandHandlers,
                customGroups = currentTerminalCustomKeyGroups,
                onDispatchAction = { action ->
                    val decoded = decodeCustomActionValue(action.payload)
                    val rawText = decoded.text +
                        if (CustomActionModifier.Enter in decoded.modifiers) "\n" else ""
                    val actionModifierState = modifierStateForCustomAction(decoded.modifiers)
                    vm.dispatchTextWithModifierState(rawText, actionModifierState)
                },
                onSelectAmongActions = { actions -> ui.fabFilteredActions = actions },
            )
        }
    val multiplexerState by vm.multiplexerState.collectAsStateWithLifecycle()

    LaunchedEffect(ui.terminalFontSizeSp) {
        settingsRepo.setTerminalFontSize(ui.terminalFontSizeSp)
    }

    LaunchedEffect(openLocalShell) {
        if (!openLocalShell) return@LaunchedEffect
        vm.awaitTabsRestored()
        showPassphrasePrompt = false
        passphraseInput = ""
        pendingTabSpec = null
        passphraseFromPicker = false
        val existing = vm.selectLocalShellTab()
        if (existing != null) {
            return@LaunchedEffect
        }
        vm.openTab(
            TabSpec(
                hostId = null,
                displayName = context.getString(R.string.server_list_local_shell),
                host = "localhost",
                username = "android",
                authMethod = AuthMethod.None,
                transport = Transport.LocalShell,
            )
        )
    }


    val hasTabsForHost =
        remember(tabs, hostId, openLocalShell) {
            when {
                openLocalShell ->
                    tabs.any { it.spec.hostId == null && it.spec.transport == Transport.LocalShell }
                hostId != null -> tabs.any { it.spec.hostId == hostId }
                else -> false
            }
        }
    val tabsForHost =
        remember(tabs, hostId, openLocalShell) {
            when {
                openLocalShell ->
                    tabs.filter { it.spec.hostId == null && it.spec.transport == Transport.LocalShell }
                hostId != null -> tabs.filter { it.spec.hostId == hostId }
                else -> emptyList()
            }
        }
    val activeHostCount =
        remember(tabs) {
            tabs.map { it.spec.hostId ?: it.spec.sessionKey }
                .distinct()
                .size
        }
    val currentHostName = activeTab?.spec?.displayName?.takeIf { it.isNotBlank() }
        ?: activeTab?.spec?.host?.takeIf { it.isNotBlank() }
    val pickerScope = rememberCoroutineScope()

    val openPreparedTab: (TabSpec, Boolean, Boolean) -> Unit = { spec, requiresVerification, fromPicker ->
        val openOrPrompt: (TabSpec) -> Unit = { preparedSpec ->
            if (
                preparedSpec.authMethod == AuthMethod.KeyWithPassphrase &&
                    preparedSpec.keyPassphrase.isBlank()
            ) {
                passphraseFromPicker = fromPicker
                pendingTabSpec = preparedSpec
                showPassphrasePrompt = true
            } else if (preparedSpec.usesRuntimeMultiplexer) {
                vm.initiateMultiplexerOpen(preparedSpec)
            } else {
                vm.openTab(preparedSpec)
            }
        }

        if (requiresVerification) {
            requireUserVerification(
                context = context,
                title = context.getString(R.string.verification_connect_title),
                subtitle = context.getString(R.string.verification_connect_subtitle),
            ) { result ->
                if (
                    result == VerificationResult.Success &&
                        lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)
                ) {
                    openOrPrompt(spec)
                }
            }
        } else {
            openOrPrompt(spec)
        }
    }

    val openAnotherSessionForCurrentHost: () -> Unit = {
        val currentHostId = activeTab?.spec?.hostId ?: hostId
        when {
            activeTab != null -> {
                vm.duplicateActiveTab()
                vm.selectConnectionTab(ConnectionTab.Terminal)
            }

            currentHostId != null -> {
                pickerScope.launch(Dispatchers.IO) {
                    val prepared = vm.prepareTabOpenForHost(currentHostId) ?: return@launch
                    withContext(Dispatchers.Main) {
                        openPreparedTab(prepared.spec, prepared.requiresVerification, false)
                    }
                }
            }

        }
    }
    val pickerCurrentHostId = activeTab?.spec?.hostId ?: hostId
    val pickerCurrentHostName =
        currentHostName ?: hosts.firstOrNull { it.id == pickerCurrentHostId }?.name
            ?: stringResource(R.string.terminal_current_host)
    val pickerOtherHosts =
        remember(hosts, pickerCurrentHostId) { hosts.filter { it.id != pickerCurrentHostId } }
    val openNewSessionForHost: (Long) -> Unit = { pickerHostId ->
        pickerScope.launch(Dispatchers.IO) {
            val prepared = vm.prepareTabOpenForHost(pickerHostId) ?: return@launch
            withContext(Dispatchers.Main) {
                openPreparedTab(prepared.spec, prepared.requiresVerification, false)
            }
        }
    }
    val newTabPicker: @Composable () -> Unit = {
        if (ui.showNewTabPicker) {
            NewTabHostPicker(
                currentHostName = pickerCurrentHostName,
                otherHosts = pickerOtherHosts,
                onCurrentHost = {
                    ui.showNewTabPicker = false
                    openAnotherSessionForCurrentHost()
                },
                onHostSelected = { pickerHostId ->
                    ui.showNewTabPicker = false
                    openNewSessionForHost(pickerHostId)
                },
                onDismiss = { ui.showNewTabPicker = false },
            )
        }
    }
    val tabStrip: @Composable () -> Unit = {
        TerminalTabStrip(
            tabs = tabs,
            activeTabId = activeTabId,
            onTabSelected = { id -> vm.selectTab(id) },
            onCloseTab = { id -> vm.closeTab(id) },
            onAddTab = { ui.showNewTabPicker = true },
            onOpenManager = { ui.showGlobalTabManager = true },
            onOpenHome = onOpenHome,
            onOpenSettings = onOpenSettings,
            newTabPicker = newTabPicker,
        )
    }
    val verticalTabStrip: @Composable () -> Unit = {
        TerminalVerticalTabStrip(
            tabs = tabs,
            activeTabId = activeTabId,
            onTabSelected = { id -> vm.selectTab(id) },
            onCloseTab = { id -> vm.closeTab(id) },
            onAddTab = { ui.showNewTabPicker = true },
            onOpenManager = { ui.showGlobalTabManager = true },
            onOpenHome = onOpenHome,
            onOpenSettings = onOpenSettings,
            newTabPicker = newTabPicker,
        )
    }

    var openTargetHandled by rememberSaveable { mutableStateOf(false) }
    var newConnectionHandled by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(hostId, openLocalShell, newConnection) {
        showPassphrasePrompt = false
        passphraseInput = ""
        pendingTabSpec = null
        passphraseFromPicker = false
        if (hostId == null || openLocalShell) return@LaunchedEffect
        vm.awaitTabsRestored()
        if (openTarget != null) {
            if (openTargetHandled) return@LaunchedEffect
            openTargetHandled = true
            if (!createTarget && vm.selectTabForTarget(hostId, openTarget) != null) return@LaunchedEffect
            val prepared = vm.prepareTabOpenForHost(hostId) ?: return@LaunchedEffect
            vm.refreshTailscaleStatus()
            openPreparedTab(prepared.spec.withTarget(openTarget, createTarget), false, false)
            return@LaunchedEffect
        }
        if (newConnection) {
            if (newConnectionHandled) return@LaunchedEffect
            newConnectionHandled = true
        } else {
            val existing = vm.selectTabForHost(hostId)
            if (existing != null) {
                return@LaunchedEffect
            }
        }
        val prepared = vm.prepareTabOpenForHost(hostId) ?: return@LaunchedEffect
        vm.refreshTailscaleStatus()
        // Biometric verification already happened in ApplicationNavController
        // before navigating to this route — skip the redundant re-prompt.
        openPreparedTab(prepared.spec, false, false)
    }

    // Strip mode: never auto-back from normal host-scoped empty state.
    // Local-shell routes still close when their local tab is gone.
    LaunchedEffect(hostId, hasTabsForHost, openLocalShell, tabMode) {
        if (openLocalShell) {
            if (hasTabsForHost) {
                hasSeenTabsForHost = true
            } else if (hasSeenTabsForHost) {
                onBack()
            }
            return@LaunchedEffect
        }
        if (tabMode == TerminalTabMode.Strip) return@LaunchedEffect
        if (hostId == null) return@LaunchedEffect
        if (hasTabsForHost) {
            hasSeenTabsForHost = true
        } else if (hasSeenTabsForHost) {
            onBack()
        }
    }

    LaunchedEffect(ui.showTabSheet, tabsForHost, activeTabId) {
        if (!ui.showTabSheet || tabsForHost.isEmpty()) return@LaunchedEffect
        val activeIndex = tabsForHost.indexOfFirst { it.id == activeTabId }
        ui.focusedTabIndex =
            if (activeIndex >= 0) activeIndex else ui.focusedTabIndex.coerceIn(0, tabsForHost.lastIndex)
    }

    LaunchedEffect(ui.showTabSheet, activeTab?.id) {
        if (ui.showTabSheet && activeTab?.spec?.usesRuntimeMultiplexer == true) {
            vm.listMultiplexerSessionsForCurrentHost()
        }
    }

    var previousActiveTabId by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(activeTabId, tabs) {
        val activeId = activeTabId ?: return@LaunchedEffect
        val previous = previousActiveTabId
        val split = ui.splitTabId
        if (split != null && (split == activeId || tabs.none { it.id == split })) {
            val splitWasActive = split == activeId
            ui.splitTabId =
                when {
                    previous != null && previous != activeId && tabs.any { it.id == previous } -> previous
                    splitWasActive -> tabs.firstOrNull { it.id != activeId }?.id
                    else -> null
                }
        }
        previousActiveTabId = activeId
    }

    LaunchedEffect(ui.showGlobalTabManager, activeTab?.id) {
        if (ui.showGlobalTabManager && activeTab?.spec?.usesRuntimeMultiplexer == true) {
            vm.listMultiplexerSessionsForCurrentHost()
        }
    }

    if (showPassphrasePrompt) {
        DuduDialog(
            title = stringResource(R.string.terminal_key_passphrase),
            confirmLabel = stringResource(R.string.dialog_confirm_connect),
            onConfirm = {
                val spec = pendingTabSpec
                showPassphrasePrompt = false
                if (spec != null) {
                    val preparedSpec = spec.copy(keyPassphrase = passphraseInput)
                    if (preparedSpec.usesRuntimeMultiplexer) {
                        vm.initiateMultiplexerOpen(preparedSpec)
                    } else {
                        vm.openTab(preparedSpec)
                    }
                }
                passphraseInput = ""
                pendingTabSpec = null
                passphraseFromPicker = false
            },
            onDismiss = {
                showPassphrasePrompt = false
                passphraseInput = ""
                pendingTabSpec = null
                if (!passphraseFromPicker) {
                    onBack()
                }
                passphraseFromPicker = false
            },
        ) {
            DuduTextField(
                value = passphraseInput,
                onValueChange = { passphraseInput = it },
                label = stringResource(R.string.field_passphrase),
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }

    fun showLocalShellFilesUnsupported() {
        val message = context.getString(R.string.terminal_files_unsupported)
        ui.localShellFilesMessage = message
        Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
    }

    val pendingQuickAction by AppQuickActionStore.pending.collectAsStateWithLifecycle()
    LaunchedEffect(pendingQuickAction, activeTabId, filesSupported) {
        val action = pendingQuickAction as? AppQuickAction.OpenFiles ?: return@LaunchedEffect
        if (activeTabId == null) return@LaunchedEffect
        AppQuickActionStore.consume(action)
        if (filesSupported) {
            vm.selectConnectionTab(ConnectionTab.Files)
        } else {
            showLocalShellFilesUnsupported()
        }
    }

    LaunchedEffect(filesSupported, selectedTab) {
        if (filesSupported) {
            ui.localShellFilesMessage = null
        }
        if (!filesSupported && selectedTab == ConnectionTab.Files) {
            vm.selectConnectionTab(ConnectionTab.Terminal)
        }
    }

    LaunchedEffect(sessionState.status, sessionState.error) {
        val previous = lastSessionStatus
        lastSessionStatus = sessionState.status
        if (sessionState.status == SessionStatus.Error && previous != SessionStatus.Error) {
            val message =
                sessionState.error ?: context.getString(R.string.terminal_connection_failed)
            Toast.makeText(context, message, Toast.LENGTH_LONG).show()
        }
    }

    hostKeyPrompt?.let { prompt -> HostKeyPromptDialog(prompt, vm::onHostKeyDecision) }

    val preflightError = multiplexerState.preflightError
    LaunchedEffect(preflightError) {
        if (preflightError != null) {
            Toast.makeText(context, preflightError, Toast.LENGTH_LONG).show()
        }
    }
    // sessionState here leaves the snapshot out (see TerminalViewModel.sessionChrome).
    val isReattaching = sessionState.status == SessionStatus.Connecting && hasSnapshot
    val displaySessionStatus =
        when {
            multiplexerState.preflightLoading -> SessionStatus.Connecting
            isReattaching -> SessionStatus.Connected
            else -> sessionState.status
        }
    val dismissMultiplexerLabel =
        if (multiplexerState.reconnectRecovery) {
            stringResource(R.string.action_dismiss)
        } else {
            stringResource(R.string.action_back)
        }
    when (displaySessionStatus) {
        SessionStatus.Disconnected,
        SessionStatus.Error -> {
            TerminalDisconnectedContent(
                isStrip = tabMode == TerminalTabMode.Strip,
                tabPlacement = tabPlacement,
                tabStrip = tabStrip,
                verticalTabStrip = verticalTabStrip,
                errorMessage = preflightError ?: sessionState.error,
                isMultiplexerPreflight = preflightError != null,
                dismissMultiplexerLabel = dismissMultiplexerLabel,
                showEmptyTabs = tabs.isEmpty(),
                onNewConnection = openAnotherSessionForCurrentHost,
                onRetryMultiplexer = vm::retryPendingMultiplexerOpen,
                onConnectWithoutMultiplexer = {
                    if (vm.connectPendingWithoutMultiplexer()) {
                        vm.selectConnectionTab(ConnectionTab.Terminal)
                    }
                },
                onBack = { vm.dismissMultiplexerRecovery(onBack) },
                onReconnect = vm::reconnect,
                onShareDiagnostics = { shareDiagnosticLog(context) },
                modifier = screenInsetsModifier,
            )
        }

        SessionStatus.Connecting -> {
            val hostLabel = if (multiplexerState.preflightLoading) {
                "${multiplexerState.preflightHostLabel ?: stringResource(R.string.terminal_unknown_server)}..."
            } else if (tabMode == TerminalTabMode.Strip) {
                activeTab?.spec?.tabLabel?.let { "$it..." } ?: "..."
            } else {
                activeTabForHost?.spec?.host?.let { "$it..." } ?: "..."
            }
            TerminalConnectingContent(
                isStrip = tabMode == TerminalTabMode.Strip,
                tabPlacement = tabPlacement,
                tabStrip = tabStrip,
                verticalTabStrip = verticalTabStrip,
                hostLabel = hostLabel,
                modifier = screenInsetsModifier,
            )
        }

        SessionStatus.Connected,
        SessionStatus.Reconnecting -> {
            val isReconnecting = sessionState.status == SessionStatus.Reconnecting
            if (hasSnapshot) {
                TerminalConnectedContent(
                    vm = vm,
                    ui = ui,
                    sessionState = sessionState,
                    tabs = tabs,
                    tabsForHost = tabsForHost,
                    activeTabId = activeTabId,
                    tabMode = tabMode,
                    tabPlacement = tabPlacement,
                    selectedTab = selectedTab,
                    filesSupported = filesSupported,
                    fileBrowserState = fileBrowserState,
                    ghosttyTheme = ghosttyTheme,
                    isDarkTheme = isDarkTheme,
                    multiplexerState = multiplexerState,
                    duduKeys = duduKeys,
                    accessoryLayout = accessoryLayout,
                    useSingleRowAccessoryBar = useSingleRowAccessoryBar,
                    accessoryBarOnlyWithKeyboard = accessoryBarOnlyWithKeyboard,
                    accessoryBarHidden = hideAccessoryBar,
                    onSetAccessoryBarHidden = settingsRepo::setHideAccessoryBar,
                    oneShotModifiers = accessoryOneShotModifiers,
                    customKeyGroups = currentTerminalCustomKeyGroups,
                    showCustomActionsFab = showCustomActionsFab,
                    disableAutocorrect = disableAutocorrect,
                    activeHostCount = activeHostCount,
                    currentHostName = currentHostName,
                    activeTabUsesMultiplexer = activeTab?.spec?.usesRuntimeMultiplexer == true,
                    hostProduction = activeHostStyle.production,
                    tabStrip = tabStrip,
                    verticalTabStrip = verticalTabStrip,
                    onNewConnection = openAnotherSessionForCurrentHost,
                    onShowLocalShellFilesUnsupported = { showLocalShellFilesUnsupported() },
                    onOpenSettings = onOpenSettings,
                    floatingToolboxEnabled = floatingToolboxEnabled,
                    floatingControlsMode = floatingControlsMode,
                    toolboxMode = toolboxMode,
                    floatingToolboxX = floatingToolboxX,
                    floatingToolboxY = floatingToolboxY,
                    toolboxOrder = toolboxOrder,
                    toolboxHiddenIds = toolboxHiddenIds,
                    onFloatingToolboxPositionChange = settingsRepo::setFloatingToolboxPosition,
                    onSetFloatingControlsMode = settingsRepo::setFloatingControlsMode,
                    tabStripHidden = tabStripHidden,
                    onTabStripHiddenChanged = settingsRepo::setTabStripHidden,
                    splitTabId = ui.splitTabId,
                    onSplitTabChanged = { ui.splitTabId = it },
                    modifier = screenInsetsModifier,
                )
            } else {
                val hostForMessage =
                    if (tabMode == TerminalTabMode.Strip) {
                        activeTab?.spec?.tabLabel?.let { " $it" } ?: ""
                    } else {
                        activeTabForHost?.spec?.host?.let { " $it" } ?: ""
                    }
                TerminalPreparingContent(
                    isStrip = tabMode == TerminalTabMode.Strip,
                    tabPlacement = tabPlacement,
                    tabStrip = tabStrip,
                    verticalTabStrip = verticalTabStrip,
                    isReconnecting = isReconnecting,
                    hostForMessage = hostForMessage,
                    modifier = screenInsetsModifier,
                )
            }
        }
    }

    BackHandler(enabled = ui.showSnippets) { ui.showSnippets = false }
    BackHandler(enabled = ui.showAgentInbox) { ui.showAgentInbox = false }
    BackHandler(enabled = ui.showPromptComposer) { ui.showPromptComposer = false }
    BackHandler(enabled = ui.pendingPasteText != null) { ui.pendingPasteText = null }
    BackHandler(enabled = ui.showQuickSelect) { ui.showQuickSelect = false }
    BackHandler(enabled = ui.showGitReview) { ui.showGitReview = false }
    BackHandler(enabled = ui.showClipboardHistory) { ui.showClipboardHistory = false }
    BackHandler(enabled = ui.showGlobalTabManager) { ui.showGlobalTabManager = false }

    // Strip mode overlays — hoisted outside the when block so they are
    // available from disconnected, error, connecting, and connected states.
    if (tabMode == TerminalTabMode.Strip) {
        TerminalTabManager(
            visible = ui.showGlobalTabManager,
            tabs = tabs,
            activeTabId = activeTabId,
            focusedTabIndex = ui.focusedTabIndex,
            onFocusedTabIndexChange = { ui.focusedTabIndex = it },
            onSelectTab = { id ->
                vm.selectTab(id)
                ui.showGlobalTabManager = false
            },
            onCloseTab = { id ->
                vm.closeTab(id)
            },
            onDuplicateTab = { id ->
                vm.duplicateTab(id)
            },
            onAddTab = openAnotherSessionForCurrentHost,
            onDismiss = { ui.showGlobalTabManager = false },
            onRenameTab = vm::renameTab,
            onSetTabColor = vm::setTabColor,
            onSetTabPinned = vm::setTabPinned,
            onSplitTab = { id ->
                if (id != activeTabId) ui.splitTabId = id
            },
            multiplexerEnabled = activeTab?.spec?.usesRuntimeMultiplexer == true,
            multiplexerActiveSession = activeTab?.spec?.multiplexerSessionName,
            multiplexerSessions = multiplexerState.sessions,
            multiplexerSessionsLoading = multiplexerState.sessionsLoading,
            multiplexerSessionsError = multiplexerState.sessionsError,
            onMultiplexerRefresh = vm::listMultiplexerSessionsForCurrentHost,
            onMultiplexerNew = vm::createNextMultiplexerSession,
            onMultiplexerAttach = { name ->
                vm.switchToMultiplexerSession(name, multiplexerState.sessionsSourceTabId)
            },
        )
    }
}
