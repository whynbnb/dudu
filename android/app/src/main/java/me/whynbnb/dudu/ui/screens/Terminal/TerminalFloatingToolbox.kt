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
import me.whynbnb.dudu.ui.components.DuduText
import me.whynbnb.dudu.ui.screens.Files.ConnectionTab
import me.whynbnb.dudu.ui.terminal.TerminalCustomAction
import me.whynbnb.dudu.ui.terminal.TerminalCustomKeyGroup
import me.whynbnb.dudu.ui.theme.DuduColors
import me.whynbnb.dudu.ui.theme.DuduShapes
import me.whynbnb.dudu.ui.theme.DuduTypography
import kotlin.math.roundToInt

private val FloatingKeySize = 38.dp

internal data class FloatingTabItem(val id: String, val label: String)

/**
 * Small draggable key that opens a floating panel of terminal controls.
 *
 * The key and its panel are rendered as overlays inside the parent box, so they
 * never reserve terminal layout space. The key position is stored as a fraction
 * of the available drag range, which keeps it reachable across rotations and
 * screen size changes.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun TerminalFloatingToolbox(
    savedX: Float,
    savedY: Float,
    onPositionChange: (Float, Float) -> Unit,
    modifier: Modifier = Modifier,
    tabItems: List<FloatingTabItem>,
    activeTabId: String?,
    tabStripVisible: Boolean,
    showTabStripToggle: Boolean,
    onSetTabStripHidden: (Boolean) -> Unit,
    onSelectTab: (String) -> Unit,
    selectedTab: ConnectionTab,
    accessoryBarHidden: Boolean,
    floatingControlsMode: Boolean,
    onOpenTabs: () -> Unit,
    onNewSession: () -> Unit,
    onToggleFiles: () -> Unit,
    onOpenClipboard: () -> Unit,
    onOpenSnippets: () -> Unit = {},
    onAttachFile: () -> Unit = {},
    onPasteImage: () -> Unit = {},
    onOpenPromptComposer: () -> Unit = {},
    onOpenQuickSelect: () -> Unit = {},
    onOpenGitReview: () -> Unit = {},
    broadcastEnabled: Boolean = false,
    onToggleBroadcast: () -> Unit = {},
    agentAttentionCount: Int = 0,
    onOpenAgentInbox: () -> Unit = {},
    onOpenSearch: () -> Unit,
    onRefreshTerminal: () -> Unit = {},
    transcriptActive: Boolean,
    onToggleTranscript: () -> Unit,
    onSetAccessoryBarHidden: (Boolean) -> Unit,
    onSetFloatingControlsMode: (Boolean) -> Unit,
    onOpenSettings: () -> Unit,
    customKeyGroups: List<TerminalCustomKeyGroup>,
    showCustomActions: Boolean,
    onActionClick: (TerminalCustomAction) -> Unit,
    filteredActions: List<TerminalCustomAction>?,
    onClearFilter: () -> Unit,
) {
    val colors = DuduColors.current
    val typography = DuduTypography.current
    val density = LocalDensity.current
    val haptics = LocalHapticFeedback.current
    val keyDescription = stringResource(R.string.terminal_toolbox_open)

    var containerSize by remember { mutableStateOf(IntSize.Zero) }
    var panelSize by remember { mutableStateOf(IntSize.Zero) }
    var positionX by remember { mutableFloatStateOf(savedX.coerceIn(0f, 1f)) }
    var positionY by remember { mutableFloatStateOf(savedY.coerceIn(0f, 1f)) }
    var expanded by remember { mutableStateOf(filteredActions != null) }
    var selectedGroupKey by remember { mutableStateOf<String?>(null) }
    var tabListExpanded by remember { mutableStateOf(false) }
    var pressed by remember { mutableStateOf(false) }
    var isDragging by remember { mutableStateOf(false) }

    val currentOnPositionChange by rememberUpdatedState(onPositionChange)
    val currentOnClearFilter by rememberUpdatedState(onClearFilter)
    val selectedGroup =
        remember(selectedGroupKey, customKeyGroups) {
            customKeyGroups.firstOrNull { it.keyLabel == selectedGroupKey }
        }

    LaunchedEffect(filteredActions) {
        if (filteredActions != null) {
            expanded = true
            selectedGroupKey = null
            tabListExpanded = false
        }
    }

    LaunchedEffect(expanded) {
        if (!expanded) {
            tabListExpanded = false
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
                            selectedGroupKey = null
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
                Column(
                    modifier =
                        Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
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
                                                    expanded = false
                                                    selectedGroupKey = null
                                                    onSelectTab(tab.id)
                                                }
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

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        ToolboxChip(
                            label =
                                if (tabItems.isNotEmpty()) {
                                    "${stringResource(R.string.tabs_header)} ${tabItems.size}"
                                } else {
                                    stringResource(R.string.tabs_header)
                                },
                            onClick = {
                                expanded = false
                                selectedGroupKey = null
                                onOpenTabs()
                            },
                        )
                        ToolboxChip(
                            label = stringResource(R.string.tab_new),
                            onClick = {
                                expanded = false
                                selectedGroupKey = null
                                onNewSession()
                            },
                        )
                        if (showTabStripToggle) {
                            ToolboxChip(
                                label = stringResource(R.string.terminal_toolbox_tab_strip),
                                active = tabStripVisible,
                                onClick = { onSetTabStripHidden(tabStripVisible) },
                            )
                        }
                        ToolboxChip(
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
                                expanded = false
                                selectedGroupKey = null
                                onToggleFiles()
                            },
                        )
                        ToolboxChip(
                            label = stringResource(R.string.terminal_toolbox_clipboard),
                            onClick = {
                                expanded = false
                                selectedGroupKey = null
                                onOpenClipboard()
                            },
                        )
                        ToolboxChip(
                            label = stringResource(R.string.terminal_toolbox_snippets),
                            onClick = {
                                expanded = false
                                selectedGroupKey = null
                                onOpenSnippets()
                            },
                        )
                        ToolboxChip(
                            label = stringResource(R.string.terminal_toolbox_attach),
                            onClick = {
                                expanded = false
                                selectedGroupKey = null
                                onAttachFile()
                            },
                        )
                        ToolboxChip(
                            label = stringResource(R.string.terminal_toolbox_paste_image),
                            onClick = {
                                expanded = false
                                selectedGroupKey = null
                                onPasteImage()
                            },
                        )
                        ToolboxChip(
                            label = stringResource(R.string.terminal_toolbox_prompt),
                            onClick = {
                                expanded = false
                                selectedGroupKey = null
                                onOpenPromptComposer()
                            },
                        )
                        ToolboxChip(
                            label = stringResource(R.string.terminal_toolbox_links),
                            onClick = {
                                expanded = false
                                selectedGroupKey = null
                                onOpenQuickSelect()
                            },
                        )
                        ToolboxChip(
                            label = stringResource(R.string.terminal_toolbox_git),
                            onClick = {
                                expanded = false
                                selectedGroupKey = null
                                onOpenGitReview()
                            },
                        )
                        ToolboxChip(
                            label = stringResource(R.string.terminal_toolbox_broadcast),
                            active = broadcastEnabled,
                            onClick = {
                                expanded = false
                                selectedGroupKey = null
                                onToggleBroadcast()
                            },
                        )
                        ToolboxChip(
                            label =
                                if (agentAttentionCount > 0) {
                                    "${stringResource(R.string.terminal_toolbox_agent)} $agentAttentionCount"
                                } else {
                                    stringResource(R.string.terminal_toolbox_agent)
                                },
                            active = agentAttentionCount > 0,
                            onClick = {
                                expanded = false
                                selectedGroupKey = null
                                onOpenAgentInbox()
                            },
                        )
                        ToolboxChip(
                            label = stringResource(R.string.terminal_toolbox_search),
                            onClick = {
                                expanded = false
                                selectedGroupKey = null
                                onOpenSearch()
                            },
                        )
                        ToolboxChip(
                            label = stringResource(R.string.terminal_toolbox_refresh),
                            onClick = {
                                expanded = false
                                selectedGroupKey = null
                                onRefreshTerminal()
                            },
                        )
                        ToolboxChip(
                            label =
                                stringResource(
                                    if (transcriptActive) R.string.terminal_toolbox_log_stop
                                    else R.string.terminal_toolbox_log
                                ),
                            active = transcriptActive,
                            onClick = {
                                expanded = false
                                selectedGroupKey = null
                                onToggleTranscript()
                            },
                        )
                        ToolboxChip(
                            label = stringResource(R.string.terminal_toolbox_accessory),
                            active = !accessoryBarHidden,
                            onClick = { onSetAccessoryBarHidden(!accessoryBarHidden) },
                        )
                        ToolboxChip(
                            label = stringResource(R.string.terminal_toolbox_float),
                            active = floatingControlsMode,
                            onClick = { onSetFloatingControlsMode(!floatingControlsMode) },
                        )
                        ToolboxChip(
                            label = stringResource(R.string.settings_title),
                            onClick = {
                                expanded = false
                                selectedGroupKey = null
                                onOpenSettings()
                            },
                        )
                    }

                    if (filteredActions != null) {
                        DuduText(
                            stringResource(R.string.settings_custom_actions),
                            style = typography.labelSmall,
                            color = colors.textSecondary,
                            modifier = Modifier.padding(top = 2.dp),
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            filteredActions.forEach { action ->
                                ToolboxChip(
                                    label = action.label,
                                    onClick = {
                                        onActionClick(action)
                                        currentOnClearFilter()
                                        expanded = false
                                        selectedGroupKey = null
                                    },
                                )
                            }
                            ToolboxChip(
                                label = "<",
                                onClick = {
                                    currentOnClearFilter()
                                    selectedGroupKey = null
                                },
                            )
                        }
                    } else if (showCustomActions && customKeyGroups.isNotEmpty()) {
                        DuduText(
                            stringResource(R.string.settings_custom_actions),
                            style = typography.labelSmall,
                            color = colors.textSecondary,
                            modifier = Modifier.padding(top = 2.dp),
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            if (selectedGroup == null) {
                                customKeyGroups.forEach { group ->
                                    ToolboxChip(
                                        label = group.keyLabel,
                                        onClick = {
                                            if (group.actions.size == 1) {
                                                onActionClick(group.actions.first())
                                                expanded = false
                                                selectedGroupKey = null
                                            } else {
                                                selectedGroupKey = group.keyLabel
                                            }
                                        },
                                    )
                                }
                            } else {
                                selectedGroup.actions.forEach { action ->
                                    ToolboxChip(
                                        label = action.label,
                                        onClick = {
                                            onActionClick(action)
                                            expanded = false
                                            selectedGroupKey = null
                                        },
                                    )
                                }
                                ToolboxChip(
                                    label = "<",
                                    onClick = { selectedGroupKey = null },
                                )
                            }
                        }
                    }
                }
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
                            selectedGroupKey = null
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
                                            selectedGroupKey = null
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
                                    selectedGroupKey = null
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
private fun ToolboxChip(
    label: String,
    onClick: () -> Unit,
    active: Boolean = false,
) {
    val colors = DuduColors.current
    val typography = DuduTypography.current
    val backgroundColor by animateColorAsState(
        targetValue = if (active) colors.accent.copy(alpha = 0.20f) else colors.surfaceVariant,
        animationSpec = tween(160),
        label = "toolboxChipBackground",
    )
    val textColor by animateColorAsState(
        targetValue = if (active) colors.accent else colors.textPrimary,
        animationSpec = tween(160),
        label = "toolboxChipText",
    )
    DuduButton(
        onClick = onClick,
        variant = DuduButtonVariant.Ghost,
        backgroundColor = backgroundColor,
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
    ) {
        DuduText(
            text = label,
            style = typography.labelSmall,
            color = textColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
