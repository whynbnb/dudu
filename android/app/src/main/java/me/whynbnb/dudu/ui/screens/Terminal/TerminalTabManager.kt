package me.whynbnb.dudu.ui.screens.Terminal

import android.view.inputmethod.InputMethodManager
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import me.whynbnb.dudu.R
import me.whynbnb.dudu.plugin.api.RemoteMultiplexerSession
import me.whynbnb.dudu.service.terminal.SessionStatus
import me.whynbnb.dudu.service.terminal.SessionState
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import me.whynbnb.dudu.service.terminal.TabColorTag
import me.whynbnb.dudu.service.terminal.TabSession
import me.whynbnb.dudu.ui.components.DuduButton
import me.whynbnb.dudu.ui.components.DuduButtonVariant
import me.whynbnb.dudu.ui.components.DuduIcon
import me.whynbnb.dudu.ui.components.DuduText
import me.whynbnb.dudu.ui.theme.DuduColorPalette
import me.whynbnb.dudu.ui.theme.DuduColors
import me.whynbnb.dudu.ui.theme.DuduShapes
import me.whynbnb.dudu.ui.theme.DuduTypography

private data class TabRowState(
    val status: SessionStatus,
    val title: String?,
    val pwd: String?,
)

/**
 * Global expanded tab manager for strip mode.
 *
 * Full-screen overlay listing all active sessions with host/profile name,
 * status, optional terminal title, user@host, PWD.  Each row exposes
 * labeled duplicate and close actions.
 */
@Composable
fun TerminalTabManager(
    visible: Boolean,
    tabs: List<TabSession>,
    activeTabId: String?,
    focusedTabIndex: Int,
    onFocusedTabIndexChange: (Int) -> Unit,
    onSelectTab: (String) -> Unit,
    onCloseTab: (String) -> Unit,
    onDuplicateTab: (String) -> Unit,
    onAddTab: () -> Unit,
    onDismiss: () -> Unit,
    onRenameTab: (String, String?) -> Unit = { _, _ -> },
    onSetTabColor: (String, TabColorTag?) -> Unit = { _, _ -> },
    onSetTabPinned: (String, Boolean) -> Unit = { _, _ -> },
    onSplitTab: (String) -> Unit = {},
    // Multiplexer session controls (optional, current-host only)
    multiplexerEnabled: Boolean = false,
    multiplexerActiveSession: String? = null,
    multiplexerSessions: List<RemoteMultiplexerSession> = emptyList(),
    multiplexerSessionsLoading: Boolean = false,
    multiplexerSessionsError: String? = null,
    onMultiplexerRefresh: () -> Unit = {},
    onMultiplexerNew: () -> Unit = {},
    onMultiplexerAttach: (String) -> Unit = {},
) {
    val colors = DuduColors.current
    val typography = DuduTypography.current
    val context = LocalContext.current
    val view = LocalView.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val entries = tabs
    var optionsTabId by remember { mutableStateOf<String?>(null) }
    val listState = rememberLazyListState()
    val maxIndex = (entries.size - 1).coerceAtLeast(0)
    val focusRequester = remember { FocusRequester() }
    val closeTabManagerLabel = stringResource(R.string.tabs_cd_close_manager)

    BackHandler(enabled = visible) { onDismiss() }

    LaunchedEffect(entries.size) {
        onFocusedTabIndexChange(focusedTabIndex.coerceIn(0, maxIndex))
    }

    LaunchedEffect(activeTabId, entries) {
        val activeIndex = entries.indexOfFirst { it.id == activeTabId }
        if (activeIndex >= 0) onFocusedTabIndexChange(activeIndex)
    }

    LaunchedEffect(focusedTabIndex, entries.size, visible) {
        if (visible && entries.isNotEmpty()) {
            listState.animateScrollToItem(focusedTabIndex.coerceIn(0, maxIndex))
        }
    }

    LaunchedEffect(visible) {
        if (visible) {
            keyboardController?.hide()
            val imm = context.getSystemService(InputMethodManager::class.java)
            imm?.hideSoftInputFromWindow(view.windowToken, 0)
            focusRequester.requestFocus()
        }
    }

    AnimatedVisibility(visible = visible, enter = fadeIn(), exit = fadeOut()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.background)
                .semantics { contentDescription = closeTabManagerLabel }
                .clickable(onClick = onDismiss)
                .focusRequester(focusRequester)
                .focusable()
                .onPreviewKeyEvent { event ->
                    when (event.key) {
                        Key.Escape -> {
                            if (event.type == KeyEventType.KeyUp) { onDismiss() }; true
                        }
                        Key.Enter -> {
                            if (event.type == KeyEventType.KeyUp) {
                                entries.getOrNull(focusedTabIndex)?.let { onSelectTab(it.id) }
                                onDismiss()
                            }; true
                        }
                        Key.DirectionUp, Key.PageUp -> {
                            if (event.type == KeyEventType.KeyUp && entries.isNotEmpty()) {
                                onFocusedTabIndexChange((focusedTabIndex - 1).mod(entries.size))
                            }; true
                        }
                        Key.DirectionDown, Key.PageDown -> {
                            if (event.type == KeyEventType.KeyUp && entries.isNotEmpty()) {
                                onFocusedTabIndexChange((focusedTabIndex + 1).mod(entries.size))
                            }; true
                        }
                        else -> false
                    }
                },
        ) {
            Column(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(top = 56.dp, start = 16.dp, end = 16.dp)
                    .fillMaxWidth()
                    .clip(DuduShapes.dialog)
                    .background(colors.surface)
                    .border(1.dp, colors.border.copy(alpha = 0.65f), DuduShapes.dialog)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {},
                    ),
            ) {
                // Header
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                ) {
                    DuduText(
                        stringResource(R.string.tabs_header),
                        style = typography.body,
                        color = colors.textSecondary,
                        modifier = Modifier.align(Alignment.Center),
                    )
                    DuduText(
                        pluralStringResource(
                            R.plurals.tabs_session_count,
                            entries.size,
                            entries.size,
                        ),
                        style = typography.labelSmall,
                        color = colors.textMuted,
                        modifier = Modifier.align(Alignment.CenterEnd),
                    )
                }

                if (entries.isNotEmpty()) {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxWidth().heightIn(max = 420.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        itemsIndexed(entries, key = { _, tab -> tab.id }) { idx, tab ->
                            val isActive = tab.id == activeTabId
                            val isFocused = idx == focusedTabIndex
                            val customTitle by remember(tab) { tab.customTitle }
                                .collectAsStateWithLifecycle()
                            val titleOverride by remember(tab) { tab.titleOverride }
                                .collectAsStateWithLifecycle()
                            val colorTag by remember(tab) { tab.colorTag }
                                .collectAsStateWithLifecycle()
                            val pinned by remember(tab) { tab.pinned }
                                .collectAsStateWithLifecycle()
                            val label =
                                customTitle?.takeIf { it.isNotBlank() }
                                    ?: titleOverride?.takeIf { it.isNotBlank() }
                                    ?: terminalTabDisplayLabel(tab)
                            val userHost = terminalTabEndpointLabel(tab)
                            val rowState by remember(tab) {
                                tab.sessionState
                                    .map { TabRowState(it.status, it.title, it.pwd) }
                                    .distinctUntilChanged()
                            }.collectAsStateWithLifecycle(
                                initialValue = TabRowState(SessionStatus.Disconnected, null, null)
                            )
                            val status = rowState.status
                            val title = rowState.title?.takeIf { it.isNotBlank() }
                            val workingDirectory = rowState.pwd?.takeIf { it.isNotBlank() }
                            val statusText = statusLabel(status)
                            val stateText =
                                if (isActive) {
                                    stringResource(R.string.tabs_state_active)
                                } else {
                                    stringResource(R.string.tabs_state_inactive)
                                }
                            val displayLabel = title ?: label

                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(DuduShapes.medium)
                                    .background(
                                        if (isActive) colors.accent.copy(alpha = 0.10f)
                                        else colors.surfaceVariant.copy(alpha = 0.55f)
                                    )
                                    .border(
                                        1.dp,
                                        if (isFocused) colors.accent.copy(alpha = 0.75f)
                                        else colors.border.copy(alpha = 0.28f),
                                        DuduShapes.medium,
                                    )
                                    .semantics {
                                        contentDescription = "$statusText — $label, $stateText"
                                    }
                                    .clickable { onSelectTab(tab.id) }
                                    .padding(horizontal = 12.dp, vertical = 9.dp),
                                verticalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.Top,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .padding(top = 5.dp)
                                            .size(10.dp)
                                            .clip(CircleShape)
                                            .background(statusDotColor(status, colors)),
                                    )
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(3.dp),
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            colorTag?.let { tag ->
                                                Box(
                                                    modifier = Modifier
                                                        .size(9.dp)
                                                        .clip(CircleShape)
                                                        .background(tabColorTagColor(tag, colors)),
                                                )
                                            }
                                            if (pinned) {
                                                DuduIcon(
                                                    icon = DuduIcon.Pin,
                                                    color = colors.accent,
                                                    size = 13.dp,
                                                )
                                            }
                                            DuduText(
                                                text = displayLabel,
                                                style = typography.label,
                                                color =
                                                    if (isActive) colors.accent
                                                    else colors.textPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f),
                                            )
                                            if (isActive) {
                                                Box(
                                                    modifier = Modifier
                                                        .clip(DuduShapes.pill)
                                                        .background(colors.success.copy(alpha = 0.16f))
                                                        .padding(horizontal = 7.dp, vertical = 2.dp),
                                                ) {
                                                    DuduText(
                                                        text = stateText,
                                                        style = typography.labelSmall,
                                                        color = colors.success,
                                                    )
                                                }
                                            }
                                        }
                                        if (title != null) {
                                            DuduText(
                                                text = label,
                                                style = typography.bodySmall,
                                                color = colors.textSecondary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                        val detail =
                                            listOfNotNull(
                                                    userHost.takeIf { it.isNotBlank() },
                                                    workingDirectory,
                                                )
                                                .joinToString(" · ")
                                        if (detail.isNotBlank()) {
                                            DuduText(
                                                text = detail,
                                                style = typography.labelSmall,
                                                color = colors.textMuted,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    DuduText(
                                        text = statusText,
                                        style = typography.labelSmall,
                                        color = statusDotColor(status, colors),
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        if (!isActive) {
                                            DuduButton(
                                                onClick = {
                                                    onSplitTab(tab.id)
                                                    onDismiss()
                                                },
                                                modifier = Modifier.defaultMinSize(minHeight = 40.dp, minWidth = 48.dp),
                                                variant = DuduButtonVariant.Ghost,
                                                bracketed = true,
                                                contentPadding = PaddingValues(
                                                    horizontal = 8.dp,
                                                    vertical = 4.dp,
                                                ),
                                            ) {
                                                DuduText(
                                                    stringResource(R.string.tab_split),
                                                    style = typography.labelSmall,
                                                    color = colors.accent,
                                                )
                                            }
                                        }
                                        DuduButton(
                                            onClick = { optionsTabId = tab.id },
                                            modifier = Modifier.defaultMinSize(minHeight = 40.dp, minWidth = 48.dp),
                                            variant = DuduButtonVariant.Ghost,
                                            bracketed = true,
                                            contentPadding = PaddingValues(
                                                horizontal = 8.dp,
                                                vertical = 4.dp,
                                            ),
                                            contentDescription =
                                                stringResource(R.string.action_edit),
                                        ) {
                                            DuduText(
                                                stringResource(R.string.action_edit),
                                                style = typography.labelSmall,
                                                color = colors.textSecondary,
                                            )
                                        }
                                        DuduButton(
                                            onClick = {
                                                onDuplicateTab(tab.id)
                                                onDismiss()
                                            },
                                            modifier = Modifier.defaultMinSize(minHeight = 40.dp, minWidth = 48.dp),
                                            variant = DuduButtonVariant.Ghost,
                                            bracketed = true,
                                            contentPadding = PaddingValues(
                                                horizontal = 8.dp,
                                                vertical = 4.dp,
                                            ),
                                            contentDescription =
                                                stringResource(R.string.tabs_cd_duplicate, label),
                                        ) {
                                            DuduText(
                                                stringResource(R.string.tabs_duplicate),
                                                style = typography.labelSmall,
                                                color = colors.textSecondary,
                                            )
                                        }
                                        DuduButton(
                                            onClick = { onCloseTab(tab.id) },
                                            modifier = Modifier.defaultMinSize(minHeight = 40.dp, minWidth = 48.dp),
                                            variant = DuduButtonVariant.Ghost,
                                            bracketed = true,
                                            contentPadding = PaddingValues(
                                                horizontal = 8.dp,
                                                vertical = 4.dp,
                                            ),
                                            contentDescription =
                                                stringResource(R.string.tabs_cd_close, label),
                                        ) {
                                            DuduText(
                                                stringResource(R.string.action_close),
                                                style = typography.labelSmall,
                                                color = colors.textMuted,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Bottom bar
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        PaletteHint("\u21B5", stringResource(R.string.action_open))
                        PaletteHint("esc", stringResource(R.string.action_dismiss))
                        Spacer(modifier = Modifier.weight(1f))
                        DuduButton(
                            onClick = {
                                onAddTab()
                                onDismiss()
                            },
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp, minWidth = 48.dp),
                            variant = DuduButtonVariant.Outlined,
                            bracketed = true,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        ) {
                            DuduText(stringResource(R.string.tab_new), style = typography.labelSmall, color = colors.accent)
                        }
                    }
                } else {
                    // Empty state inside the manager
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            DuduText(
                                stringResource(R.string.tabs_empty),
                                style = typography.body,
                                color = colors.textMuted,
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            DuduButton(
                                onClick = {
                                    onAddTab()
                                    onDismiss()
                                },
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp, minWidth = 48.dp),
                                variant = DuduButtonVariant.Outlined,
                                bracketed = true,
                            ) {
                                DuduText(
                                    stringResource(R.string.tabs_new_connection_row),
                                    style = typography.label,
                                    color = colors.accent,
                                )
                            }
                        }
                    }
                }

                // Multiplexer sessions section (current-host only)
                if (multiplexerEnabled) {
                    MultiplexerSessionPanel(
                        sessions = multiplexerSessions,
                        loading = multiplexerSessionsLoading,
                        error = multiplexerSessionsError,
                        onRefresh = onMultiplexerRefresh,
                        onNew = onMultiplexerNew,
                        onAttach = onMultiplexerAttach,
                        onDismiss = onDismiss,
                        activeSessionName = multiplexerActiveSession,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                }
            }
        }
    }
    tabs.firstOrNull { it.id == optionsTabId }?.let { tab ->
        TabOptionsDialog(
            tab = tab,
            onDismiss = { optionsTabId = null },
            onApply = { title, color, pinned ->
                onRenameTab(tab.id, title)
                onSetTabColor(tab.id, color)
                onSetTabPinned(tab.id, pinned)
                optionsTabId = null
            },
        )
    }
}

/**
 * Status dot color matching the one used in [TerminalTabStrip].
 */
private fun statusDotColor(status: SessionStatus, colors: DuduColorPalette): Color = when (status) {
    SessionStatus.Connected -> colors.success
    SessionStatus.Connecting,
    SessionStatus.Reconnecting -> colors.accent
    SessionStatus.Disconnected,
    SessionStatus.Error -> colors.error
}
