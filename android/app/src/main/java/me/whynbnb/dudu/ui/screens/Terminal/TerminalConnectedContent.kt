package me.whynbnb.dudu.ui.screens.Terminal

import android.content.ClipData
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import android.media.AudioManager
import android.media.ToneGenerator
import android.content.ClipDescription
import android.content.ClipboardManager
import android.view.inputmethod.InputMethodManager
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.imePadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import me.whynbnb.dudu.R
import me.whynbnb.dudu.data.repository.ClipboardHistoryRepository
import me.whynbnb.dudu.data.repository.SettingsRepository
import me.whynbnb.dudu.service.terminal.SessionState
import me.whynbnb.dudu.service.terminal.SessionStatus
import me.whynbnb.dudu.service.clipboard.ClipboardAutoClear
import me.whynbnb.dudu.service.terminal.TabSession
import me.whynbnb.dudu.ui.screens.Files.ConnectionTab
import me.whynbnb.dudu.ui.screens.Files.FileBrowserUiState
import me.whynbnb.dudu.ui.terminal.AccessoryAction
import me.whynbnb.dudu.ui.terminal.CommandSnippet
import me.whynbnb.dudu.ui.terminal.CommandSnippetTemplate
import me.whynbnb.dudu.ui.terminal.CustomActionModifier
import me.whynbnb.dudu.ui.terminal.DuduKeyBindings
import me.whynbnb.dudu.ui.terminal.ModifierState
import me.whynbnb.dudu.ui.terminal.ResolvedAccessoryEntry
import me.whynbnb.dudu.ui.terminal.TerminalAccessoryDispatcher
import me.whynbnb.dudu.ui.terminal.TerminalCustomAction
import me.whynbnb.dudu.ui.terminal.TerminalCustomKeyGroup
import me.whynbnb.dudu.ui.terminal.TerminalInputView
import me.whynbnb.dudu.ui.terminal.TerminalSpecialKey
import me.whynbnb.dudu.ui.terminal.decodeCustomActionValue
import me.whynbnb.dudu.ui.terminal.modifierStateForCustomAction
import me.whynbnb.dudu.ui.theme.DuduColors
import me.whynbnb.dudu.ui.theme.GhosttyTheme
import me.whynbnb.dudu.ui.theme.toRgbIntArray
import me.whynbnb.dudu.ui.theme.toTerminalPaletteBytes
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
internal fun TerminalConnectedContent(
    vm: TerminalViewModel,
    ui: TerminalScreenUiState,
    sessionState: SessionState,
    tabs: List<TabSession>,
    tabsForHost: List<TabSession>,
    activeTabId: String?,
    tabMode: TerminalTabMode,
    tabPlacement: TerminalTabPlacement,
    selectedTab: ConnectionTab,
    filesSupported: Boolean,
    fileBrowserState: FileBrowserUiState,
    ghosttyTheme: GhosttyTheme?,
    isDarkTheme: Boolean,
    multiplexerState: MultiplexerUiState,
    duduKeys: DuduKeyBindings,
    accessoryLayout: List<ResolvedAccessoryEntry>,
    useSingleRowAccessoryBar: Boolean,
    accessoryBarOnlyWithKeyboard: Boolean,
    accessoryBarHidden: Boolean,
    onSetAccessoryBarHidden: (Boolean) -> Unit,
    oneShotModifiers: Boolean,
    customKeyGroups: List<TerminalCustomKeyGroup>,
    showCustomActionsFab: Boolean,
    disableAutocorrect: Boolean,
    activeHostCount: Int,
    currentHostName: String?,
    activeTabUsesMultiplexer: Boolean,
    hostProduction: Boolean = false,
    tabStrip: @Composable () -> Unit,
    verticalTabStrip: @Composable () -> Unit = tabStrip,
    onNewConnection: () -> Unit,
    onShowLocalShellFilesUnsupported: () -> Unit,
    onOpenSettings: () -> Unit,
    floatingToolboxEnabled: Boolean,
    floatingControlsMode: Boolean,
    toolboxMode: TerminalToolboxMode = TerminalToolboxMode.Floating,
    floatingToolboxX: Float,
    floatingToolboxY: Float,
    toolboxOrder: List<String> = TerminalToolboxStore.defaultOrder,
    toolboxHiddenIds: Set<String> = emptySet(),
    onFloatingToolboxPositionChange: (Float, Float) -> Unit,
    onSetFloatingControlsMode: (Boolean) -> Unit,
    tabStripHidden: Boolean,
    onTabStripHiddenChanged: (Boolean) -> Unit,
    splitTabId: String? = null,
    onSplitTabChanged: (String?) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val colors = DuduColors.current
    val uiScope = rememberCoroutineScope()
    var modifierState by remember(oneShotModifiers) { mutableStateOf(ModifierState(oneShot = oneShotModifiers)) }
    val inputViewRef = remember { mutableStateOf<TerminalInputView?>(null) }
    var menuSize by remember { mutableStateOf(IntSize.Zero) }
    val clipboard = remember {
        context.getSystemService(ClipboardManager::class.java)
    }
    val settingsRepo = remember(context) { SettingsRepository.getInstance(context) }
    val clipboardHistoryRepo = remember(context) { ClipboardHistoryRepository.getInstance(context) }
    val clipboardHistoryEnabled by settingsRepo.clipboardHistoryEnabled.collectAsStateWithLifecycle()
    val commandSnippets by settingsRepo.commandSnippets.collectAsStateWithLifecycle()
    val promptHistory by settingsRepo.promptHistory.collectAsStateWithLifecycle()
    val agentAttention by vm.agentAttention.collectAsStateWithLifecycle()
    val gitReview by vm.gitReview.collectAsStateWithLifecycle()
    val broadcastEnabled by vm.broadcastEnabled.collectAsStateWithLifecycle()
    var quickSelectItems by remember { mutableStateOf<List<QuickSelectItem>>(emptyList()) }
    var pendingSnippetPrompt by remember { mutableStateOf<PendingSnippetPrompt?>(null) }
    val bellVibrateEnabled by settingsRepo.bellVibrateEnabled.collectAsStateWithLifecycle()
    val bellSoundEnabled by settingsRepo.bellSoundEnabled.collectAsStateWithLifecycle()
    val bellTone =
        remember {
            runCatching { ToneGenerator(AudioManager.STREAM_NOTIFICATION, 60) }.getOrNull()
        }
    DisposableEffect(bellTone) {
        onDispose { bellTone?.release() }
    }
    val clipboardHistory by clipboardHistoryRepo.entries.collectAsStateWithLifecycle()
    val recordingTabIds by vm.recordingTabIds.collectAsStateWithLifecycle()
    val activeTabRecording = activeTabId != null && activeTabId in recordingTabIds
    LaunchedEffect(ui.showGitReview) {
        if (ui.showGitReview) vm.refreshGitReview()
    }
    fun toggleTranscript() {
        val tabId = activeTabId ?: return
        if (tabId in recordingTabIds) {
            val file = vm.stopTranscript(tabId)
            if (file != null && file.exists() && file.length() > 0) {
                runCatching {
                    val uri =
                        FileProvider.getUriForFile(
                            context,
                            "${context.packageName}.fileprovider",
                            file,
                        )
                    val share =
                        Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_STREAM, uri)
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                    context.startActivity(
                        Intent.createChooser(
                            share,
                            context.getString(R.string.terminal_transcript_share_title),
                        )
                    )
                }.onFailure {
                    Toast.makeText(
                        context,
                        context.getString(R.string.terminal_transcript_share_failed),
                        Toast.LENGTH_SHORT,
                    ).show()
                }
            } else {
                Toast.makeText(
                    context,
                    context.getString(R.string.terminal_transcript_empty),
                    Toast.LENGTH_SHORT,
                ).show()
            }
        } else {
            val file = vm.startTranscript(tabId)
            Toast.makeText(
                context,
                context.getString(
                    if (file != null) R.string.terminal_transcript_started
                    else R.string.terminal_transcript_failed
                ),
                Toast.LENGTH_SHORT,
            ).show()
        }
    }
    var currentClipboardText by remember { mutableStateOf<String?>(null) }
    val tabLabels = rememberTerminalTabLabels(tabs)
    val splitTab =
        remember(tabs, splitTabId, activeTabId) {
            tabs.firstOrNull { it.id == splitTabId && it.id != activeTabId }
        }
    var splitRatio by rememberSaveable { mutableFloatStateOf(0.5f) }
    var filesSplitRatio by rememberSaveable { mutableFloatStateOf(0.55f) }
    val tabItems =
        remember(tabs, tabLabels) {
            tabs.mapIndexed { index, tab -> FloatingTabItem(tab.id, tabLabels[index]) }
        }
    val effectiveTabStripHidden = tabStripHidden && floatingToolboxEnabled
    var toolboxPanelExpanded by remember { mutableStateOf(false) }
    LaunchedEffect(ui.fabFilteredActions) {
        if (ui.fabFilteredActions != null) {
            toolboxPanelExpanded = true
        }
    }
    LaunchedEffect(sessionState.handle, activeTabId) {
        ui.clearSelection()
        menuSize = IntSize.Zero
    }

    fun commitPasteText(text: String, submit: Boolean = false) {
        if (text.isEmpty()) return
        vm.onPasteText(modifierState.applyToText(text))
        modifierState = modifierState.consumeOneShot()
        if (submit) {
            vm.onSpecialKeyInput(TerminalSpecialKey.Enter, 0)
        }
        ui.clearSelection()
    }

    fun openPasteEditor(text: String) {
        if (text.isEmpty()) return
        ui.pendingPasteText = text
    }

    fun pasteText(text: String): Boolean {
        if (text.isEmpty()) return false
        if (PasteEditorPolicy.isMultiline(text)) {
            openPasteEditor(text)
            return true
        }
        commitPasteText(text)
        return true
    }

    fun pasteClipboard(): Boolean {
        val clip = clipboard?.primaryClip
        if (clip == null || clip.itemCount == 0) {
            return false
        }
        return pasteText(clip.getItemAt(0).coerceToText(context).toString())
    }

    val openClipboardOrPaste: () -> Unit = {
        if (clipboardHistoryEnabled) {
            ui.showClipboardHistory = true
        } else {
            pasteClipboard()
        }
    }

    val transfers = rememberTerminalFileTransfers(vm)
    val inputMethodManager = remember {
        context.getSystemService(InputMethodManager::class.java)
    }
    val requestInputFocus: () -> Unit = {
        inputViewRef.value?.let { view -> view.showKeyboard(inputMethodManager) }
    }

    suspend fun uploadAttachmentAndInsertPath(bytes: ByteArray, fileName: String) {
        val path =
            runCatching { vm.uploadAttachmentToActiveTab(bytes, fileName) }.getOrNull()
        if (path.isNullOrBlank()) {
            Toast.makeText(
                context,
                context.getString(R.string.terminal_attachment_failed),
                Toast.LENGTH_SHORT,
            ).show()
            return
        }
        vm.onTextInput(vm.quotedRemotePath(path) + " ")
        requestInputFocus()
        Toast.makeText(
            context,
            context.getString(R.string.terminal_attachment_uploaded, path),
            Toast.LENGTH_SHORT,
        ).show()
    }

    fun readUriBytes(uri: Uri): ByteArray? =
        runCatching { context.contentResolver.openInputStream(uri)?.use { it.readBytes() } }
            .getOrNull()

    fun displayNameFor(uri: Uri): String {
        val name =
            runCatching {
                context.contentResolver
                    .query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                    ?.use { cursor ->
                        if (cursor.moveToFirst()) cursor.getString(0) else null
                    }
            }
                .getOrNull()
        return name?.takeIf { it.isNotBlank() } ?: "attachment_${System.currentTimeMillis()}"
    }

    val attachFileLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
            if (uri == null) return@rememberLauncherForActivityResult
            uiScope.launch {
                val bytes =
                    withContext(Dispatchers.IO) { readUriBytes(uri) }
                if (bytes == null || bytes.isEmpty()) {
                    Toast.makeText(
                        context,
                        context.getString(R.string.terminal_attachment_failed),
                        Toast.LENGTH_SHORT,
                    ).show()
                } else {
                    uploadAttachmentAndInsertPath(bytes, displayNameFor(uri))
                }
            }
        }

    val pasteClipboardImage: () -> Unit = {
        val clip =
            runCatching { clipboard?.takeIf { it.hasPrimaryClip() }?.primaryClip }.getOrNull()
        val item = clip?.takeIf { it.itemCount > 0 }?.getItemAt(0)
        val uri = item?.uri
        val mime =
            clip?.description?.getMimeType(0)
                ?: uri?.let { runCatching { context.contentResolver.getType(it) }.getOrNull() }
                ?: "image/png"
        if (uri == null || !mime.startsWith("image/")) {
            Toast.makeText(
                context,
                context.getString(R.string.terminal_attachment_no_image),
                Toast.LENGTH_SHORT,
            ).show()
        } else {
            uiScope.launch {
                val bytes = withContext(Dispatchers.IO) { readUriBytes(uri) }
                if (bytes == null || bytes.isEmpty()) {
                    Toast.makeText(
                        context,
                        context.getString(R.string.terminal_attachment_failed),
                        Toast.LENGTH_SHORT,
                    ).show()
                } else {
                    val extension =
                        when (mime.lowercase()) {
                            "image/jpeg" -> "jpg"
                            "image/webp" -> "webp"
                            "image/gif" -> "gif"
                            else -> "png"
                        }
                    uploadAttachmentAndInsertPath(
                        bytes,
                        "pasted_image_${System.currentTimeMillis()}.$extension",
                    )
                }
            }
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        LaunchedEffect(ghosttyTheme, colors, isDarkTheme) {
            vm.onColorSchemeChanged(isDarkTheme)
            vm.onDefaultColorsChanged(
                fg =
                    ghosttyTheme?.foreground?.toRgbIntArray()
                        ?: colors.textPrimary.toRgbIntArray(),
                bg =
                    ghosttyTheme?.background?.toRgbIntArray()
                        ?: colors.background.toRgbIntArray(),
                cursor =
                    ghosttyTheme?.cursorColor?.toRgbIntArray()
                        ?: colors.accent.toRgbIntArray(),
                palette = ghosttyTheme?.toTerminalPaletteBytes(),
            )
        }

        LaunchedEffect(sessionState.bellCount) {
            if (sessionState.bellCount > 0) {
                if (bellVibrateEnabled) {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                }
                if (bellSoundEnabled) {
                    runCatching { bellTone?.startTone(ToneGenerator.TONE_PROP_BEEP, 120) }
                }
            }
        }

        var hasClipboardText by remember { mutableStateOf(false) }
        LaunchedEffect(clipboard) {
            fun check() {
                val clip =
                    try {
                        clipboard?.takeIf { it.hasPrimaryClip() }?.primaryClip
                    } catch (_: SecurityException) {
                        null
                    }
                val text =
                    try {
                        clip?.takeIf { it.itemCount > 0 }
                            ?.getItemAt(0)
                            ?.coerceToText(context)
                            ?.toString()
                            ?.takeIf { it.isNotEmpty() }
                    } catch (_: SecurityException) {
                        null
                    }
                hasClipboardText = text != null
                currentClipboardText = text
                if (text != null) {
                    val sensitive =
                        clip?.description?.extras?.getBoolean(
                            ClipDescription.EXTRA_IS_SENSITIVE,
                            false,
                        ) == true
                    if (!sensitive) {
                        clipboardHistoryRepo.record(text)
                    }
                }
            }
            check()
            val listener = ClipboardManager.OnPrimaryClipChangedListener { check() }
            clipboard?.addPrimaryClipChangedListener(listener)
            try {
                awaitCancellation()
            } finally {
                clipboard?.removePrimaryClipChangedListener(listener)
            }
        }

        fun dispatchAccessoryAction(action: AccessoryAction) {
            if (
                action is AccessoryAction.SendText && duduKeys.handleText(action.text)
            ) {
                return
            }
            if (duduKeys.isPrefixActive) {
                duduKeys.reset()
            }
            val currentModifierState = modifierState
            val result =
                TerminalAccessoryDispatcher.dispatch(action, currentModifierState)
            modifierState = result.modifierState

            if (result.suppressImeInput) {
                inputViewRef.value?.armInputSuppression(action.toString())
            }

            result.specialKey?.let { key ->
                vm.onSpecialKeyInput(key, result.specialKeyMods)
            }

            result.text?.let { text -> vm.onTextInput(text) }

            if (result.shouldPaste) {
                openClipboardOrPaste()
            }
        }

        fun dispatchCustomAction(action: TerminalCustomAction) {
            val decoded = decodeCustomActionValue(action.payload)
            val rawText =
                decoded.text +
                    if (CustomActionModifier.Enter in decoded.modifiers) "\n" else ""
            val actionModifierState = modifierStateForCustomAction(decoded.modifiers)
            vm.dispatchTextWithModifierState(rawText, actionModifierState)
            requestInputFocus()
        }

        fun copySelection() {
            val text = ui.selectionState?.text ?: return
            ClipboardAutoClear.setPrimaryClip(
                context,
                context.getString(R.string.terminal_clipboard_selection_label),
                text,
            )
            clipboardHistoryRepo.record(text)
            Toast.makeText(
                    context,
                    context.getString(R.string.terminal_copied_selection),
                    Toast.LENGTH_SHORT,
                )
                .show()
            ui.clearSelection()
        }


        LaunchedEffect(Unit) {
            requestInputFocus()
            vm.onFocusChanged(true)
        }
        val bottomBarContent: @Composable () -> Unit = {
            TerminalBottomBar(
                hostName = currentHostName,
                showHostName = activeHostCount > 1,
                localShellFilesMessage = ui.localShellFilesMessage,
                accessoryLayout = accessoryLayout,
                modifierState = modifierState,
                onAccessoryAction = ::dispatchAccessoryAction,
                onOpenSettings = onOpenSettings,
                onDuduKey = {
                    duduKeys.togglePrefix()
                    requestInputFocus()
                },
                duduKeyActive = duduKeys.isPrefixActive,
                onOpenFiles = {
                    if (filesSupported) {
                        vm.selectConnectionTab(ConnectionTab.Files)
                    } else {
                        onShowLocalShellFilesUnsupported()
                    }
                },
                useSingleRow = useSingleRowAccessoryBar,
                onlyWithKeyboard = accessoryBarOnlyWithKeyboard,
                onCollapseAccessoryBar = { onSetAccessoryBarHidden(true) },
            )
        }
        val terminalViewport: @Composable (Modifier) -> Unit = { viewportModifier ->
            TerminalViewport(
                vm = vm,
                ui = ui,
                sessionState = sessionState,
                ghosttyTheme = ghosttyTheme,
                isReconnecting = sessionState.status == SessionStatus.Reconnecting,
                duplicateLoading = multiplexerState.duplicateLoading,
                tabs = tabs,
                tabsForHost = tabsForHost,
                tabMode = tabMode,
                duduKeys = duduKeys,
                currentModifierState = { modifierState },
                onModifierUsed = { modifierState = modifierState.consumeOneShot() },
                inputViewRef = inputViewRef,
                inputMethodManager = inputMethodManager,
                disableAutocorrect = disableAutocorrect,
                menuSize = menuSize,
                onMenuSizeChange = { menuSize = it },
                hasClipboardText = hasClipboardText,
                onCopySelection = ::copySelection,
                onPaste = openClipboardOrPaste,
                requestInputFocus = requestInputFocus,
                broadcastEnabled = broadcastEnabled,
                hostProduction = hostProduction,
                modifier = viewportModifier,
            )
        }
        val filesPane: @Composable (Modifier) -> Unit = { filesModifier ->
            TerminalFilesPane(
                vm = vm,
                state = fileBrowserState,
                transfers = transfers,
                activeTabId = activeTabId,
                clipboard = clipboard,
                modifier = filesModifier,
            )
        }
        val content: @Composable (Modifier) -> Unit = { contentModifier ->
            if (tabMode == TerminalTabMode.Strip && tabs.isEmpty()) {
                Box(
                    modifier = contentModifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center,
                ) {
                    TerminalEmptyTabsMessage(onNewConnection)
                }
            } else if (selectedTab == ConnectionTab.Terminal && splitTab != null) {
                BoxWithConstraints(modifier = contentModifier) {
                    if (maxWidth >= 840.dp) {
                        val widthPx =
                            with(LocalDensity.current) { maxWidth.toPx() }.coerceAtLeast(1f)
                        Row(modifier = Modifier.fillMaxSize()) {
                            Box(modifier = Modifier.weight(splitRatio).fillMaxHeight()) {
                                terminalViewport(Modifier.fillMaxSize())
                            }
                            ResizableSplitDivider(
                                description = stringResource(R.string.terminal_split_resize),
                                onDrag = { delta ->
                                    splitRatio =
                                        (splitRatio + delta / widthPx).coerceIn(0.25f, 0.75f)
                                },
                            )
                            Box(modifier = Modifier.weight(1f - splitRatio).fillMaxHeight()) {
                                val splitLabel =
                                    tabLabels.getOrNull(tabs.indexOfFirst { it.id == splitTab.id })
                                        ?: terminalTabDisplayLabel(splitTab)
                                TerminalMirrorPane(
                                    tab = splitTab,
                                    label = splitLabel,
                                    ghosttyTheme = ghosttyTheme,
                                    fontSizeSp = ui.terminalFontSizeSp,
                                    onTap = {
                                        val previous = activeTabId
                                        if (previous != null) onSplitTabChanged(previous)
                                        vm.selectTab(splitTab.id)
                                    },
                                    onClose = { onSplitTabChanged(null) },
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }
                        }
                    } else {
                        terminalViewport(contentModifier)
                    }
                }
            } else if (selectedTab == ConnectionTab.Files && filesSupported) {
                BoxWithConstraints(modifier = contentModifier) {
                    if (maxWidth >= 840.dp) {
                        val widthPx =
                            with(LocalDensity.current) { maxWidth.toPx() }.coerceAtLeast(1f)
                        Row(modifier = Modifier.fillMaxSize()) {
                            Box(modifier = Modifier.weight(filesSplitRatio).fillMaxHeight()) {
                                terminalViewport(Modifier.fillMaxSize())
                            }
                            ResizableSplitDivider(
                                description = stringResource(R.string.terminal_split_resize),
                                onDrag = { delta ->
                                    filesSplitRatio =
                                        (filesSplitRatio + delta / widthPx).coerceIn(0.25f, 0.75f)
                                },
                            )
                            Box(modifier = Modifier.weight(1f - filesSplitRatio).fillMaxHeight()) {
                                filesPane(Modifier.fillMaxSize())
                            }
                        }
                    } else {
                        filesPane(Modifier.fillMaxSize())
                    }
                }
            } else {
                terminalViewport(contentModifier)
            }
        }
        val toolboxActions =
            TerminalToolboxActions(
                tabItems = tabItems,
                activeTabId = activeTabId,
                tabStripVisible = tabMode == TerminalTabMode.Strip && !effectiveTabStripHidden,
                showTabStripToggle = tabMode == TerminalTabMode.Strip,
                onSetTabStripHidden = onTabStripHiddenChanged,
                onSelectTab = { id -> vm.selectTab(id) },
                selectedTab = selectedTab,
                accessoryBarHidden = accessoryBarHidden,
                floatingControlsMode = floatingControlsMode,
                onOpenTabs = {
                    if (tabMode == TerminalTabMode.Strip) {
                        ui.showGlobalTabManager = true
                    } else {
                        ui.showTabSheet = true
                    }
                },
                onNewSession = onNewConnection,
                onToggleFiles = {
                    when {
                        selectedTab == ConnectionTab.Files ->
                            vm.selectConnectionTab(ConnectionTab.Terminal)
                        filesSupported ->
                            vm.selectConnectionTab(ConnectionTab.Files)
                        else -> onShowLocalShellFilesUnsupported()
                    }
                },
                onOpenClipboard = { ui.showClipboardHistory = true },
                onOpenSnippets = { ui.showSnippets = true },
                onAttachFile = { attachFileLauncher.launch("*/*") },
                onPasteImage = pasteClipboardImage,
                onOpenPromptComposer = { ui.showPromptComposer = true },
                onOpenQuickSelect = {
                    quickSelectItems = QuickSelectScanner.scan(vm.sessionState.value.snapshot)
                    ui.showQuickSelect = true
                },
                onOpenGitReview = { ui.showGitReview = true },
                broadcastEnabled = broadcastEnabled,
                onToggleBroadcast = {
                    val next = !broadcastEnabled
                    vm.setBroadcastEnabled(next)
                    if (next) {
                        Toast.makeText(
                            context,
                            context.getString(R.string.terminal_broadcast_warning),
                            Toast.LENGTH_SHORT,
                        ).show()
                    }
                },
                agentAttentionCount = agentAttention.size,
                onOpenAgentInbox = { ui.showAgentInbox = true },
                onOpenSearch = { ui.showSearch = true },
                onRefreshTerminal = {
                    vm.refreshTerminal()
                    requestInputFocus()
                },
                transcriptActive = activeTabRecording,
                onToggleTranscript = ::toggleTranscript,
                onSetAccessoryBarHidden = onSetAccessoryBarHidden,
                onSetFloatingControlsMode = onSetFloatingControlsMode,
                onOpenSettings = onOpenSettings,
                customKeyGroups = customKeyGroups,
                showCustomActions = showCustomActionsFab,
                onActionClick = ::dispatchCustomAction,
                filteredActions = ui.fabFilteredActions,
                onClearFilter = { ui.fabFilteredActions = null },
                toolboxOrder = toolboxOrder,
                toolboxHiddenIds = toolboxHiddenIds,
            )
        val showFloatingToolbox =
            floatingToolboxEnabled && toolboxMode == TerminalToolboxMode.Floating
        val showSidebarToolbox = floatingToolboxEnabled && toolboxMode.isSidebar
        val dismissToolboxPanel: () -> Unit = {
            toolboxPanelExpanded = false
            ui.fabFilteredActions = null
        }
        val toolbox: @Composable () -> Unit = {
            if (showFloatingToolbox) {
                TerminalFloatingToolbox(
                    actions = toolboxActions,
                    savedX = floatingToolboxX,
                    savedY = floatingToolboxY,
                    onPositionChange = onFloatingToolboxPositionChange,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
        val sidebarRail: @Composable () -> Unit = {
            if (showSidebarToolbox) {
                TerminalToolboxSidebarRail(
                    mode = toolboxMode,
                    actions = toolboxActions,
                    panelExpanded = toolboxPanelExpanded,
                    onTogglePanel = {
                        if (toolboxPanelExpanded) {
                            dismissToolboxPanel()
                        } else {
                            toolboxPanelExpanded = true
                        }
                    },
                    onDismissPanel = dismissToolboxPanel,
                )
            }
        }
        val sidebarPanel: @Composable () -> Unit = {
            if (showSidebarToolbox) {
                ToolboxSidebarPanelOverlay(
                    sideRight = toolboxMode == TerminalToolboxMode.SidebarRight,
                    actions = toolboxActions,
                    expanded = toolboxPanelExpanded,
                    onDismiss = dismissToolboxPanel,
                )
            }
        }
        val blurModifier =
            if (ui.showTabSheet || ui.showGlobalTabManager) {
                Modifier.blur(10.dp)
            } else {
                Modifier
            }
        Box(
            modifier =
                Modifier.fillMaxSize()
                    // Only when a sheet is open: even a 0dp blur keeps the whole screen in
                    // its own graphics layer, re-recorded on every frame.
                    .then(blurModifier)
                    .imePadding(),
        ) {
            val showTabStrip = tabMode == TerminalTabMode.Strip && !effectiveTabStripHidden
            Row(modifier = Modifier.fillMaxSize()) {
                if (showSidebarToolbox && toolboxMode == TerminalToolboxMode.SidebarLeft) {
                    sidebarRail()
                }
                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    if (floatingControlsMode) {
                        if (showTabStrip && tabPlacement == TerminalTabPlacement.Sidebar) {
                            Row(modifier = Modifier.fillMaxSize()) {
                                verticalTabStrip()
                                content(Modifier.weight(1f).fillMaxHeight())
                            }
                        } else {
                            content(Modifier.fillMaxSize())
                        }
                        if (showTabStrip && tabPlacement == TerminalTabPlacement.Top) {
                            Box(
                                modifier = Modifier.align(Alignment.TopCenter).fillMaxWidth(),
                            ) {
                                tabStrip()
                            }
                        }
                        Column(
                            modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth(),
                        ) {
                            AnimatedVisibility(
                                visible = !accessoryBarHidden && selectedTab == ConnectionTab.Terminal,
                                enter =
                                    fadeIn(tween(160)) +
                                        slideInVertically(tween(220)) { height -> height / 3 },
                                exit =
                                    fadeOut(tween(120)) +
                                        slideOutVertically(tween(180)) { height -> height / 3 },
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(colors.background.copy(alpha = 0.88f)),
                                ) {
                                    bottomBarContent()
                                }
                            }
                            if (showTabStrip && tabPlacement == TerminalTabPlacement.Bottom) {
                                tabStrip()
                            }
                        }
                        toolbox()
                        sidebarPanel()
                    } else if (showTabStrip && tabPlacement == TerminalTabPlacement.Sidebar) {
                        Row(modifier = Modifier.fillMaxSize()) {
                            verticalTabStrip()
                            Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                                    content(Modifier.fillMaxSize())
                                    toolbox()
                                    sidebarPanel()
                                }
                                if (!accessoryBarHidden && selectedTab == ConnectionTab.Terminal) {
                                    Spacer(modifier = Modifier.height(6.dp))
                                    bottomBarContent()
                                }
                            }
                        }
                    } else {
                        Column(modifier = Modifier.fillMaxSize()) {
                            if (showTabStrip && tabPlacement == TerminalTabPlacement.Top) {
                                tabStrip()
                            }
                            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                                content(Modifier.fillMaxSize())
                                toolbox()
                                sidebarPanel()
                            }
                            if (!accessoryBarHidden && selectedTab == ConnectionTab.Terminal) {
                                Spacer(modifier = Modifier.height(6.dp))
                                bottomBarContent()
                            }
                            if (showTabStrip && tabPlacement == TerminalTabPlacement.Bottom) {
                                tabStrip()
                            }
                        }
                    }
                }
                if (showSidebarToolbox && toolboxMode == TerminalToolboxMode.SidebarRight) {
                    sidebarRail()
                }
            }
            if (ui.showSearch && selectedTab == ConnectionTab.Terminal) {
                TerminalSearchOverlay(
                    vm = vm,
                    ui = ui,
                    onDismiss = {
                        ui.showSearch = false
                        ui.clearSelection()
                    },
                )
            }
        }
    }

    if (ui.showTabSheet) {
        TerminalCommandPaletteSheet(
            vm = vm,
            ui = ui,
            duduKeys = duduKeys,
            modifierState = modifierState,
            onModifierStateChange = { modifierState = it },
            inputViewRef = inputViewRef,
            tabsForHost = tabsForHost,
            activeTabId = activeTabId,
            accessoryLayout = accessoryLayout,
            useSingleRowAccessoryBar = useSingleRowAccessoryBar,
            filesSupported = filesSupported,
            onShowLocalShellFilesUnsupported = onShowLocalShellFilesUnsupported,
            onOpenSettings = onOpenSettings,
            multiplexerEnabled = activeTabUsesMultiplexer,
            multiplexerState = multiplexerState,
            onPaste = {
                if (clipboardHistoryEnabled) {
                    ui.showTabSheet = false
                    ui.showClipboardHistory = true
                } else {
                    pasteClipboard()
                }
            },
        )
    }
    fun snippetBuiltins(): Map<String, String> {
        val spec = tabs.firstOrNull { it.id == activeTabId }?.spec
        return buildMap {
            spec?.host?.takeIf { it.isNotBlank() }?.let { put("host", it) }
            spec?.username?.takeIf { it.isNotBlank() }?.let { put("user", it) }
            spec?.port?.let { put("port", it.toString()) }
            spec?.tabLabel?.takeIf { it.isNotBlank() }?.let { put("tab", it) }
            sessionState.pwd?.takeIf { it.isNotBlank() }?.let { put("pwd", it) }
        }
    }

    fun runSnippet(snippet: CommandSnippet, values: Map<String, String>) {
        val command = CommandSnippetTemplate.render(snippet.command, values)
        val text = if (command.endsWith("\n")) command else command + "\n"
        vm.dispatchTextWithModifierState(text, ModifierState())
        ui.clearSelection()
        ui.showSnippets = false
        requestInputFocus()
    }

    if (ui.showSnippets) {
        TerminalSnippetsOverlay(
            snippets = commandSnippets,
            onRun = { snippet ->
                val builtins = snippetBuiltins()
                val fields = CommandSnippetTemplate.customVariables(snippet.command)
                if (fields.isEmpty()) {
                    runSnippet(snippet, builtins)
                } else {
                    pendingSnippetPrompt =
                        PendingSnippetPrompt(snippet, fields, builtins)
                }
            },
            onDismiss = { ui.showSnippets = false },
        )
    }
    pendingSnippetPrompt?.let { prompt ->
        SnippetVariablesDialog(
            snippetName = prompt.snippet.name,
            variables = prompt.variables,
            onConfirm = { values ->
                pendingSnippetPrompt = null
                runSnippet(prompt.snippet, prompt.builtins + values)
            },
            onDismiss = { pendingSnippetPrompt = null },
        )
    }
    if (ui.showQuickSelect) {
        fun openQuickSelectItem(item: QuickSelectItem) {
            val url =
                when (item.kind) {
                    QuickSelectKind.Url -> item.text
                    QuickSelectKind.Localhost -> "http://${item.text}"
                    QuickSelectKind.Ip -> "http://${item.text}"
                    else -> null
                } ?: return
            ui.showQuickSelect = false
            runCatching {
                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
            }.onFailure {
                Toast.makeText(
                    context,
                    context.getString(R.string.terminal_open_link_failed),
                    Toast.LENGTH_SHORT,
                ).show()
            }
        }
        QuickSelectOverlay(
            items = quickSelectItems,
            onOpen = ::openQuickSelectItem,
            onCopy = { item ->
                ClipboardAutoClear.setPrimaryClip(
                    context,
                    context.getString(R.string.quick_select_clipboard_label),
                    item.text,
                )
                clipboardHistoryRepo.record(item.text)
                Toast.makeText(
                    context,
                    context.getString(R.string.terminal_copied_selection),
                    Toast.LENGTH_SHORT,
                ).show()
                ui.showQuickSelect = false
            },
            onDismiss = { ui.showQuickSelect = false },
        )
    }
    if (ui.showPromptComposer) {
        PromptComposerOverlay(
            history = promptHistory,
            onInsert = { text, submit ->
                settingsRepo.recordPromptHistory(text)
                vm.onPasteText(text)
                if (submit) {
                    vm.onSpecialKeyInput(TerminalSpecialKey.Enter, 0)
                }
                ui.showPromptComposer = false
                requestInputFocus()
            },
            onClearHistory = settingsRepo::clearPromptHistory,
            onDismiss = { ui.showPromptComposer = false },
        )
    }
    ui.pendingPasteText?.let { draft ->
        PasteEditorOverlay(
            initialText = draft,
            onInsert = { text, submit ->
                commitPasteText(text, submit)
                ui.pendingPasteText = null
                requestInputFocus()
            },
            onDismiss = {
                ui.pendingPasteText = null
                requestInputFocus()
            },
        )
    }
    if (ui.showAgentInbox) {
        AgentInboxOverlay(
            items = agentAttention,
            onOpenTab = { tabId ->
                vm.selectTab(tabId)
                ui.showAgentInbox = false
            },
            onSendInput = { tabId, text ->
                vm.writeTextToTab(tabId, text)
                ui.showAgentInbox = false
            },
            onDismiss = { ui.showAgentInbox = false },
        )
    }
    if (ui.showGitReview) {
        GitReviewOverlay(
            state = gitReview,
            onRefresh = vm::refreshGitReview,
            onDismiss = { ui.showGitReview = false },
        )
    }
    if (ui.showClipboardHistory) {
        ClipboardHistoryOverlay(
            history = clipboardHistory,
            currentClipboard = currentClipboardText,
            historyEnabled = clipboardHistoryEnabled,
            onPaste = { text ->
                clipboardHistoryRepo.record(text)
                ClipboardAutoClear.setPrimaryClip(
                    context,
                    context.getString(R.string.terminal_clipboard_history_label),
                    text,
                )
                pasteText(text)
                ui.showClipboardHistory = false
            },
            onEdit = { text ->
                clipboardHistoryRepo.record(text)
                ui.showClipboardHistory = false
                openPasteEditor(text)
            },
            onClearHistory = clipboardHistoryRepo::clear,
            onDismiss = { ui.showClipboardHistory = false },
        )
    }
}

@Composable
private fun ResizableSplitDivider(
    description: String,
    onDrag: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = DuduColors.current
    Box(
        modifier =
            modifier
                .width(12.dp)
                .fillMaxHeight()
                .pointerInput(Unit) {
                    detectHorizontalDragGestures { change, dragAmount ->
                        change.consume()
                        onDrag(dragAmount)
                    }
                }
                .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Box(modifier = Modifier.width(1.dp).fillMaxHeight().background(colors.border))
    }
}

private data class PendingSnippetPrompt(
    val snippet: CommandSnippet,
    val variables: List<String>,
    val builtins: Map<String, String>,
)
