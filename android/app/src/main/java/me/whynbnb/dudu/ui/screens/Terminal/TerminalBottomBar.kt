package me.whynbnb.dudu.ui.screens.Terminal

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import me.whynbnb.dudu.service.terminal.TabSession
import me.whynbnb.dudu.ui.components.DuduText
import me.whynbnb.dudu.ui.screens.Files.ConnectionTab
import me.whynbnb.dudu.ui.terminal.AccessoryAction
import me.whynbnb.dudu.ui.terminal.DuduKeyBindings
import me.whynbnb.dudu.ui.terminal.KeyboardAccessoryBar
import me.whynbnb.dudu.ui.terminal.ModifierState
import me.whynbnb.dudu.ui.terminal.ResolvedAccessoryEntry
import me.whynbnb.dudu.ui.terminal.TerminalAccessoryDispatcher
import me.whynbnb.dudu.ui.terminal.TerminalInputView
import me.whynbnb.dudu.ui.terminal.TerminalSpecialKey
import me.whynbnb.dudu.ui.theme.DuduColors
import me.whynbnb.dudu.ui.theme.DuduTypography

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun TerminalBottomBar(
    hostName: String?,
    showHostName: Boolean,
    localShellFilesMessage: String?,
    accessoryLayout: List<ResolvedAccessoryEntry>,
    modifierState: ModifierState,
    onAccessoryAction: (AccessoryAction) -> Unit,
    onOpenSettings: () -> Unit,
    onDuduKey: () -> Unit,
    duduKeyActive: Boolean,
    onOpenFiles: () -> Unit,
    useSingleRow: Boolean,
    onlyWithKeyboard: Boolean,
    onCollapseAccessoryBar: (() -> Unit)? = null,
) {
    val colors = DuduColors.current
    val typography = DuduTypography.current

    if (showHostName && hostName != null) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
            horizontalArrangement = Arrangement.End,
        ) {
            DuduText(
                text = hostName,
                style = typography.labelSmall,
                color = colors.textMuted,
            )
        }
    }
    localShellFilesMessage?.let { message ->
        DuduText(
            text = message,
            style = typography.labelSmall,
            color = colors.textSecondary,
            modifier =
                Modifier.fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 4.dp)
                    .semantics { liveRegion = LiveRegionMode.Polite },
        )
    }
    if (onlyWithKeyboard && !WindowInsets.isImeVisible) {
        return
    }
    KeyboardAccessoryBar(
        entries = accessoryLayout,
        modifierState = modifierState,
        onAction = onAccessoryAction,
        onSettings = onOpenSettings,
        onDuduKey = onDuduKey,
        duduKeyActive = duduKeyActive,
        onOpenFiles = onOpenFiles,
        onCollapse = onCollapseAccessoryBar,
        useSingleRow = useSingleRow,
        modifier = Modifier.padding(bottom = 2.dp),
    )
}

@Composable
internal fun TerminalCommandPaletteSheet(
    vm: TerminalViewModel,
    ui: TerminalScreenUiState,
    duduKeys: DuduKeyBindings,
    modifierState: ModifierState,
    onModifierStateChange: (ModifierState) -> Unit,
    inputViewRef: MutableState<TerminalInputView?>,
    tabsForHost: List<TabSession>,
    activeTabId: String?,
    accessoryLayout: List<ResolvedAccessoryEntry>,
    useSingleRowAccessoryBar: Boolean,
    filesSupported: Boolean,
    onShowLocalShellFilesUnsupported: () -> Unit,
    onOpenSettings: () -> Unit,
    multiplexerEnabled: Boolean,
    multiplexerState: MultiplexerUiState,
    onPaste: () -> Unit,
) {
    val paletteAccessoryAction: (AccessoryAction) -> Unit = { action ->
        if (
            !(action is AccessoryAction.SendText &&
                duduKeys.handleText(action.text))
        ) {
            if (duduKeys.isPrefixActive) {
                duduKeys.reset()
            }
            val preDispatchModifierState = modifierState
            val result =
                TerminalAccessoryDispatcher.dispatch(action, preDispatchModifierState)
            // Keys that only steer the palette never reach the terminal, so they leave one-shot modifiers armed.
            val steersPalette =
                when (result.specialKey) {
                    TerminalSpecialKey.Left,
                    TerminalSpecialKey.Up,
                    TerminalSpecialKey.Right,
                    TerminalSpecialKey.Down,
                    TerminalSpecialKey.Enter,
                    TerminalSpecialKey.Escape -> true
                    else -> false
                }
            onModifierStateChange(if (steersPalette) preDispatchModifierState else result.modifierState)

            if (result.suppressImeInput) {
                inputViewRef.value?.armInputSuppression(action.toString())
            }

            when (result.specialKey) {
                TerminalSpecialKey.Left,
                TerminalSpecialKey.Up -> {
                    if (tabsForHost.isNotEmpty())
                        ui.focusedTabIndex =
                            (ui.focusedTabIndex - 1).mod(tabsForHost.size)
                }
                TerminalSpecialKey.Right,
                TerminalSpecialKey.Down -> {
                    if (tabsForHost.isNotEmpty())
                        ui.focusedTabIndex =
                            (ui.focusedTabIndex + 1).mod(tabsForHost.size)
                }
                TerminalSpecialKey.Enter -> {
                    tabsForHost.getOrNull(ui.focusedTabIndex)?.let {
                        vm.selectTab(it.id)
                        ui.showTabSheet = false
                    }
                }
                TerminalSpecialKey.Escape -> {
                    ui.showTabSheet = false
                }
                else -> {
                    result.specialKey?.let { key ->
                        vm.onSpecialKeyInput(key, result.specialKeyMods)
                    }
                    result.text?.let { text ->
                        if (!duduKeys.handleText(text)) {
                            vm.onTextInput(text)
                        }
                    }
                }
            }

            if (result.shouldPaste) {
                onPaste()
            }
        }
    }
    CommandPalette(
        tabs = tabsForHost,
        activeTabId = activeTabId,
        focusedTabIndex = ui.focusedTabIndex,
        onFocusedTabIndexChange = { ui.focusedTabIndex = it },
        accessoryEntries = accessoryLayout,
        accessoryModifierState = modifierState,
        onAccessoryAction = paletteAccessoryAction,
        onDuduKey = { duduKeys.togglePrefix() },
        duduKeyActive = duduKeys.isPrefixActive,
        onOpenFiles = {
            if (filesSupported) {
                vm.selectConnectionTab(ConnectionTab.Files)
                ui.showTabSheet = false
            } else {
                onShowLocalShellFilesUnsupported()
            }
        },
        onOpenSettings = onOpenSettings,
        useSingleRowAccessoryBar = useSingleRowAccessoryBar,
        onSelectTab = {
            vm.selectTab(it)
            ui.showTabSheet = false
        },
        onCloseTab = vm::closeTab,
        onAddTab = {
            vm.duplicateActiveTab()
            ui.showTabSheet = false
        },
        onDismiss = { ui.showTabSheet = false },
        onRenameTab = vm::renameTab,
        onSetTabColor = vm::setTabColor,
        onSetTabPinned = vm::setTabPinned,
        onSplitTab = { id ->
            if (id != activeTabId) ui.splitTabId = id
        },
        multiplexerEnabled = multiplexerEnabled,
        multiplexerActiveSession =
            tabsForHost.firstOrNull { it.id == activeTabId }?.spec?.multiplexerSessionName,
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
