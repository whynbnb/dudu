package me.whynbnb.dudu.ui.screens.Terminal

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import me.whynbnb.dudu.R
import me.whynbnb.dudu.ui.components.DuduIcon
import me.whynbnb.dudu.ui.screens.Files.ConnectionTab
import me.whynbnb.dudu.ui.theme.DuduColors
import me.whynbnb.dudu.ui.theme.DuduShapes

private val ToolboxRailWidth = 48.dp
private val ToolboxRailButtonSize = 44.dp

/**
 * Docked, icon-only vertical toolbox rail. The rail reserves layout width instead of
 * floating over the terminal; tapping the bottom button opens the full labelled panel.
 */
@Composable
internal fun TerminalToolboxSidebarRail(
    mode: TerminalToolboxMode,
    actions: TerminalToolboxActions,
    panelExpanded: Boolean,
    onTogglePanel: () -> Unit,
    onDismissPanel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (!mode.isSidebar) return
    val colors = DuduColors.current
    val tabOnClick = {
        if (panelExpanded) onDismissPanel()
        actions.onOpenTabs()
    }
    fun runOrDismiss(action: () -> Unit) {
        if (panelExpanded) onDismissPanel()
        action()
    }
    val railContent: @Composable () -> Unit = {
        Column(
            modifier =
                Modifier
                    .width(ToolboxRailWidth)
                    .fillMaxHeight()
                    .background(colors.surface),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(
                modifier =
                    Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(vertical = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                ToolboxRailButton(
                    icon = DuduIcon.Tabs,
                    description = stringResource(R.string.tabs_header),
                    onClick = tabOnClick,
                )
                ToolboxRailButton(
                    icon = DuduIcon.Add,
                    description = stringResource(R.string.terminal_toolbox_new_connection),
                    onClick = { runOrDismiss(actions.onNewSession) },
                )
                ToolboxRailButton(
                    icon =
                        if (actions.selectedTab == ConnectionTab.Files) {
                            DuduIcon.Terminal
                        } else {
                            DuduIcon.Folder
                        },
                    description =
                        stringResource(
                            if (actions.selectedTab == ConnectionTab.Files) {
                                R.string.terminal_toolbox_terminal
                            } else {
                                R.string.terminal_toolbox_files
                            },
                        ),
                    active = actions.selectedTab == ConnectionTab.Files,
                    onClick = { runOrDismiss(actions.onToggleFiles) },
                )
                ToolboxRailButton(
                    icon = DuduIcon.Clipboard,
                    description = stringResource(R.string.terminal_toolbox_clipboard),
                    onClick = { runOrDismiss(actions.onOpenClipboard) },
                )

                ToolboxRailDivider()

                ToolboxRailButton(
                    icon = DuduIcon.Edit,
                    description = stringResource(R.string.terminal_toolbox_prompt),
                    onClick = { runOrDismiss(actions.onOpenPromptComposer) },
                )
                ToolboxRailButton(
                    icon = DuduIcon.Snippet,
                    description = stringResource(R.string.terminal_toolbox_snippets),
                    onClick = { runOrDismiss(actions.onOpenSnippets) },
                )
                ToolboxRailButton(
                    icon = DuduIcon.Upload,
                    description = stringResource(R.string.terminal_toolbox_attach),
                    onClick = { runOrDismiss(actions.onAttachFile) },
                )
                ToolboxRailButton(
                    icon = DuduIcon.Image,
                    description = stringResource(R.string.terminal_toolbox_paste_image),
                    onClick = { runOrDismiss(actions.onPasteImage) },
                )
                ToolboxRailButton(
                    icon = DuduIcon.Broadcast,
                    description = stringResource(R.string.terminal_toolbox_broadcast),
                    active = actions.broadcastEnabled,
                    onClick = { runOrDismiss(actions.onToggleBroadcast) },
                )

                ToolboxRailDivider()

                ToolboxRailButton(
                    icon = DuduIcon.Link,
                    description = stringResource(R.string.terminal_toolbox_links),
                    onClick = { runOrDismiss(actions.onOpenQuickSelect) },
                )
                ToolboxRailButton(
                    icon = DuduIcon.Git,
                    description = stringResource(R.string.terminal_toolbox_git),
                    onClick = { runOrDismiss(actions.onOpenGitReview) },
                )
                ToolboxRailButton(
                    icon = DuduIcon.Bell,
                    description = stringResource(R.string.terminal_toolbox_agent),
                    active = actions.agentAttentionCount > 0,
                    badge = actions.agentAttentionCount > 0,
                    onClick = { runOrDismiss(actions.onOpenAgentInbox) },
                )
                ToolboxRailButton(
                    icon = DuduIcon.Search,
                    description = stringResource(R.string.terminal_toolbox_search),
                    onClick = { runOrDismiss(actions.onOpenSearch) },
                )
                ToolboxRailButton(
                    icon = DuduIcon.Refresh,
                    description = stringResource(R.string.terminal_toolbox_refresh),
                    onClick = { runOrDismiss(actions.onRefreshTerminal) },
                )
                ToolboxRailButton(
                    icon = DuduIcon.Record,
                    description =
                        stringResource(
                            if (actions.transcriptActive) {
                                R.string.terminal_toolbox_log_stop
                            } else {
                                R.string.terminal_toolbox_log
                            },
                        ),
                    active = actions.transcriptActive,
                    onClick = { runOrDismiss(actions.onToggleTranscript) },
                )

                if (actions.showTabStripToggle ||
                    !actions.accessoryBarHidden ||
                    actions.floatingControlsMode
                ) {
                    ToolboxRailDivider()
                }
                if (actions.showTabStripToggle) {
                    ToolboxRailButton(
                        icon = DuduIcon.TabBar,
                        description = stringResource(R.string.terminal_toolbox_tab_strip),
                        active = actions.tabStripVisible,
                        onClick = {
                            runOrDismiss {
                                actions.onSetTabStripHidden(actions.tabStripVisible)
                            }
                        },
                    )
                }
                ToolboxRailButton(
                    icon = DuduIcon.Keyboard,
                    description = stringResource(R.string.terminal_toolbox_accessory),
                    active = !actions.accessoryBarHidden,
                    onClick = {
                        runOrDismiss {
                            actions.onSetAccessoryBarHidden(!actions.accessoryBarHidden)
                        }
                    },
                )
                ToolboxRailButton(
                    icon = DuduIcon.Floating,
                    description = stringResource(R.string.terminal_toolbox_float),
                    active = actions.floatingControlsMode,
                    onClick = {
                        runOrDismiss {
                            actions.onSetFloatingControlsMode(!actions.floatingControlsMode)
                        }
                    },
                )

                ToolboxRailDivider()

                ToolboxRailButton(
                    icon = DuduIcon.Settings,
                    description = stringResource(R.string.settings_title),
                    onClick = { runOrDismiss(actions.onOpenSettings) },
                )
            }
            ToolboxRailDivider()
            Box(modifier = Modifier.padding(bottom = 4.dp)) {
                ToolboxRailButton(
                    icon = DuduIcon.More,
                    description = stringResource(R.string.terminal_toolbox_more),
                    active = panelExpanded,
                    onClick = onTogglePanel,
                )
            }
        }
    }
    Row(
        modifier =
            modifier
                .fillMaxHeight()
                .width(ToolboxRailWidth + 1.dp),
    ) {
        if (mode == TerminalToolboxMode.SidebarRight) {
            Box(
                modifier =
                    Modifier
                        .width(1.dp)
                        .fillMaxHeight()
                        .background(colors.border.copy(alpha = 0.6f)),
            )
            railContent()
        } else {
            railContent()
            Box(
                modifier =
                    Modifier
                        .width(1.dp)
                        .fillMaxHeight()
                        .background(colors.border.copy(alpha = 0.6f)),
            )
        }
    }
}

@Composable
private fun ToolboxRailDivider() {
    val colors = DuduColors.current
    Box(
        modifier =
            Modifier
                .padding(vertical = 3.dp)
                .width(24.dp)
                .height(1.dp)
                .background(colors.border.copy(alpha = 0.55f)),
    )
}

@Composable
private fun ToolboxRailButton(
    icon: DuduIcon,
    description: String,
    onClick: () -> Unit,
    active: Boolean = false,
    badge: Boolean = false,
) {
    val colors = DuduColors.current
    val background by animateColorAsState(
        targetValue = if (active) colors.accent.copy(alpha = 0.20f) else Color.Transparent,
        animationSpec = tween(140),
        label = "toolboxRailBackground",
    )
    val tint = if (active) colors.accent else colors.textSecondary
    Box(
        modifier =
            Modifier
                .size(ToolboxRailButtonSize)
                .clip(CircleShape)
                .background(background)
                .clickable(onClick = onClick)
                .semantics {
                    contentDescription = description
                    role = Role.Button
                },
        contentAlignment = Alignment.Center,
    ) {
        DuduIcon(icon = icon, color = tint, size = 18.dp)
        if (badge) {
            Box(
                modifier =
                    Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 5.dp, end = 5.dp)
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(colors.accent),
            )
        }
    }
}

/**
 * Full labelled toolbox panel shown next to the docked sidebar rail when the More
 * button is opened. It overlays the terminal area but never covers the rail itself.
 */
@Composable
internal fun ToolboxSidebarPanelOverlay(
    sideRight: Boolean,
    actions: TerminalToolboxActions,
    expanded: Boolean,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (!expanded) return
    val colors = DuduColors.current
    Box(modifier = modifier.fillMaxSize()) {
        Box(
            modifier =
                Modifier
                    .matchParentSize()
                    .pointerInput(Unit) {
                        detectTapGestures { onDismiss() }
                    },
        )
        BoxWithConstraints(modifier = Modifier.matchParentSize()) {
            val maxPanelHeight = (maxHeight - 16.dp).coerceAtLeast(160.dp)
            val panelWidth = (maxWidth - 16.dp).coerceIn(160.dp, 300.dp)
            Box(
                modifier =
                    Modifier
                        .align(if (sideRight) Alignment.TopEnd else Alignment.TopStart)
                        .padding(8.dp)
                        .width(panelWidth)
                        .heightIn(max = maxPanelHeight)
                        .animateContentSize(
                            animationSpec =
                                spring(
                                    dampingRatio = Spring.DampingRatioNoBouncy,
                                    stiffness = Spring.StiffnessMediumLow,
                                ),
                        )
                        .clip(DuduShapes.large)
                        .background(colors.surface.copy(alpha = 0.97f))
                        .border(1.dp, colors.border.copy(alpha = 0.65f), DuduShapes.large)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {},
                        )
                        .padding(8.dp),
            ) {
                ToolboxPanelContent(actions = actions, onClose = onDismiss)
            }
        }
    }
}
