package me.whynbnb.dudu.ui.screens.Terminal

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlin.math.roundToInt
import kotlinx.coroutines.flow.map
import me.whynbnb.dudu.R
import me.whynbnb.dudu.plugin.api.ProgramStatus
import me.whynbnb.dudu.service.terminal.SessionStatus
import me.whynbnb.dudu.service.terminal.TabSession
import me.whynbnb.dudu.ui.components.DuduButton
import me.whynbnb.dudu.ui.components.DuduButtonVariant
import me.whynbnb.dudu.ui.components.DuduIcon
import me.whynbnb.dudu.ui.components.DuduIconButton
import me.whynbnb.dudu.ui.components.DuduText
import me.whynbnb.dudu.ui.components.ProgramStatusMarker
import me.whynbnb.dudu.ui.components.programStatusDescription
import me.whynbnb.dudu.ui.theme.DuduColors
import me.whynbnb.dudu.ui.theme.DuduShapes
import me.whynbnb.dudu.ui.theme.DuduTypography

// Approximates the visible title width before the fixed-size tab ellipsizes it.
private const val TAB_TITLE_COLLISION_PREFIX_LENGTH = 14
private val CompactTabStripBreakpoint = 360.dp

/**
 * Human-readable status text for accessibility.
 */
@Composable
internal fun statusLabel(status: SessionStatus): String = when (status) {
    SessionStatus.Connected -> stringResource(R.string.session_status_connected)
    SessionStatus.Connecting -> stringResource(R.string.session_status_connecting)
    SessionStatus.Reconnecting -> stringResource(R.string.session_status_reconnecting)
    SessionStatus.Disconnected -> stringResource(R.string.session_status_disconnected)
    SessionStatus.Error -> stringResource(R.string.session_status_error)
}

/**
 * Shared display labels for terminal tabs, accounting for terminal titles and
 * duplicate-title disambiguation.
 */
@Composable
internal fun rememberTerminalTabLabels(tabs: List<TabSession>): List<String> {
    val terminalTitles = tabs.map { tab ->
        val title by remember(tab) {
            tab.sessionState.map { it.title?.takeIf(String::isNotBlank) }
        }.collectAsStateWithLifecycle(initialValue = null)
        title
    }
    val overrides = tabs.map { tab ->
        val custom by tab.customTitle.collectAsStateWithLifecycle()
        val override by tab.titleOverride.collectAsStateWithLifecycle()
        custom?.takeIf(String::isNotBlank) ?: override?.takeIf(String::isNotBlank)
    }
    val titles = tabs.indices.map { overrides[it] ?: terminalTitles[it] }
    val titlePrefixCounts = titles
        .filterNotNull()
        .groupingBy { it.take(TAB_TITLE_COLLISION_PREFIX_LENGTH) }
        .eachCount()
    return tabs.indices.map { index ->
        val alias = terminalTabDisplayLabel(tabs[index])
        val title = titles[index]
        when {
            title == null -> alias
            titlePrefixCounts.getValue(title.take(TAB_TITLE_COLLISION_PREFIX_LENGTH)) == 1 -> title
            // A browser-named tab's alias is that same name (e.g. two panes of one Rex
            // window). Number them: the terminal's own title can be stale, left behind
            // by a program that has since exited.
            overrides[index] != null -> {
                val position = overrides.take(index + 1).count { it == title }
                if (position > 1) "$title · $position" else title
            }
            else -> "$alias · $title"
        }
    }
}

/**
 * Always-visible global top tab strip for strip mode.
 *
 * On regular widths it renders a scrollable row of tabs. On narrow phone
 * widths it collapses into a dropdown selector so the active tab, manager and
 * new-tab action always fit without competing for horizontal space.
 */
@Composable
fun TerminalTabStrip(
    tabs: List<TabSession>,
    activeTabId: String?,
    onTabSelected: (String) -> Unit,
    onCloseTab: (String) -> Unit,
    onAddTab: () -> Unit,
    onOpenManager: () -> Unit,
    onOpenHome: () -> Unit = {},
    onOpenSettings: () -> Unit = {},
    newTabPicker: @Composable () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val colors = DuduColors.current
    val labels = rememberTerminalTabLabels(tabs)
    val programStatuses = tabs.map { tab ->
        val status by tab.programStatus.collectAsStateWithLifecycle(initialValue = null)
        status
    }
    val colorTags = tabs.map { tab ->
        val tag by remember(tab) { tab.colorTag }.collectAsStateWithLifecycle()
        tag
    }
    val pinnedTabs = tabs.map { tab ->
        val pinned by remember(tab) { tab.pinned }.collectAsStateWithLifecycle()
        pinned
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .background(colors.surface)
            .padding(start = 2.dp, end = 2.dp, top = 2.dp, bottom = 2.dp),
    ) {
        if (maxWidth < CompactTabStripBreakpoint) {
            CompactTabStrip(
                tabs = tabs,
                labels = labels,
                programStatuses = programStatuses,
                colorTags = colorTags,
                pinnedTabs = pinnedTabs,
                activeTabId = activeTabId,
                onTabSelected = onTabSelected,
                onCloseTab = onCloseTab,
                onAddTab = onAddTab,
                onOpenManager = onOpenManager,
                onOpenHome = onOpenHome,
                onOpenSettings = onOpenSettings,
                newTabPicker = newTabPicker,
            )
        } else {
            WideTabStrip(
                tabs = tabs,
                labels = labels,
                programStatuses = programStatuses,
                colorTags = colorTags,
                pinnedTabs = pinnedTabs,
                activeTabId = activeTabId,
                onTabSelected = onTabSelected,
                onCloseTab = onCloseTab,
                onAddTab = onAddTab,
                onOpenManager = onOpenManager,
                onOpenHome = onOpenHome,
                onOpenSettings = onOpenSettings,
                newTabPicker = newTabPicker,
            )
        }
    }
}

@Composable
private fun WideTabStrip(
    tabs: List<TabSession>,
    labels: List<String>,
    programStatuses: List<ProgramStatus?>,
    colorTags: List<me.whynbnb.dudu.service.terminal.TabColorTag?>,
    pinnedTabs: List<Boolean>,
    activeTabId: String?,
    onTabSelected: (String) -> Unit,
    onCloseTab: (String) -> Unit,
    onAddTab: () -> Unit,
    onOpenManager: () -> Unit,
    onOpenHome: () -> Unit,
    onOpenSettings: () -> Unit,
    newTabPicker: @Composable () -> Unit,
) {
    val colors = DuduColors.current
    val typography = DuduTypography.current
    val scrollState = rememberScrollState()
    val trailingActionWidth = if (tabs.isNotEmpty()) 164.dp else 124.dp
    val tabBounds = remember { mutableStateMapOf<String, IntRange>() }
    val activeTabBounds = activeTabId?.let { tabBounds[it] }

    LaunchedEffect(activeTabId, activeTabBounds) {
        val bounds = activeTabBounds ?: return@LaunchedEffect
        val target = scrollToReveal(bounds, scrollState.value, scrollState.viewportSize) ?: return@LaunchedEffect
        scrollState.animateScrollTo(target)
    }

    Box(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(end = trailingActionWidth)
                .horizontalScroll(scrollState),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            tabs.forEachIndexed { index, tab ->
                val isActive = tab.id == activeTabId
                val label = labels[index]
                val programStatus = programStatuses[index]
                val description = programStatusDescription(programStatus)?.let { "$label, $it" } ?: label

                Box(
                    modifier = Modifier
                        .onGloballyPositioned { coords ->
                            val start = coords.positionInParent().x.roundToInt()
                            tabBounds[tab.id] = start until start + coords.size.width
                        }
                        .semantics { contentDescription = description }
                        .defaultMinSize(minHeight = 40.dp)
                        .widthIn(min = 72.dp, max = 180.dp)
                        .clip(DuduShapes.small)
                        .background(
                            if (isActive) colors.accent.copy(alpha = 0.16f)
                            else Color.Transparent
                        )
                        .clickable { onTabSelected(tab.id) }
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        colorTags.getOrNull(index)?.let { tag ->
                            Box(
                                modifier =
                                    Modifier.size(7.dp)
                                        .clip(CircleShape)
                                        .background(tabColorTagColor(tag, colors))
                            )
                        }
                        if (pinnedTabs.getOrNull(index) == true) {
                            DuduIcon(
                                icon = DuduIcon.Pin,
                                color = colors.accent,
                                size = 12.dp,
                            )
                        }
                        ProgramStatusMarker(programStatus)
                        DuduText(
                            text = label,
                            style = typography.labelSmall,
                            color = if (isActive) colors.accent else colors.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        DuduIconButton(
                            icon = DuduIcon.Close,
                            contentDescription =
                                stringResource(R.string.tabs_cd_close, label),
                            onClick = { onCloseTab(tab.id) },
                            tint = colors.textMuted,
                            buttonSize = 28.dp,
                            iconSize = 15.dp,
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier.align(Alignment.CenterEnd),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            TabStripTrailingActions(
                tabs = tabs,
                onOpenManager = onOpenManager,
                onAddTab = onAddTab,
                onOpenHome = onOpenHome,
                onOpenSettings = onOpenSettings,
                newTabPicker = newTabPicker,
            )
        }
    }
}

@Composable
private fun CompactTabStrip(
    tabs: List<TabSession>,
    labels: List<String>,
    programStatuses: List<ProgramStatus?>,
    colorTags: List<me.whynbnb.dudu.service.terminal.TabColorTag?>,
    pinnedTabs: List<Boolean>,
    activeTabId: String?,
    onTabSelected: (String) -> Unit,
    onCloseTab: (String) -> Unit,
    onAddTab: () -> Unit,
    onOpenManager: () -> Unit,
    onOpenHome: () -> Unit,
    onOpenSettings: () -> Unit,
    newTabPicker: @Composable () -> Unit,
) {
    val colors = DuduColors.current
    val typography = DuduTypography.current
    val density = LocalDensity.current
    var expanded by remember { mutableStateOf(false) }
    val activeIndex = tabs.indexOfFirst { it.id == activeTabId }.coerceAtLeast(0)
    val activeLabel = labels.getOrNull(activeIndex)

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Box(modifier = Modifier.weight(1f)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 40.dp)
                    .clip(DuduShapes.small)
                    .background(colors.surface)
                    .clickable(enabled = tabs.isNotEmpty()) { expanded = !expanded }
                    .padding(horizontal = 8.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                colorTags.getOrNull(activeIndex)?.let { tag ->
                    Box(
                        modifier =
                            Modifier.size(7.dp)
                                .clip(CircleShape)
                                .background(tabColorTagColor(tag, colors))
                    )
                }
                if (pinnedTabs.getOrNull(activeIndex) == true) {
                    DuduIcon(icon = DuduIcon.Pin, color = colors.accent, size = 12.dp)
                }
                if (activeLabel != null) {
                    ProgramStatusMarker(programStatuses.getOrNull(activeIndex))
                }
                DuduText(
                    text = activeLabel ?: stringResource(R.string.tabs_header),
                    style = typography.labelSmall,
                    color = if (activeLabel != null) colors.accent else colors.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (activeTabId != null && activeLabel != null) {
                    DuduIconButton(
                        icon = DuduIcon.Close,
                        contentDescription =
                            stringResource(R.string.tabs_cd_close, activeLabel),
                        onClick = { onCloseTab(activeTabId) },
                        tint = colors.textMuted,
                        buttonSize = 28.dp,
                        iconSize = 15.dp,
                    )
                }
                if (tabs.isNotEmpty()) {
                    DuduIcon(
                        icon = DuduIcon.ChevronDown,
                        color = colors.textMuted,
                        size = 16.dp,
                    )
                }
            }

            if (expanded) {
                Popup(
                    alignment = Alignment.TopStart,
                    offset = with(density) { IntOffset(0, 44.dp.roundToPx()) },
                    onDismissRequest = { expanded = false },
                    properties = PopupProperties(focusable = true),
                ) {
                    Column(
                        modifier = Modifier
                            .widthIn(min = 200.dp, max = 300.dp)
                            .clip(DuduShapes.large)
                            .background(colors.surface)
                            .border(1.dp, colors.border.copy(alpha = 0.65f), DuduShapes.large)
                            .padding(4.dp),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 320.dp)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            tabs.forEachIndexed { index, tab ->
                                val isActive = tab.id == activeTabId
                                val label = labels[index]
                                val description =
                                    programStatusDescription(programStatuses[index])
                                        ?.let { "$label, $it" }
                                        ?: label
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(DuduShapes.small)
                                        .background(
                                            if (isActive) colors.accent.copy(alpha = 0.16f)
                                            else Color.Transparent,
                                        )
                                        .semantics { contentDescription = description }
                                        .clickable {
                                            onTabSelected(tab.id)
                                            expanded = false
                                        }
                                        .heightIn(min = 44.dp)
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    colorTags.getOrNull(index)?.let { tag ->
                                        Box(
                                            modifier =
                                                Modifier.size(7.dp)
                                                    .clip(CircleShape)
                                                    .background(tabColorTagColor(tag, colors))
                                        )
                                    }
                                    if (pinnedTabs.getOrNull(index) == true) {
                                        DuduIcon(
                                            icon = DuduIcon.Pin,
                                            color = colors.accent,
                                            size = 12.dp,
                                        )
                                    }
                                    ProgramStatusMarker(programStatuses[index])
                                    DuduText(
                                        text = label,
                                        style = typography.label,
                                        color = if (isActive) colors.accent else colors.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f),
                                    )
                                    if (isActive) {
                                        DuduIcon(
                                            icon = DuduIcon.Check,
                                            color = colors.accent,
                                            size = 16.dp,
                                        )
                                    }
                                    DuduIconButton(
                                        icon = DuduIcon.Close,
                                        contentDescription =
                                            stringResource(R.string.tabs_cd_close, label),
                                        onClick = {
                                            onCloseTab(tab.id)
                                            expanded = false
                                        },
                                        tint = colors.textMuted,
                                        buttonSize = 32.dp,
                                        iconSize = 15.dp,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        TabStripTrailingActions(
            tabs = tabs,
            onOpenManager = onOpenManager,
            onAddTab = onAddTab,
            onOpenHome = onOpenHome,
            onOpenSettings = onOpenSettings,
            newTabPicker = newTabPicker,
        )
    }
}

/** Vertical tab sidebar used when the user picks the sidebar tab placement. */
@Composable
internal fun TerminalVerticalTabStrip(
    tabs: List<TabSession>,
    activeTabId: String?,
    onTabSelected: (String) -> Unit,
    onCloseTab: (String) -> Unit,
    onAddTab: () -> Unit,
    onOpenManager: () -> Unit,
    onOpenHome: () -> Unit = {},
    onOpenSettings: () -> Unit = {},
    newTabPicker: @Composable () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val colors = DuduColors.current
    val typography = DuduTypography.current
    val labels = rememberTerminalTabLabels(tabs)
    val programStatuses = tabs.map { tab ->
        val status by tab.programStatus.collectAsStateWithLifecycle(initialValue = null)
        status
    }
    val colorTags = tabs.map { tab ->
        val tag by remember(tab) { tab.colorTag }.collectAsStateWithLifecycle()
        tag
    }
    val pinnedTabs = tabs.map { tab ->
        val pinned by remember(tab) { tab.pinned }.collectAsStateWithLifecycle()
        pinned
    }

    Column(
        modifier =
            modifier
                .fillMaxHeight()
                .width(156.dp)
                .background(colors.surface)
                .padding(4.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            TabStripTrailingActions(
                tabs = tabs,
                onOpenManager = onOpenManager,
                onAddTab = onAddTab,
                onOpenHome = onOpenHome,
                onOpenSettings = onOpenSettings,
                newTabPicker = newTabPicker,
            )
        }
        Column(
            modifier =
                Modifier.fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            tabs.forEachIndexed { index, tab ->
                val isActive = tab.id == activeTabId
                val label = labels[index]
                val programStatus = programStatuses[index]
                val description =
                    programStatusDescription(programStatus)?.let { "$label, $it" } ?: label
                Row(
                    modifier =
                        Modifier.fillMaxWidth()
                            .defaultMinSize(minHeight = 44.dp)
                            .clip(DuduShapes.small)
                            .background(
                                if (isActive) colors.accent.copy(alpha = 0.16f)
                                else Color.Transparent
                            )
                            .semantics { contentDescription = description }
                            .clickable { onTabSelected(tab.id) }
                            .padding(start = 6.dp, end = 2.dp, top = 3.dp, bottom = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    colorTags.getOrNull(index)?.let { tag ->
                        Box(
                            modifier =
                                Modifier.size(7.dp)
                                    .clip(CircleShape)
                                    .background(tabColorTagColor(tag, colors))
                        )
                    }
                    if (pinnedTabs.getOrNull(index) == true) {
                        DuduIcon(
                            icon = DuduIcon.Pin,
                            color = colors.accent,
                            size = 12.dp,
                        )
                    }
                    ProgramStatusMarker(programStatus)
                    DuduText(
                        text = label,
                        style = typography.labelSmall,
                        color = if (isActive) colors.accent else colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    DuduIconButton(
                        icon = DuduIcon.Close,
                        contentDescription = stringResource(R.string.tabs_cd_close, label),
                        onClick = { onCloseTab(tab.id) },
                        tint = colors.textMuted,
                        buttonSize = 28.dp,
                        iconSize = 15.dp,
                    )
                }
            }
        }
    }
}

@Composable
private fun TabStripTrailingActions(
    tabs: List<TabSession>,
    onOpenManager: () -> Unit,
    onAddTab: () -> Unit,
    onOpenHome: () -> Unit,
    onOpenSettings: () -> Unit,
    newTabPicker: @Composable () -> Unit,
) {
    val colors = DuduColors.current
    val typography = DuduTypography.current
    DuduIconButton(
        icon = DuduIcon.Home,
        contentDescription = stringResource(R.string.tabs_home),
        onClick = onOpenHome,
        modifier = Modifier,
        tint = colors.textSecondary,
        buttonSize = 36.dp,
        iconSize = 19.dp,
    )

    DuduIconButton(
        icon = DuduIcon.Settings,
        contentDescription = stringResource(R.string.settings_title),
        onClick = onOpenSettings,
        tint = colors.textSecondary,
        buttonSize = 36.dp,
        iconSize = 19.dp,
    )

    if (tabs.isNotEmpty()) {
        DuduButton(
            onClick = onOpenManager,
            modifier = Modifier.defaultMinSize(minHeight = 36.dp, minWidth = 36.dp),
            variant = DuduButtonVariant.Ghost,
            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
            contentDescription = stringResource(R.string.tabs_all),
        ) {
            DuduText(
                if (tabs.size > 99) "≡" else "${tabs.size}",
                style = typography.labelSmall,
                color = colors.textMuted,
            )
        }
    }

    Box {
        DuduIconButton(
            icon = DuduIcon.Add,
            contentDescription = stringResource(R.string.tabs_new_connection),
            onClick = onAddTab,
            tint = colors.accent,
            buttonSize = 36.dp,
            iconSize = 20.dp,
        )
        newTabPicker()
    }
}

internal fun scrollToReveal(bounds: IntRange, scroll: Int, viewport: Int): Int? =
    when {
        bounds.first < scroll -> bounds.first
        bounds.last + 1 > scroll + viewport -> bounds.last + 1 - viewport
        else -> null
    }
