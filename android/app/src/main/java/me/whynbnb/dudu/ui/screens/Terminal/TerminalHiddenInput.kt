package me.whynbnb.dudu.ui.screens.Terminal

import android.view.inputmethod.InputMethodManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import me.whynbnb.dudu.service.terminal.TabSession
import me.whynbnb.dudu.ui.screens.Files.ConnectionTab
import me.whynbnb.dudu.ui.terminal.DuduKeyBindings
import me.whynbnb.dudu.ui.terminal.GhosttyKeyAction
import me.whynbnb.dudu.ui.terminal.ModifierState
import me.whynbnb.dudu.ui.terminal.TerminalInputView
import me.whynbnb.dudu.ui.terminal.TerminalSpecialKey

@Composable
internal fun TerminalHiddenInput(
    inputViewRef: MutableState<TerminalInputView?>,
    inputMethodManager: InputMethodManager?,
    disableAutocorrect: Boolean,
    onText: (String) -> Unit,
    onKey: (key: Int, codepoint: Int, mods: Int, action: Int, charCode: Int) -> Unit,
    onFocusChanged: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val currentOnText = rememberUpdatedState(onText)
    val currentOnKey = rememberUpdatedState(onKey)
    val currentOnFocusChanged = rememberUpdatedState(onFocusChanged)
    AndroidView(
        modifier = modifier,
        factory = { viewContext ->
            TerminalInputView(viewContext)
                .apply {
                    onTerminalText = { text -> currentOnText.value(text) }
                    onTerminalKey = { key, codepoint, mods, action, charCode ->
                        currentOnKey.value(key, codepoint, mods, action, charCode)
                    }
                    setOnFocusChangeListener { _, hasFocus ->
                        currentOnFocusChanged.value(hasFocus)
                        if (hasFocus) {
                            showKeyboard(inputMethodManager)
                        }
                    }
                }
                .also { view -> inputViewRef.value = view }
        },
        update = { view ->
            if (inputViewRef.value == null) {
                inputViewRef.value = view
            }
            view.disableAutocorrect = disableAutocorrect
        },
    )
}

/** Returns true when the key was forwarded to the terminal rather than consumed by an overlay. */
internal fun handleTerminalKey(
    key: Int,
    codepoint: Int,
    mods: Int,
    action: Int,
    charCode: Int,
    ui: TerminalScreenUiState,
    tabs: List<TabSession>,
    tabsForHost: List<TabSession>,
    tabMode: TerminalTabMode,
    duduKeys: DuduKeyBindings,
    modifierState: ModifierState,
    vm: TerminalViewModel,
): Boolean {
    var shouldForwardToTerminal = true
    if (ui.showClipboardHistory) {
        if (action == GhosttyKeyAction.Press && key == TerminalSpecialKey.Escape.engineKey) {
            ui.showClipboardHistory = false
        }
        return false
    }
    val overlayOpen = ui.showTabSheet || ui.showGlobalTabManager
    val overlayTabs = if (ui.showGlobalTabManager) tabs else tabsForHost
    if (
        overlayOpen &&
            overlayTabs.isEmpty() &&
            action == GhosttyKeyAction.Press &&
            key == TerminalSpecialKey.Escape.engineKey
    ) {
        ui.showTabSheet = false
        ui.showGlobalTabManager = false
        shouldForwardToTerminal = false
    } else if (overlayOpen && overlayTabs.isNotEmpty()) {
        var consumedByTabSwitcher = true
        val isPress =
            action == GhosttyKeyAction.Press
        if (isPress && duduKeys.isPrefixActive) {
            when (
                codepoint.toChar().lowercaseChar()
            ) {
                'n' -> {
                    vm.duplicateActiveTab()
                    vm.selectConnectionTab(
                        ConnectionTab.Terminal
                    )
                    ui.showTabSheet = false
                    ui.showGlobalTabManager = false
                }
                't' -> {
                    if (tabMode == TerminalTabMode.Strip) {
                        ui.showGlobalTabManager = true
                    } else {
                        ui.showTabSheet = true
                    }
                }
                else -> {}
            }
            duduKeys.reset()
            shouldForwardToTerminal = false
            consumedByTabSwitcher = true
        }
        if (isPress) {
            when (key) {
                TerminalSpecialKey.Left.engineKey,
                TerminalSpecialKey.Up.engineKey ->
                    ui.focusedTabIndex =
                        (ui.focusedTabIndex - 1).mod(
                            overlayTabs.size
                        )

                TerminalSpecialKey.Right.engineKey,
                TerminalSpecialKey.Down.engineKey ->
                    ui.focusedTabIndex =
                        (ui.focusedTabIndex + 1).mod(
                            overlayTabs.size
                        )

                TerminalSpecialKey.Enter
                    .engineKey -> {
                    overlayTabs
                        .getOrNull(ui.focusedTabIndex)
                        ?.let {
                            vm.selectTab(it.id)
                            ui.showTabSheet = false
                            ui.showGlobalTabManager = false
                        }
                }

                TerminalSpecialKey.Escape
                    .engineKey -> {
                    ui.showTabSheet = false
                    ui.showGlobalTabManager = false
                }

                else ->
                    consumedByTabSwitcher = false
            }
        }
        if (consumedByTabSwitcher) {
            shouldForwardToTerminal = false
        }
    }
    if (shouldForwardToTerminal) {
        val mergedMods =
            mods or modifierState.terminalMods()
        vm.onHardwareKey(
            key,
            codepoint,
            mergedMods,
            action,
            charCode,
        )
    }
    return shouldForwardToTerminal
}
