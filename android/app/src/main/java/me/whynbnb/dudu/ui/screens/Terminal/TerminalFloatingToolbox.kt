package me.whynbnb.dudu.ui.screens.Terminal

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import me.whynbnb.dudu.R
import me.whynbnb.dudu.ui.components.DuduButton
import me.whynbnb.dudu.ui.components.DuduButtonVariant
import me.whynbnb.dudu.ui.components.DuduIcon
import me.whynbnb.dudu.ui.components.DuduText
import me.whynbnb.dudu.ui.screens.Files.ConnectionTab
import me.whynbnb.dudu.ui.terminal.TerminalCustomAction
import me.whynbnb.dudu.ui.terminal.TerminalCustomKeyGroup
import me.whynbnb.dudu.ui.theme.DuduColors
import me.whynbnb.dudu.ui.theme.DuduShapes
import me.whynbnb.dudu.ui.theme.DuduTypography
import kotlin.math.roundToInt

private val FloatingKeySize = 44.dp

internal data class FloatingTabItem(val id: String, val label: String)

/**
 * Small draggable key that opens a floating panel of terminal controls.
 *
 * The key and its panel are rendered as overlays inside the parent box, so they
 * never reserve terminal layout space. The key position is stored as a fraction
 * of the available drag range, which keeps it reachable across rotations and
 * screen size changes.
 */

internal data class TerminalToolboxActions(
    val tabItems: List<FloatingTabItem>,
    val activeTabId: String?,
    val tabStripVisible: Boolean,
    val showTabStripToggle: Boolean,
    val onSetTabStripHidden: (Boolean) -> Unit,
    val onSelectTab: (String) -> Unit,
    val selectedTab: ConnectionTab,
    val accessoryBarHidden: Boolean,
    val floatingControlsMode: Boolean,
    val onOpenTabs: () -> Unit,
    val onNewSession: () -> Unit,
    val onToggleFiles: () -> Unit,
    val onOpenClipboard: () -> Unit,
    val onOpenSnippets: () -> Unit = {},
    val onAttachFile: () -> Unit = {},
    val onPasteImage: () -> Unit = {},
    val onOpenPromptComposer: () -> Unit = {},
    val onOpenQuickSelect: () -> Unit = {},
    val onOpenGitReview: () -> Unit = {},
    val broadcastEnabled: Boolean = false,
    val onToggleBroadcast: () -> Unit = {},
    val agentAttentionCount: Int = 0,
    val onOpenAgentInbox: () -> Unit = {},
    val onOpenSearch: () -> Unit,
    val onRefreshTerminal: () -> Unit = {},
    val transcriptActive: Boolean,
    val onToggleTranscript: () -> Unit,
    val onSetAccessoryBarHidden: (Boolean) -> Unit,
    val onSetFloatingControlsMode: (Boolean) -> Unit,
    val onOpenSettings: () -> Unit,
    val customKeyGroups: List<TerminalCustomKeyGroup>,
    val showCustomActions: Boolean,
    val onActionClick: (TerminalCustomAction) -> Unit,
    val filteredActions: List<TerminalCustomAction>?,
    val onClearFilter: () -> Unit,
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun TerminalFloatingToolbox(
    actions: TerminalToolboxActions,
    savedX: Float,
    savedY: Float,
    onPositionChange: (Float, Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = DuduColors.current
    val typography = DuduTypography.current
    val density = LocalDensity.current
    val haptics = LocalHapticFeedback.current
    val keyDescription = stringResource(R.string.terminal_toolbox_open)
    val filteredActions = actions.filteredActions
    val onClearFilter = actions.onClearFilter

    var containerSize by remember { mutableStateOf(IntSize.Zero) }
    var panelSize by remember { mutableStateOf(IntSize.Zero) }
    var positionX by remember { mutableFloatStateOf(savedX.coerceIn(0f, 1f)) }
    var positionY by remember { mutableFloatStateOf(savedY.coerceIn(0f, 1f)) }
    var expanded by remember { mutableStateOf(filteredActions != null) }
    var pressed by remember { mutableStateOf(false) }
    var isDragging by remember { mutableStateOf(false) }

    val currentOnPositionChange by rememberUpdatedState(onPositionChange)
    val currentOnClearFilter by rememberUpdatedState(onClearFilter)

    LaunchedEffect(filteredActions) {
        if (filteredActions != null) {
            expanded = true
        }
    }

    val keySizePx = with(density) { FloatingKeySize.toPx() }
    val gapPx = with(density) { 8.dp.toPx() }
    val marginPx = with(density) { 8.dp.toPx() }
    val maxX = (containerSize.width - keySizePx).coerceAtLeast(0f)
    val maxY = (containerSize.height - keySizePx).coerceAtLeast(0f)
    val keyX = positionX * maxX
    val keyY = positionY * maxY

    val preferLeft = keyX + keySizePx / 2f > containerSize.width / 2f
    val rawPanelX = if (preferLeft) keyX - panelSize.width - gapPx else keyX + keySizePx + gapPx
    val panelX =
        rawPanelX.coerceIn(
            marginPx,
            (containerSize.width - panelSize.width - marginPx).coerceAtLeast(marginPx),
        )
    val panelY =
        keyY.coerceIn(
            marginPx,
            (containerSize.height - panelSize.height - marginPx).coerceAtLeast(marginPx),
        )
    val maxPanelHeight =
        with(density) { ((containerSize.height - marginPx * 2).coerceAtLeast(160f)).toDp() }
    val panelTransformOrigin = TransformOrigin(if (preferLeft) 1f else 0f, 0.5f)
    val keyScale by animateFloatAsState(
        targetValue =
            when {
                pressed -> 0.88f
                isDragging -> 1.12f
                expanded -> 1.05f
                else -> 1f
            },
        animationSpec =
            spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMedium,
            ),
        label = "floatingKeyScale",
    )
    val keyAlpha by animateFloatAsState(
        targetValue = if (pressed || isDragging || expanded) 1f else 0.86f,
        animationSpec = tween(220),
        label = "floatingKeyAlpha",
    )
    val keyBackground by animateColorAsState(
        targetValue = if (expanded) colors.surface else colors.surface.copy(alpha = 0.80f),
        animationSpec = tween(180),
        label = "floatingKeyBackground",
    )
    val keyBorder by animateColorAsState(
        targetValue =
            if (expanded) colors.accent.copy(alpha = 0.65f)
            else colors.border.copy(alpha = 0.55f),
        animationSpec = tween(180),
        label = "floatingKeyBorder",
    )
    val keyIconColor by animateColorAsState(
        targetValue = if (expanded) colors.accent else colors.textSecondary,
        animationSpec = tween(180),
        label = "floatingKeyIcon",
    )

    Box(modifier = modifier.onSizeChanged { containerSize = it }) {
        if (expanded) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .pointerInput(Unit) {
                        detectTapGestures {
                            expanded = false
                            currentOnClearFilter()
                        }
                    },
            )
        }

        AnimatedVisibility(
            visible = expanded,
            enter =
                fadeIn(tween(160)) +
                    scaleIn(
                        initialScale = 0.9f,
                        transformOrigin = panelTransformOrigin,
                        animationSpec = tween(190),
                    ),
            exit =
                fadeOut(tween(120)) +
                    scaleOut(
                        targetScale = 0.9f,
                        transformOrigin = panelTransformOrigin,
                        animationSpec = tween(140),
                    ),
            modifier =
                Modifier
                    .offset { IntOffset(panelX.roundToInt(), panelY.roundToInt()) }
                    .onSizeChanged { panelSize = it }
                    .alpha(if (panelSize.width > 0) 1f else 0f),
        ) {
            Box(
                modifier = Modifier
                    .widthIn(min = 200.dp, max = 256.dp)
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
                ToolboxPanelContent(
                    actions = actions,
                    onClose = {
                        expanded = false
                        currentOnClearFilter()
                    },
                )
            }
        }

        Box(
            modifier = Modifier
                .offset { IntOffset(keyX.roundToInt(), keyY.roundToInt()) }
                .size(FloatingKeySize)
                .graphicsLayer {
                    scaleX = keyScale
                    scaleY = keyScale
                    alpha = keyAlpha
                }
                .clip(CircleShape)
                .background(keyBackground, CircleShape)
                .border(1.dp, keyBorder, CircleShape)
                .semantics {
                    contentDescription = keyDescription
                    role = Role.Button
                    onClick(label = keyDescription) {
                        expanded = !expanded
                        if (!expanded) {
                            currentOnClearFilter()
                        }
                        true
                    }
                }
                .pointerInput(maxX, maxY) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        pressed = true
                        var didDrag = false
                        var total = Offset.Zero
                        val slop = viewConfiguration.touchSlop
                        try {
                            while (true) {
                                val event = awaitPointerEvent()
                                val change =
                                    event.changes.firstOrNull { it.id == down.id } ?: break
                                if (!change.pressed) {
                                    if (!didDrag) {
                                        expanded = !expanded
                                        if (!expanded) {
                                            currentOnClearFilter()
                                        }
                                    } else {
                                        currentOnPositionChange(positionX, positionY)
                                    }
                                    break
                                }
                                val delta = change.positionChange()
                                total += delta
                                if (!didDrag && total.getDistance() > slop) {
                                    didDrag = true
                                    isDragging = true
                                    pressed = false
                                    expanded = false
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                                if (didDrag) {
                                    change.consume()
                                    if (maxX > 0f) {
                                        positionX =
                                            ((positionX * maxX + delta.x) / maxX).coerceIn(0f, 1f)
                                    }
                                    if (maxY > 0f) {
                                        positionY =
                                            ((positionY * maxY + delta.y) / maxY).coerceIn(0f, 1f)
                                    }
                                }
                            }
                        } finally {
                            pressed = false
                            isDragging = false
                        }
                    }
                },
            contentAlignment = Alignment.Center,
        ) {
            Crossfade(
                targetState = expanded,
                animationSpec = tween(180),
                label = "floatingKeyIcon",
            ) { isExpanded ->
                DuduText(
                    text = if (isExpanded) "×" else "⋯",
                    style = typography.label,
                    color = keyIconColor,
                )
            }
        }
    }
}

@Composable
internal fun ToolboxPanelContent(
    actions: TerminalToolboxActions,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = DuduColors.current
    val typography = DuduTypography.current
    val tabItems = actions.tabItems
    val activeTabId = actions.activeTabId
    val tabStripVisible = actions.tabStripVisible
    val showTabStripToggle = actions.showTabStripToggle
    val onSetTabStripHidden = actions.onSetTabStripHidden
    val onSelectTab = actions.onSelectTab
    val selectedTab = actions.selectedTab
    val accessoryBarHidden = actions.accessoryBarHidden
    val floatingControlsMode = actions.floatingControlsMode
    val onOpenTabs = actions.onOpenTabs
    val onNewSession = actions.onNewSession
    val onToggleFiles = actions.onToggleFiles
    val onOpenClipboard = actions.onOpenClipboard
    val onOpenSnippets = actions.onOpenSnippets
    val onAttachFile = actions.onAttachFile
    val onPasteImage = actions.onPasteImage
    val onOpenPromptComposer = actions.onOpenPromptComposer
    val onOpenQuickSelect = actions.onOpenQuickSelect
    val onOpenGitReview = actions.onOpenGitReview
    val broadcastEnabled = actions.broadcastEnabled
    val onToggleBroadcast = actions.onToggleBroadcast
    val agentAttentionCount = actions.agentAttentionCount
    val onOpenAgentInbox = actions.onOpenAgentInbox
    val onOpenSearch = actions.onOpenSearch
    val onRefreshTerminal = actions.onRefreshTerminal
    val transcriptActive = actions.transcriptActive
    val onToggleTranscript = actions.onToggleTranscript
    val onSetAccessoryBarHidden = actions.onSetAccessoryBarHidden
    val onSetFloatingControlsMode = actions.onSetFloatingControlsMode
    val onOpenSettings = actions.onOpenSettings
    val customKeyGroups = actions.customKeyGroups
    val showCustomActions = actions.showCustomActions
    val onActionClick = actions.onActionClick
    val filteredActions = actions.filteredActions
    val onClearFilter = actions.onClearFilter
    var selectedGroupKey by remember { mutableStateOf<String?>(null) }
    var tabListExpanded by remember { mutableStateOf(false) }
    var showMoreActions by remember { mutableStateOf(filteredActions != null) }
    val selectedGroup =
        remember(selectedGroupKey, customKeyGroups) {
            customKeyGroups.firstOrNull { it.keyLabel == selectedGroupKey }
        }

    LaunchedEffect(filteredActions) {
        if (filteredActions != null) {
            selectedGroupKey = null
            tabListExpanded = false
            showMoreActions = true
        }
    }

    Column(
        modifier = modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        DuduIcon(
                            icon = DuduIcon.Tune,
                            color = colors.accent,
                            size = 15.dp,
                        )
                        DuduText(
                            stringResource(R.string.terminal_toolbox_title),
                            style = typography.labelSmall,
                            color = colors.textSecondary,
                        )
                    }

                    if (tabItems.isNotEmpty()) {
                        val activeTab =
                            tabItems.firstOrNull { it.id == activeTabId } ?: tabItems.first()
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(DuduShapes.small)
                                    .background(colors.surfaceVariant)
                                    .clickable { tabListExpanded = !tabListExpanded }
                                    .heightIn(min = 44.dp)
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                DuduText(
                                    text = activeTab.label,
                                    style = typography.labelSmall,
                                    color = colors.accent,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                DuduText(
                                    text = "${tabItems.size}",
                                    style = typography.labelSmall,
                                    color = colors.textMuted,
                                )
                                DuduText(
                                    text = if (tabListExpanded) "▴" else "▾",
                                    style = typography.labelSmall,
                                    color = colors.textMuted,
                                )
                            }
                            if (tabListExpanded) {
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    tabItems.forEach { tab ->
                                        val isActive = tab.id == activeTabId
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(DuduShapes.small)
                                                .background(
                                                    if (isActive) colors.accent.copy(alpha = 0.16f)
                                                    else Color.Transparent,
                                                )
                                                .clickable {
                                                    tabListExpanded = false
                                                    onClose()
                                                    selectedGroupKey = null
                                                    onSelectTab(tab.id)
                                                }
                                                .heightIn(min = 44.dp)
                                                .padding(horizontal = 10.dp, vertical = 7.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            DuduText(
                                                text = tab.label,
                                                style = typography.labelSmall,
                                                color = if (isActive) colors.accent else colors.textPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f),
                                            )
                                            if (isActive) {
                                                DuduText(
                                                    text = "✓",
                                                    style = typography.labelSmall,
                                                    color = colors.accent,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    val primaryActions =
                        listOf(
                            ToolboxPrimaryAction(
                                icon = DuduIcon.Tabs,
                                label = stringResource(R.string.tabs_header),
                                badge = tabItems.size.takeIf { it > 0 }?.toString(),
                                onClick = {
                                    onClose()
                                    selectedGroupKey = null
                                    onOpenTabs()
                                },
                            ),
                            ToolboxPrimaryAction(
                                icon = DuduIcon.Add,
                                label = stringResource(R.string.terminal_toolbox_new_connection),
                                onClick = {
                                    onClose()
                                    selectedGroupKey = null
                                    onNewSession()
                                },
                            ),
                            ToolboxPrimaryAction(
                                icon =
                                    if (selectedTab == ConnectionTab.Files) {
                                        DuduIcon.Terminal
                                    } else {
                                        DuduIcon.Folder
                                    },
                                label =
                                    stringResource(
                                        if (selectedTab == ConnectionTab.Files) {
                                            R.string.terminal_toolbox_terminal
                                        } else {
                                            R.string.terminal_toolbox_files
                                        },
                                    ),
                                active = selectedTab == ConnectionTab.Files,
                                onClick = {
                                    onClose()
                                    selectedGroupKey = null
                                    onToggleFiles()
                                },
                            ),
                            ToolboxPrimaryAction(
                                icon = DuduIcon.Clipboard,
                                label = stringResource(R.string.terminal_toolbox_clipboard),
                                onClick = {
                                    onClose()
                                    selectedGroupKey = null
                                    onOpenClipboard()
                                },
                            ),
                        )
                    ToolboxPrimaryGrid(primaryActions)

                    if (filteredActions != null) {
                        ToolboxSectionHeader(stringResource(R.string.settings_custom_actions))
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            filteredActions.forEach { action ->
                                ToolboxRow(
                                    icon = DuduIcon.Play,
                                    label = action.label,
                                    description = "",
                                    onClick = {
                                        onActionClick(action)
                                        onClearFilter()
                                        onClose()
                                        selectedGroupKey = null
                                    },
                                )
                            }
                            ToolboxRow(
                                icon = DuduIcon.Back,
                                label = stringResource(R.string.action_back),
                                description = "",
                                onClick = {
                                    onClearFilter()
                                    selectedGroupKey = null
                                },
                            )
                        }
                    } else if (showCustomActions && customKeyGroups.isNotEmpty()) {
                        ToolboxSectionHeader(stringResource(R.string.settings_custom_actions))
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            if (selectedGroup == null) {
                                customKeyGroups.forEach { group ->
                                    ToolboxRow(
                                        icon = DuduIcon.Play,
                                        label = group.keyLabel,
                                        description =
                                            if (group.actions.size > 1) {
                                                stringResource(
                                                    R.string.terminal_toolbox_actions_count,
                                                    group.actions.size,
                                                )
                                            } else {
                                                group.actions.firstOrNull()?.label.orEmpty()
                                            },
                                        onClick = {
                                            if (group.actions.size == 1) {
                                                onActionClick(group.actions.first())
                                                onClose()
                                                selectedGroupKey = null
                                            } else {
                                                selectedGroupKey = group.keyLabel
                                            }
                                        },
                                    )
                                }
                            } else {
                                selectedGroup.actions.forEach { action ->
                                    ToolboxRow(
                                        icon = DuduIcon.Play,
                                        label = action.label,
                                        description = "",
                                        onClick = {
                                            onActionClick(action)
                                            onClose()
                                            selectedGroupKey = null
                                        },
                                    )
                                }
                                ToolboxRow(
                                    icon = DuduIcon.Back,
                                    label = stringResource(R.string.action_back),
                                    description = "",
                                    onClick = { selectedGroupKey = null },
                                )
                            }
                        }
                    }

                    ToolboxMoreButton(
                        expanded = showMoreActions,
                        onClick = {
                            showMoreActions = !showMoreActions
                            selectedGroupKey = null
                        },
                    )

                    if (showMoreActions) {
                        val inputActions =
                            listOf(
                                ToolboxEntry(
                                    icon = DuduIcon.Edit,
                                    label = stringResource(R.string.terminal_toolbox_prompt),
                                    description =
                                        stringResource(R.string.terminal_toolbox_desc_prompt),
                                    onClick = {
                                        onClose()
                                        selectedGroupKey = null
                                        onOpenPromptComposer()
                                    },
                                ),
                                ToolboxEntry(
                                    icon = DuduIcon.Snippet,
                                    label = stringResource(R.string.terminal_toolbox_snippets),
                                    description =
                                        stringResource(R.string.terminal_toolbox_desc_snippets),
                                    onClick = {
                                        onClose()
                                        selectedGroupKey = null
                                        onOpenSnippets()
                                    },
                                ),
                                ToolboxEntry(
                                    icon = DuduIcon.Upload,
                                    label = stringResource(R.string.terminal_toolbox_attach),
                                    description =
                                        stringResource(R.string.terminal_toolbox_desc_attach),
                                    onClick = {
                                        onClose()
                                        selectedGroupKey = null
                                        onAttachFile()
                                    },
                                ),
                                ToolboxEntry(
                                    icon = DuduIcon.Image,
                                    label = stringResource(R.string.terminal_toolbox_paste_image),
                                    description =
                                        stringResource(R.string.terminal_toolbox_desc_paste_image),
                                    onClick = {
                                        onClose()
                                        selectedGroupKey = null
                                        onPasteImage()
                                    },
                                ),
                                ToolboxEntry(
                                    icon = DuduIcon.Broadcast,
                                    label = stringResource(R.string.terminal_toolbox_broadcast),
                                    description =
                                        stringResource(R.string.terminal_toolbox_desc_broadcast),
                                    active = broadcastEnabled,
                                    onClick = {
                                        onClose()
                                        selectedGroupKey = null
                                        onToggleBroadcast()
                                    },
                                ),
                            )
                        val toolActions =
                            listOf(
                                ToolboxEntry(
                                    icon = DuduIcon.Link,
                                    label = stringResource(R.string.terminal_toolbox_links),
                                    description =
                                        stringResource(R.string.terminal_toolbox_desc_links),
                                    onClick = {
                                        onClose()
                                        selectedGroupKey = null
                                        onOpenQuickSelect()
                                    },
                                ),
                                ToolboxEntry(
                                    icon = DuduIcon.Git,
                                    label = stringResource(R.string.terminal_toolbox_git),
                                    description = stringResource(R.string.terminal_toolbox_desc_git),
                                    onClick = {
                                        onClose()
                                        selectedGroupKey = null
                                        onOpenGitReview()
                                    },
                                ),
                                ToolboxEntry(
                                    icon = DuduIcon.Bell,
                                    label = stringResource(R.string.terminal_toolbox_agent),
                                    description =
                                        stringResource(R.string.terminal_toolbox_desc_agent),
                                    active = agentAttentionCount > 0,
                                    badge =
                                        agentAttentionCount.takeIf { it > 0 }?.toString(),
                                    onClick = {
                                        onClose()
                                        selectedGroupKey = null
                                        onOpenAgentInbox()
                                    },
                                ),
                                ToolboxEntry(
                                    icon = DuduIcon.Search,
                                    label = stringResource(R.string.terminal_toolbox_search),
                                    description =
                                        stringResource(R.string.terminal_toolbox_desc_search),
                                    onClick = {
                                        onClose()
                                        selectedGroupKey = null
                                        onOpenSearch()
                                    },
                                ),
                                ToolboxEntry(
                                    icon = DuduIcon.Refresh,
                                    label = stringResource(R.string.terminal_toolbox_refresh),
                                    description =
                                        stringResource(R.string.terminal_toolbox_desc_refresh),
                                    onClick = {
                                        onClose()
                                        selectedGroupKey = null
                                        onRefreshTerminal()
                                    },
                                ),
                                ToolboxEntry(
                                    icon = DuduIcon.Record,
                                    label =
                                        stringResource(
                                            if (transcriptActive) {
                                                R.string.terminal_toolbox_log_stop
                                            } else {
                                                R.string.terminal_toolbox_log
                                            },
                                        ),
                                    description =
                                        stringResource(R.string.terminal_toolbox_desc_log),
                                    active = transcriptActive,
                                    onClick = {
                                        onClose()
                                        selectedGroupKey = null
                                        onToggleTranscript()
                                    },
                                ),
                            )
                        val displayActions =
                            buildList {
                                if (showTabStripToggle) {
                                    add(
                                        ToolboxEntry(
                                            icon = DuduIcon.TabBar,
                                            label =
                                                stringResource(
                                                    R.string.terminal_toolbox_tab_strip
                                                ),
                                            description =
                                                stringResource(
                                                    R.string.terminal_toolbox_desc_tab_strip
                                                ),
                                            active = tabStripVisible,
                                            onClick = {
                                                onSetTabStripHidden(tabStripVisible)
                                            },
                                        )
                                    )
                                }
                                add(
                                    ToolboxEntry(
                                        icon = DuduIcon.Keyboard,
                                        label =
                                            stringResource(R.string.terminal_toolbox_accessory),
                                        description =
                                            stringResource(
                                                R.string.terminal_toolbox_desc_accessory
                                            ),
                                        active = !accessoryBarHidden,
                                        onClick = {
                                            onSetAccessoryBarHidden(!accessoryBarHidden)
                                        },
                                    )
                                )
                                add(
                                    ToolboxEntry(
                                        icon = DuduIcon.Floating,
                                        label =
                                            stringResource(R.string.terminal_toolbox_float),
                                        description =
                                            stringResource(R.string.terminal_toolbox_desc_float),
                                        active = floatingControlsMode,
                                        onClick = {
                                            onSetFloatingControlsMode(!floatingControlsMode)
                                        },
                                    )
                                )
                                add(
                                    ToolboxEntry(
                                        icon = DuduIcon.Settings,
                                        label = stringResource(R.string.settings_title),
                                        description =
                                            stringResource(R.string.terminal_toolbox_desc_settings),
                                        onClick = {
                                            onClose()
                                            selectedGroupKey = null
                                            onOpenSettings()
                                        },
                                    )
                                )
                            }
                        ToolboxSection(stringResource(R.string.terminal_toolbox_section_input), inputActions)
                        ToolboxSection(stringResource(R.string.terminal_toolbox_section_tools), toolActions)
                        ToolboxSection(stringResource(R.string.terminal_toolbox_section_display), displayActions)
                    }
    }
}

private data class ToolboxPrimaryAction(
    val icon: DuduIcon,
    val label: String,
    val active: Boolean = false,
    val badge: String? = null,
    val onClick: () -> Unit,
)

private data class ToolboxEntry(
    val icon: DuduIcon,
    val label: String,
    val description: String,
    val active: Boolean = false,
    val badge: String? = null,
    val onClick: () -> Unit,
)

@Composable
private fun ToolboxPrimaryGrid(actions: List<ToolboxPrimaryAction>) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        actions.chunked(2).forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                row.forEach { action ->
                    Box(modifier = Modifier.weight(1f)) { ToolboxPrimaryTile(action) }
                }
                if (row.size == 1) {
                    Box(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun ToolboxPrimaryTile(action: ToolboxPrimaryAction) {
    val colors = DuduColors.current
    val typography = DuduTypography.current
    val backgroundColor by animateColorAsState(
        targetValue = if (action.active) colors.accent.copy(alpha = 0.20f) else colors.surfaceVariant,
        animationSpec = tween(160),
        label = "toolboxPrimaryBackground",
    )
    val contentColor by animateColorAsState(
        targetValue = if (action.active) colors.accent else colors.textPrimary,
        animationSpec = tween(160),
        label = "toolboxPrimaryContent",
    )
    DuduButton(
        onClick = action.onClick,
        modifier = Modifier.fillMaxWidth(),
        variant = DuduButtonVariant.Ghost,
        backgroundColor = backgroundColor,
        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 7.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            DuduIcon(icon = action.icon, color = contentColor, size = 17.dp)
            DuduText(
                text = action.label,
                style = typography.labelSmall,
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            action.badge?.let { badge ->
                DuduText(
                    text = badge,
                    style = typography.labelSmall,
                    color = colors.textMuted,
                )
            }
        }
    }
}

@Composable
private fun ToolboxMoreButton(expanded: Boolean, onClick: () -> Unit) {
    val colors = DuduColors.current
    val typography = DuduTypography.current
    DuduButton(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        variant = DuduButtonVariant.Ghost,
        backgroundColor = colors.surfaceVariant.copy(alpha = 0.65f),
        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            DuduIcon(
                icon = if (expanded) DuduIcon.ChevronDown else DuduIcon.More,
                color = colors.textSecondary,
                size = 16.dp,
            )
            DuduText(
                text =
                    stringResource(
                        if (expanded) R.string.terminal_toolbox_less
                        else R.string.terminal_toolbox_more
                    ),
                style = typography.labelSmall,
                color = colors.textSecondary,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun ToolboxSectionHeader(title: String) {
    val colors = DuduColors.current
    val typography = DuduTypography.current
    DuduText(
        text = title,
        style = typography.labelSmall,
        color = colors.textMuted,
        modifier = Modifier.padding(start = 2.dp, top = 2.dp),
    )
}

@Composable
private fun ToolboxSection(title: String, entries: List<ToolboxEntry>) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        ToolboxSectionHeader(title)
        entries.forEach { entry ->
            ToolboxRow(
                icon = entry.icon,
                label = entry.label,
                description = entry.description,
                active = entry.active,
                badge = entry.badge,
                onClick = entry.onClick,
            )
        }
    }
}

@Composable
private fun ToolboxRow(
    icon: DuduIcon,
    label: String,
    description: String,
    onClick: () -> Unit,
    active: Boolean = false,
    badge: String? = null,
) {
    val colors = DuduColors.current
    val typography = DuduTypography.current
    val haptics = LocalHapticFeedback.current
    val hasDescription = description.isNotBlank()
    var showDescription by remember(label, description) { mutableStateOf(false) }
    val backgroundColor by animateColorAsState(
        targetValue = if (active) colors.accent.copy(alpha = 0.16f) else colors.surfaceVariant,
        animationSpec = tween(160),
        label = "toolboxRowBackground",
    )
    val contentColor by animateColorAsState(
        targetValue = if (active) colors.accent else colors.textPrimary,
        animationSpec = tween(160),
        label = "toolboxRowContent",
    )
    DuduButton(
        onClick = onClick,
        onLongClick =
            if (hasDescription) {
                {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    showDescription = !showDescription
                }
            } else {
                null
            },
        modifier = Modifier.fillMaxWidth(),
        variant = DuduButtonVariant.Ghost,
        backgroundColor = backgroundColor,
        contentDescription = if (hasDescription) "$label. $description" else label,
        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier =
                    Modifier.size(28.dp)
                        .clip(DuduShapes.small)
                        .background(
                            if (active) colors.accent.copy(alpha = 0.18f)
                            else colors.background.copy(alpha = 0.45f)
                        ),
                contentAlignment = Alignment.Center,
            ) {
                DuduIcon(icon = icon, color = contentColor, size = 16.dp)
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(1.dp),
            ) {
                DuduText(
                    text = label,
                    style = typography.labelSmall,
                    color = contentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (showDescription && hasDescription) {
                    DuduText(
                        text = description,
                        style = typography.bodySmall,
                        color = colors.textMuted,
                        maxLines = 4,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            if (badge != null) {
                DuduText(
                    text = badge,
                    style = typography.labelSmall,
                    color = colors.accent,
                )
            }
            if (active) {
                DuduIcon(
                    icon = DuduIcon.Check,
                    color = colors.accent,
                    size = 15.dp,
                )
            }
        }
    }
}
