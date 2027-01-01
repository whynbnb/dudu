package me.whynbnb.dudu.ui.screens.Terminal

import android.view.inputmethod.InputMethodManager
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import kotlinx.coroutines.flow.map
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import me.whynbnb.dudu.R
import me.whynbnb.dudu.plugin.api.RemoteMultiplexerSession
import me.whynbnb.dudu.service.terminal.TabColorTag
import me.whynbnb.dudu.service.terminal.TabSession
import me.whynbnb.dudu.ui.components.DuduButton
import me.whynbnb.dudu.ui.components.DuduButtonVariant
import me.whynbnb.dudu.ui.components.DuduIcon
import me.whynbnb.dudu.ui.components.DuduText
import me.whynbnb.dudu.ui.terminal.AccessoryAction
import me.whynbnb.dudu.ui.terminal.KeyboardAccessoryBar
import me.whynbnb.dudu.ui.terminal.ModifierState
import me.whynbnb.dudu.ui.terminal.ResolvedAccessoryEntry
import me.whynbnb.dudu.ui.terminal.TerminalCanvas
import me.whynbnb.dudu.ui.theme.DuduColors
import me.whynbnb.dudu.ui.theme.DuduShapes
import me.whynbnb.dudu.ui.theme.DuduTypography

@Composable
fun CommandPalette(
    tabs: List<TabSession>,
    activeTabId: String?,
    focusedTabIndex: Int,
    onFocusedTabIndexChange: (Int) -> Unit,
    accessoryEntries: List<ResolvedAccessoryEntry>,
    accessoryModifierState: ModifierState,
    onAccessoryAction: (AccessoryAction) -> Unit,
    onDuduKey: () -> Unit,
    duduKeyActive: Boolean,
    onOpenFiles: () -> Unit,
    onOpenSettings: () -> Unit,
    useSingleRowAccessoryBar: Boolean,
    onSelectTab: (String) -> Unit,
    onCloseTab: (String) -> Unit,
    onAddTab: () -> Unit,
    onDismiss: () -> Unit,
    onRenameTab: (String, String?) -> Unit = { _, _ -> },
    onSetTabColor: (String, TabColorTag?) -> Unit = { _, _ -> },
    onSetTabPinned: (String, Boolean) -> Unit = { _, _ -> },
    onSplitTab: (String) -> Unit = {},
    // Multiplexer section parameters (optional, scoped to current host)
    multiplexerSessions: List<RemoteMultiplexerSession> = emptyList(),
    multiplexerSessionsLoading: Boolean = false,
    multiplexerSessionsError: String? = null,
    multiplexerEnabled: Boolean = false,
    multiplexerActiveSession: String? = null,
    onMultiplexerRefresh: () -> Unit = {},
    onMultiplexerNew: () -> Unit = {},
    onMultiplexerAttach: (String) -> Unit = {},
) {
  val colors = DuduColors.current
  val typography = DuduTypography.current
  val context = LocalContext.current
  val view = LocalView.current
  val keyboardController = LocalSoftwareKeyboardController.current
  var optionsTabId by remember { mutableStateOf<String?>(null) }
  val labels = rememberTerminalTabLabels(tabs)
  val entries = remember(tabs, labels) { tabs.mapIndexed { index, tab -> tab to labels[index] } }
  val maxIndex = (entries.size - 1).coerceAtLeast(0)
  LaunchedEffect(entries.size) { onFocusedTabIndexChange(focusedTabIndex.coerceIn(0, maxIndex)) }
  LaunchedEffect(activeTabId, entries) {
    val activeIndex = entries.indexOfFirst { it.first.id == activeTabId }
    if (activeIndex >= 0) onFocusedTabIndexChange(activeIndex)
  }
  val listState = rememberLazyListState()
  LaunchedEffect(focusedTabIndex, entries.size) {
    if (entries.isNotEmpty()) listState.animateScrollToItem(focusedTabIndex.coerceIn(0, maxIndex))
  }
  LaunchedEffect(Unit) {
    keyboardController?.hide()
    val imm = context.getSystemService(InputMethodManager::class.java)
    imm?.hideSoftInputFromWindow(view.windowToken, 0)
  }

  AnimatedVisibility(visible = true, enter = fadeIn(), exit = fadeOut()) {
    Box(
        modifier =
            Modifier.fillMaxSize().background(colors.background).clickable(onClick = onDismiss)
    ) {
      Column(
          modifier =
              Modifier.align(Alignment.TopCenter)
                  .windowInsetsPadding(WindowInsets.safeDrawing)
                  .padding(top = 56.dp, start = 16.dp, end = 16.dp)
                  .fillMaxWidth()
                  .clip(DuduShapes.dialog)
                  .background(colors.surface)
                  .border(1.dp, colors.border.copy(alpha = 0.65f), DuduShapes.dialog),
      ) {
        Box(modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp)) {
          DuduText(
              stringResource(R.string.tabs_header),
              style = typography.body,
              color = colors.textSecondary,
              modifier = Modifier.align(Alignment.Center),
          )
          DuduText(
              "${entries.size}/${tabs.size}",
              style = typography.labelSmall,
              color = colors.textMuted,
              modifier = Modifier.align(Alignment.CenterEnd),
          )
        }
        if (entries.isNotEmpty()) {
          LazyColumn(state = listState, modifier = Modifier.fillMaxWidth().heightIn(max = 280.dp)) {
            items(entries.size) { idx ->
              val (tab, alias) = entries[idx]
              val isActive = tab.id == activeTabId
              val isFocused = idx == focusedTabIndex
              val title by remember(tab) {
                  tab.sessionState.map { it.title?.takeIf(String::isNotBlank) }
              }.collectAsStateWithLifecycle(initialValue = null)
              val customTitle by remember(tab) { tab.customTitle }
                  .collectAsStateWithLifecycle()
              val colorTag by remember(tab) { tab.colorTag }
                  .collectAsStateWithLifecycle()
              val pinned by remember(tab) { tab.pinned }
                  .collectAsStateWithLifecycle()
              val displayLabel = customTitle?.takeIf { it.isNotBlank() } ?: title ?: alias
              Row(
                  modifier =
                      Modifier.fillMaxWidth()
                          .padding(horizontal = 8.dp, vertical = 2.dp)
                          .clip(DuduShapes.small)
                          .background(if (isFocused) colors.surface else Color.Transparent)
                          .border(
                              1.dp,
                              if (isFocused) colors.accent.copy(alpha = 0.7f)
                              else colors.border.copy(alpha = 0.35f),
                              DuduShapes.small,
                          )
                          .clickable { onSelectTab(tab.id) }
                          .padding(horizontal = 12.dp, vertical = 8.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Box(
                    modifier =
                        Modifier.size(8.dp)
                            .background(if (isActive) colors.success else Color.Transparent)
                )
                colorTag?.let { tag ->
                  Box(
                      modifier =
                          Modifier.size(8.dp)
                              .clip(CircleShape)
                              .background(tabColorTagColor(tag, colors))
                  )
                }
                if (pinned) {
                  DuduIcon(
                      icon = DuduIcon.Pin,
                      color = colors.accent,
                      size = 13.dp,
                  )
                }
                Column(modifier = Modifier.weight(1f)) {
                  DuduText(
                      displayLabel,
                      style = typography.body,
                      color = if (isFocused) colors.accent else colors.textPrimary,
                  )
                }
                if (!isActive) {
                  DuduButton(
                      onClick = {
                        onSplitTab(tab.id)
                        onDismiss()
                      },
                      variant = DuduButtonVariant.Ghost,
                      bracketed = true,
                      borderColor = colors.textMuted,
                      contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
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
                    variant = DuduButtonVariant.Ghost,
                    bracketed = true,
                    borderColor = colors.textMuted,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                ) {
                  DuduText(
                      stringResource(R.string.action_edit),
                      style = typography.labelSmall,
                      color = colors.textMuted,
                  )
                }
                if (tabs.size > 1) {
                  DuduButton(
                      onClick = { onCloseTab(tab.id) },
                      variant = DuduButtonVariant.Ghost,
                      bracketed = true,
                      borderColor = colors.textMuted,
                      contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                  ) {
                    DuduText("x", style = typography.labelSmall, color = colors.textMuted)
                  }
                }
              }
            }
          }
        }
        val focusedTab = entries.getOrNull(focusedTabIndex)?.first
        if (focusedTab != null) {
          val focusedSnapshot by remember(focusedTab) {
              focusedTab.sessionState.map { it.snapshot }
          }.collectAsStateWithLifecycle(initialValue = null)
          val snapshot = focusedSnapshot
          if (snapshot != null) {
            Spacer(modifier = Modifier.height(4.dp))
            Box(modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp)) {
              Box(
                  modifier =
                      Modifier.fillMaxWidth(0.68f)
                          .height(104.dp)
                          .clip(DuduShapes.medium)
                          .background(colors.background.copy(alpha = 0.86f))
                          .border(1.dp, colors.border.copy(alpha = 0.8f), DuduShapes.medium)
                          .align(Alignment.Center)
              ) {
                TerminalCanvas(
                    snapshot = snapshot,
                    fontSizeSp = 10.5f,
                    fitSnapshotToCanvas = true,
                    enableGestures = false,
                    cursorColor = Color.Transparent,
                    selectionBackgroundColor = Color.Transparent,
                    selectionForegroundColor = Color.Transparent,
                    onTap = {},
                    onPrimaryClick = { _, _ -> },
                    onScroll = { _, _, _ -> },
                    onFontSizeChange = {},
                    onSelectionChanged = {},
                    modifier = Modifier.fillMaxSize(),
                )
              }
            }
          }
        }
        Spacer(modifier = Modifier.height(4.dp))
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
          PaletteHint("↵", stringResource(R.string.action_open))
          PaletteHint("esc", stringResource(R.string.action_dismiss))
          Spacer(modifier = Modifier.weight(1f))
          DuduButton(
              onClick = onAddTab,
              variant = DuduButtonVariant.Outlined,
              bracketed = true,
              contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
          ) {
            DuduText(stringResource(R.string.tab_new), style = typography.labelSmall, color = colors.accent)
          }
        }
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
          )
        }
      }
      KeyboardAccessoryBar(
          entries = accessoryEntries,
          modifierState = accessoryModifierState,
          onAction = onAccessoryAction,
          onSettings = onOpenSettings,
          onDuduKey = onDuduKey,
          duduKeyActive = duduKeyActive,
          onOpenFiles = onOpenFiles,
          useSingleRow = useSingleRowAccessoryBar,
          modifier =
              Modifier.align(Alignment.BottomCenter)
                  .windowInsetsPadding(WindowInsets.safeDrawing)
                  .background(colors.background.copy(alpha = 0.92f)),
      )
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
