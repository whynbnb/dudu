package me.whynbnb.dudu.ui.screens.Terminal

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import me.whynbnb.dudu.ui.terminal.TerminalCustomAction
import me.whynbnb.dudu.ui.terminal.TerminalSelection
import me.whynbnb.dudu.ui.terminal.TerminalSelectionState

@Stable
internal class TerminalScreenUiState(initialFontSizeSp: Float) {
    var selection by mutableStateOf<TerminalSelection?>(null)
    var selectionState by mutableStateOf<TerminalSelectionState?>(null)
    var showTabSheet by mutableStateOf(false)
    var showGlobalTabManager by mutableStateOf(false)
    var showNewTabPicker by mutableStateOf(false)
    var showClipboardHistory by mutableStateOf(false)
    var showSearch by mutableStateOf(false)
    var focusedTabIndex by mutableStateOf(0)
    var localShellFilesMessage by mutableStateOf<String?>(null)
    var terminalFontSizeSp by mutableStateOf(initialFontSizeSp)
    var fabFilteredActions by mutableStateOf<List<TerminalCustomAction>?>(null)
    var splitTabId by mutableStateOf<String?>(null)
    var showSnippets by mutableStateOf(false)
    var showAgentInbox by mutableStateOf(false)
    var showPromptComposer by mutableStateOf(false)
    var pendingPasteText by mutableStateOf<String?>(null)
    var showQuickSelect by mutableStateOf(false)
    var showGitReview by mutableStateOf(false)

    fun clearSelection() {
        selection = null
        selectionState = null
    }
}
