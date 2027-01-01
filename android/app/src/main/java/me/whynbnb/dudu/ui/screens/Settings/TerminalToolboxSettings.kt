package me.whynbnb.dudu.ui.screens.Settings

import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import me.whynbnb.dudu.R
import me.whynbnb.dudu.ui.components.DuduIcon
import me.whynbnb.dudu.ui.components.DuduSwitch
import me.whynbnb.dudu.ui.components.DuduText
import me.whynbnb.dudu.ui.screens.Terminal.TerminalToolboxItem
import me.whynbnb.dudu.ui.screens.Terminal.TerminalToolboxStore
import me.whynbnb.dudu.ui.theme.DuduColors
import me.whynbnb.dudu.ui.theme.DuduTypography
import kotlin.math.roundToInt

private val ToolboxCustomizeRowHeight = 56.dp

@Composable
internal fun TerminalToolboxItemsCustomizer(
    order: List<String>,
    hiddenIds: Set<String>,
    onOrderChange: (List<String>) -> Unit,
    onHiddenChange: (String, Boolean) -> Unit,
) {
    val density = LocalDensity.current
    val reorderStepPx = with(density) { ToolboxCustomizeRowHeight.toPx() }
    var draftOrder by remember {
        mutableStateOf(TerminalToolboxStore.normalizeOrder(order))
    }
    LaunchedEffect(order) {
        draftOrder = TerminalToolboxStore.normalizeOrder(order)
    }
    var draggingItemId by remember { mutableStateOf<String?>(null) }
    var dragRemainderPx by remember { mutableFloatStateOf(0f) }
    var dragOffsetPx by remember { mutableFloatStateOf(0f) }

    fun moveItem(id: String, direction: Int): Boolean {
        val fromIndex = draftOrder.indexOf(id)
        if (fromIndex < 0) return false
        val toIndex = (fromIndex + direction).coerceIn(0, draftOrder.lastIndex)
        if (toIndex == fromIndex) return false
        val updated = draftOrder.toMutableList()
        val moved = updated.removeAt(fromIndex)
        updated.add(toIndex, moved)
        draftOrder = updated
        return true
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        draftOrder.forEach { id ->
            val item = TerminalToolboxItem.fromId(id) ?: return@forEach
            key(id) {
                val label = toolboxItemLabel(item)
                val description = toolboxItemDescription(item)
                val isDragging = draggingItemId == id
                ToolboxCustomizeRow(
                    item = item,
                    label = label,
                    description = description,
                    checked = id !in hiddenIds,
                    dragging = isDragging,
                    dragOffsetPx = if (isDragging) dragOffsetPx else 0f,
                    onCheckedChange = { checked -> onHiddenChange(id, !checked) },
                    onReorderStart = {
                        draggingItemId = id
                        dragRemainderPx = 0f
                        dragOffsetPx = 0f
                    },
                    onReorderDrag = reorder@{ deltaY ->
                        val draggingId = draggingItemId ?: return@reorder
                        dragRemainderPx += deltaY
                        dragOffsetPx += deltaY
                        while (dragRemainderPx >= reorderStepPx) {
                            if (!moveItem(draggingId, 1)) break
                            dragRemainderPx -= reorderStepPx
                            dragOffsetPx -= reorderStepPx
                        }
                        while (dragRemainderPx <= -reorderStepPx) {
                            if (!moveItem(draggingId, -1)) break
                            dragRemainderPx += reorderStepPx
                            dragOffsetPx += reorderStepPx
                        }
                    },
                    onReorderEnd = {
                        if (draggingItemId != null) {
                            onOrderChange(draftOrder)
                        }
                        draggingItemId = null
                        dragRemainderPx = 0f
                        dragOffsetPx = 0f
                    },
                )
            }
        }
    }
}

@Composable
private fun ToolboxCustomizeRow(
    item: TerminalToolboxItem,
    label: String,
    description: String,
    checked: Boolean,
    dragging: Boolean,
    dragOffsetPx: Float,
    onCheckedChange: (Boolean) -> Unit,
    onReorderStart: () -> Unit,
    onReorderDrag: (Float) -> Unit,
    onReorderEnd: () -> Unit,
) {
    val colors = DuduColors.current
    val typography = DuduTypography.current
    val haptics = LocalHapticFeedback.current
    val handleDescription = stringResource(R.string.settings_toolbox_drag_handle, label)
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .height(ToolboxCustomizeRowHeight)
                .offset { IntOffset(0, dragOffsetPx.roundToInt()) }
                .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            modifier =
                Modifier
                    .width(32.dp)
                    .height(44.dp)
                    .semantics { contentDescription = handleDescription }
                    .pointerInput(item.id) {
                        detectDragGesturesAfterLongPress(
                            onDragStart = {
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                onReorderStart()
                            },
                            onDragEnd = { onReorderEnd() },
                            onDragCancel = { onReorderEnd() },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                onReorderDrag(dragAmount.y)
                            },
                        )
                    },
            contentAlignment = Alignment.Center,
        ) {
            DuduText(
                text = "⋮⋮",
                style = typography.labelSmall,
                color = if (dragging) colors.accent else colors.textMuted,
            )
        }
        DuduIcon(
            icon = toolboxItemIcon(item),
            color = if (dragging) colors.accent else colors.textSecondary,
            size = 18.dp,
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(1.dp),
        ) {
            DuduText(
                text = label,
                style = typography.body,
                color = colors.textPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (!item.hideable) {
                DuduText(
                    text = stringResource(R.string.settings_toolbox_item_always_visible),
                    style = typography.bodySmall,
                    color = colors.textMuted,
                )
            }
        }
        DuduSwitch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            enabled = item.hideable,
        )
    }
}

@Composable
private fun toolboxItemLabel(item: TerminalToolboxItem): String =
    stringResource(
        when (item) {
            TerminalToolboxItem.Tabs -> R.string.tabs_header
            TerminalToolboxItem.NewConnection -> R.string.terminal_toolbox_new_connection
            TerminalToolboxItem.Files -> R.string.settings_toolbox_item_files
            TerminalToolboxItem.Clipboard -> R.string.terminal_toolbox_clipboard
            TerminalToolboxItem.Prompt -> R.string.terminal_toolbox_prompt
            TerminalToolboxItem.Snippets -> R.string.terminal_toolbox_snippets
            TerminalToolboxItem.AttachFile -> R.string.terminal_toolbox_attach
            TerminalToolboxItem.PasteImage -> R.string.terminal_toolbox_paste_image
            TerminalToolboxItem.Broadcast -> R.string.terminal_toolbox_broadcast
            TerminalToolboxItem.Links -> R.string.terminal_toolbox_links
            TerminalToolboxItem.Git -> R.string.terminal_toolbox_git
            TerminalToolboxItem.Agent -> R.string.terminal_toolbox_agent
            TerminalToolboxItem.Search -> R.string.terminal_toolbox_search
            TerminalToolboxItem.Refresh -> R.string.terminal_toolbox_refresh
            TerminalToolboxItem.Transcript -> R.string.terminal_toolbox_log
            TerminalToolboxItem.TabStrip -> R.string.terminal_toolbox_tab_strip
            TerminalToolboxItem.AccessoryBar -> R.string.terminal_toolbox_accessory
            TerminalToolboxItem.OverlayLayout -> R.string.terminal_toolbox_float
            TerminalToolboxItem.Settings -> R.string.settings_title
        },
    )

@Composable
private fun toolboxItemDescription(item: TerminalToolboxItem): String =
    stringResource(
        when (item) {
            TerminalToolboxItem.Tabs -> R.string.terminal_toolbox_desc_tabs
            TerminalToolboxItem.NewConnection -> R.string.terminal_toolbox_desc_new
            TerminalToolboxItem.Files -> R.string.terminal_toolbox_desc_files
            TerminalToolboxItem.Clipboard -> R.string.terminal_toolbox_desc_clipboard
            TerminalToolboxItem.Prompt -> R.string.terminal_toolbox_desc_prompt
            TerminalToolboxItem.Snippets -> R.string.terminal_toolbox_desc_snippets
            TerminalToolboxItem.AttachFile -> R.string.terminal_toolbox_desc_attach
            TerminalToolboxItem.PasteImage -> R.string.terminal_toolbox_desc_paste_image
            TerminalToolboxItem.Broadcast -> R.string.terminal_toolbox_desc_broadcast
            TerminalToolboxItem.Links -> R.string.terminal_toolbox_desc_links
            TerminalToolboxItem.Git -> R.string.terminal_toolbox_desc_git
            TerminalToolboxItem.Agent -> R.string.terminal_toolbox_desc_agent
            TerminalToolboxItem.Search -> R.string.terminal_toolbox_desc_search
            TerminalToolboxItem.Refresh -> R.string.terminal_toolbox_desc_refresh
            TerminalToolboxItem.Transcript -> R.string.terminal_toolbox_desc_log
            TerminalToolboxItem.TabStrip -> R.string.terminal_toolbox_desc_tab_strip
            TerminalToolboxItem.AccessoryBar -> R.string.terminal_toolbox_desc_accessory
            TerminalToolboxItem.OverlayLayout -> R.string.terminal_toolbox_desc_float
            TerminalToolboxItem.Settings -> R.string.terminal_toolbox_desc_settings
        },
    )

private fun toolboxItemIcon(item: TerminalToolboxItem): DuduIcon =
    when (item) {
        TerminalToolboxItem.Tabs -> DuduIcon.Tabs
        TerminalToolboxItem.NewConnection -> DuduIcon.Add
        TerminalToolboxItem.Files -> DuduIcon.Folder
        TerminalToolboxItem.Clipboard -> DuduIcon.Clipboard
        TerminalToolboxItem.Prompt -> DuduIcon.Edit
        TerminalToolboxItem.Snippets -> DuduIcon.Snippet
        TerminalToolboxItem.AttachFile -> DuduIcon.Upload
        TerminalToolboxItem.PasteImage -> DuduIcon.Image
        TerminalToolboxItem.Broadcast -> DuduIcon.Broadcast
        TerminalToolboxItem.Links -> DuduIcon.Link
        TerminalToolboxItem.Git -> DuduIcon.Git
        TerminalToolboxItem.Agent -> DuduIcon.Bell
        TerminalToolboxItem.Search -> DuduIcon.Search
        TerminalToolboxItem.Refresh -> DuduIcon.Refresh
        TerminalToolboxItem.Transcript -> DuduIcon.Record
        TerminalToolboxItem.TabStrip -> DuduIcon.TabBar
        TerminalToolboxItem.AccessoryBar -> DuduIcon.Keyboard
        TerminalToolboxItem.OverlayLayout -> DuduIcon.Floating
        TerminalToolboxItem.Settings -> DuduIcon.Settings
    }
