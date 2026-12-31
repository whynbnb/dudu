package me.whynbnb.dudu.ui.screens.Terminal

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
    tabCount: Int,
    selectedTab: ConnectionTab,
    accessoryBarHidden: Boolean,
    floatingControlsMode: Boolean,
    onOpenTabs: () -> Unit,
    onNewSession: () -> Unit,
    onToggleFiles: () -> Unit,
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

        if (expanded) {
            Box(
                modifier = Modifier
                    .offset { IntOffset(panelX.roundToInt(), panelY.roundToInt()) }
                    .onSizeChanged { panelSize = it }
                    .alpha(if (panelSize.width > 0) 1f else 0f)
                    .widthIn(min = 200.dp, max = 256.dp)
                    .heightIn(max = maxPanelHeight)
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

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        ToolboxChip(
                            label =
                                if (tabCount > 0) {
                                    "${stringResource(R.string.tabs_header)} $tabCount"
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
                .clip(CircleShape)
                .background(
                    if (expanded) colors.surface else colors.surface.copy(alpha = 0.78f),
                    CircleShape,
                )
                .border(
                    1.dp,
                    colors.border.copy(alpha = if (expanded) 0.7f else 0.55f),
                    CircleShape,
                )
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
                        var dragging = false
                        var total = Offset.Zero
                        val slop = viewConfiguration.touchSlop
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) {
                                if (!dragging) {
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
                            if (!dragging && total.getDistance() > slop) {
                                dragging = true
                                expanded = false
                                selectedGroupKey = null
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                            if (dragging) {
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
                    }
                },
            contentAlignment = Alignment.Center,
        ) {
            DuduText(
                text = if (expanded) "×" else "⋯",
                style = typography.label,
                color = if (expanded) colors.textPrimary else colors.textSecondary,
            )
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
    DuduButton(
        onClick = onClick,
        variant = DuduButtonVariant.Ghost,
        backgroundColor =
            if (active) colors.accent.copy(alpha = 0.18f) else colors.surfaceVariant,
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
    ) {
        DuduText(
            text = label,
            style = typography.labelSmall,
            color = if (active) colors.accent else colors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
