package me.whynbnb.dudu.ui.screens.ServerList

import android.Manifest
import android.app.Application
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlin.math.roundToInt
import kotlinx.coroutines.launch
import me.whynbnb.dudu.R
import me.whynbnb.dudu.data.repository.HostAppearancePreferences
import me.whynbnb.dudu.data.repository.HostColorTag
import me.whynbnb.dudu.data.repository.HostDisplayStyle
import me.whynbnb.dudu.model.HostProfile
import me.whynbnb.dudu.ui.terminal.CommandSnippet
import me.whynbnb.dudu.model.SshKey
import me.whynbnb.dudu.model.Transport
import me.whynbnb.dudu.model.label
import me.whynbnb.dudu.plugin.PluginManager
import me.whynbnb.dudu.service.terminal.PortForwardStatus
import me.whynbnb.dudu.service.terminal.TerminalSessionRepository
import me.whynbnb.dudu.ui.components.DuduButton
import me.whynbnb.dudu.ui.components.DuduButtonVariant
import me.whynbnb.dudu.ui.components.DuduCard
import me.whynbnb.dudu.ui.components.DuduDialog
import me.whynbnb.dudu.ui.components.DuduSegmentedControl
import me.whynbnb.dudu.ui.components.DuduIcon
import me.whynbnb.dudu.ui.components.DuduIconButton
import me.whynbnb.dudu.ui.components.DuduIcon as Icon
import me.whynbnb.dudu.ui.components.DuduText
import me.whynbnb.dudu.ui.components.DuduTextField
import me.whynbnb.dudu.ui.components.TuiBadge
import me.whynbnb.dudu.ui.theme.DuduColors
import me.whynbnb.dudu.ui.theme.DuduLayout
import me.whynbnb.dudu.ui.theme.DuduShapes
import me.whynbnb.dudu.ui.theme.DuduTypography
import me.whynbnb.dudu.ui.theme.hostColorTagColor

@Composable
fun ServerListScreen(
    hosts: List<HostProfile>,
    recentHosts: List<HostProfile> = emptyList(),
    keys: List<SshKey> = emptyList(),
    hostOrders: Map<String, List<Long>> = emptyMap(),
    groupOrder: List<String> = emptyList(),
    collapsedGroups: Set<String> = emptySet(),
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    onAddServer: () -> Unit,
    localShellEnabled: Boolean,
    onOpenLocalShell: () -> Unit,
    onEditServer: (Long) -> Unit,
    onCopyServer: (Long) -> Unit,
    onConnectServer: (Long) -> Unit,
    onNewConnection: (Long) -> Unit = onConnectServer,
    onQuickConnect: suspend (
        host: String,
        port: Int,
        username: String,
        password: String,
        keyId: Long?,
    ) -> Long? = { _, _, _, _, _ -> null },
    onDeleteServer: (Long) -> Unit,
    onDeleteServers: (Collection<Long>) -> Unit = { ids -> ids.forEach(onDeleteServer) },
    onTogglePin: (Long, Boolean) -> Unit = { _, _ -> },
    onSetPinnedHosts: (Collection<Long>, Boolean) -> Unit = { ids, pinned ->
        ids.forEach { onTogglePin(it, pinned) }
    },
    onSetGroup: (Collection<Long>, String) -> Unit = { _, _ -> },
    onReorderHosts: (String, List<Long>) -> Unit = { _, _ -> },
    onSetGroupOrder: (List<String>) -> Unit = {},
    onSetGroupCollapsed: (String, Boolean) -> Unit = { _, _ -> },
    commandSnippets: List<CommandSnippet> = emptyList(),
    batchRun: BatchCommandRunState? = null,
    onRunBatchCommand: (Collection<Long>, String) -> Unit = { _, _ -> },
    onClearBatchCommand: () -> Unit = {},
    onOpenSettings: () -> Unit,
    onOpenGuide: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val application = context.applicationContext as Application
    val sessionRepo = remember(application) { TerminalSessionRepository.getInstance(application) }
    val hostAppearance = remember(application) { HostAppearancePreferences(application) }
    val hostStyles by hostAppearance.styles.collectAsStateWithLifecycle()
    val connectedHostIds by sessionRepo.connectedHostIds.collectAsStateWithLifecycle()
    val portForwardStatus by sessionRepo.portForwardStatus.collectAsStateWithLifecycle()
    val openTabs by sessionRepo.tabs.collectAsStateWithLifecycle()
    val hasOpenLocalShell = openTabs.any { it.spec.transport == Transport.LocalShell }

    var selectionMode by remember { mutableStateOf(false) }
    var selectedIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var pendingDeleteIds by remember { mutableStateOf<Set<Long>?>(null) }
    var pendingGroupDialog by remember { mutableStateOf(false) }
    var pendingDisconnectHostId by remember { mutableStateOf<Long?>(null) }
    var pendingConnectHostId by remember { mutableStateOf<Long?>(null) }
    var pendingNewConnectionHostId by remember { mutableStateOf<Long?>(null) }
    var pendingLocalShell by remember { mutableStateOf(false) }
    var isSearchVisible by remember { mutableStateOf(false) }
    var showQuickConnect by remember { mutableStateOf(false) }
    var showBatchCommand by remember { mutableStateOf(false) }
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) {
        val hostId = pendingConnectHostId
        val newConnectionHostId = pendingNewConnectionHostId
        val openLocalShell = pendingLocalShell
        pendingConnectHostId = null
        pendingNewConnectionHostId = null
        pendingLocalShell = false
        when {
            openLocalShell -> onOpenLocalShell()
            newConnectionHostId != null -> onNewConnection(newConnectionHostId)
            hostId != null -> onConnectServer(hostId)
        }
    }
    fun clearSelection() {
        selectionMode = false
        selectedIds = emptySet()
    }

    fun toggleSelection(id: Long) {
        val next = if (id in selectedIds) selectedIds - id else selectedIds + id
        selectedIds = next
        selectionMode = next.isNotEmpty()
    }

    LaunchedEffect(hosts, selectedIds, selectionMode) {
        val valid = hosts.mapTo(HashSet()) { it.id }
        if (selectedIds.any { it !in valid }) {
            selectedIds = selectedIds.filter { it in valid }.toSet()
        }
        if (selectionMode && selectedIds.isEmpty()) {
            selectionMode = false
        }
    }

    fun needsNotificationPermission(): Boolean =
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) != PackageManager.PERMISSION_GRANTED

    fun openLocalShellWithPermission() {
        if (needsNotificationPermission()) {
            pendingLocalShell = true
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            onOpenLocalShell()
        }
    }

    fun connectHostWithPermission(hostId: Long) {
        if (needsNotificationPermission()) {
            pendingConnectHostId = hostId
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            onConnectServer(hostId)
        }
    }

    fun openNewConnectionWithPermission(hostId: Long) {
        if (needsNotificationPermission()) {
            pendingNewConnectionHostId = hostId
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            onNewConnection(hostId)
        }
    }

    val colors = DuduColors.current
    val typography = DuduTypography.current
    val selectedHosts = hosts.filter { it.id in selectedIds }
    val selectedAllPinned = selectedHosts.isNotEmpty() && selectedHosts.all { it.pinned }
    val disconnectBeforeDeleteMessage = stringResource(R.string.server_list_disconnect_before_delete)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = DuduLayout.ListMaxWidth)
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing),
        ) {
            if (selectionMode) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    DuduIconButton(
                        icon = Icon.Close,
                        contentDescription = stringResource(R.string.action_cancel),
                        onClick = { clearSelection() },
                    )
                    DuduText(
                        text = stringResource(R.string.server_list_selected_count, selectedHosts.size),
                        style = typography.title,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f).padding(horizontal = 4.dp),
                    )
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .padding(start = if (isSearchVisible) 9.dp else 16.dp, end = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    if (isSearchVisible) {
                        DuduIcon(
                            icon = Icon.Search,
                            color = colors.textMuted,
                            size = 18.dp,
                        )
                        DuduTextField(
                            value = searchQuery,
                            onValueChange = onSearchChange,
                            label = "",
                            placeholder = stringResource(R.string.server_list_filter_placeholder),
                            singleLine = true,
                            showLabel = false,
                            autoFocus = true,
                            modifier = Modifier.weight(1f),
                        )
                        DuduIconButton(
                            icon = Icon.Close,
                            contentDescription = stringResource(R.string.action_cancel),
                            onClick = {
                                onSearchChange("")
                                isSearchVisible = false
                            },
                        )
                    } else {
                        DuduText(
                            text = "Dudu",
                            style = typography.headline,
                            modifier = Modifier.weight(1f),
                        )
                        if (hosts.isNotEmpty()) {
                            DuduIconButton(
                                icon = Icon.Search,
                                contentDescription = stringResource(R.string.action_filter),
                                onClick = { isSearchVisible = true },
                            )
                        }
                        DuduIconButton(
                            icon = Icon.Play,
                            contentDescription = stringResource(R.string.quick_connect_title),
                            onClick = { showQuickConnect = true },
                            tint = colors.accent,
                        )
                        DuduIconButton(
                            icon = Icon.Help,
                            contentDescription = stringResource(R.string.guide_title),
                            onClick = onOpenGuide,
                        )
                        DuduIconButton(
                            icon = Icon.Settings,
                            contentDescription = stringResource(R.string.settings_title),
                            onClick = onOpenSettings,
                            tint = colors.textPrimary,
                        )
                    }
                }
            }

            if (selectionMode && selectedHosts.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 12.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    DuduButton(
                        onClick = { onSetPinnedHosts(selectedIds, !selectedAllPinned) },
                        variant = DuduButtonVariant.Ghost,
                        bracketed = true,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 5.dp),
                    ) {
                        DuduText(
                            stringResource(
                                if (selectedAllPinned) R.string.server_list_unpin_host
                                else R.string.server_list_pin_host
                            ),
                            style = typography.labelSmall,
                            color = colors.accent,
                        )
                    }
                    DuduButton(
                        onClick = { pendingGroupDialog = true },
                        variant = DuduButtonVariant.Ghost,
                        bracketed = true,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 5.dp),
                    ) {
                        DuduText(
                            stringResource(R.string.server_list_move_group),
                            style = typography.labelSmall,
                            color = colors.accent,
                        )
                    }
                    if (selectedHosts.size == 1) {
                        DuduButton(
                            onClick = {
                                val id = selectedHosts.first().id
                                clearSelection()
                                onCopyServer(id)
                            },
                            variant = DuduButtonVariant.Ghost,
                            bracketed = true,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 5.dp),
                        ) {
                            DuduText(
                                stringResource(R.string.action_copy),
                                style = typography.labelSmall,
                                color = colors.accent,
                            )
                        }
                    }
                    DuduButton(
                        onClick = { showBatchCommand = true },
                        variant = DuduButtonVariant.Ghost,
                        bracketed = true,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 5.dp),
                    ) {
                        DuduText(
                            stringResource(R.string.server_list_run_command),
                            style = typography.labelSmall,
                            color = colors.accent,
                        )
                    }
                    DuduButton(
                        onClick = {
                            if (selectedIds.any { it in connectedHostIds }) {
                                Toast.makeText(
                                        context,
                                        disconnectBeforeDeleteMessage,
                                        Toast.LENGTH_SHORT,
                                    )
                                    .show()
                            } else {
                                pendingDeleteIds = selectedIds
                            }
                        },
                        variant = DuduButtonVariant.Ghost,
                        bracketed = true,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 5.dp),
                    ) {
                        DuduText(
                            stringResource(R.string.action_delete),
                            style = typography.labelSmall,
                            color = colors.error,
                        )
                    }
                }
            }

            val trimmedSearch = searchQuery.trim()
            val hasGroups = hosts.any { it.groupName.isNotBlank() }
            val hasPinned = hosts.any { it.pinned }
            val useSections = trimmedSearch.isEmpty() && (hasGroups || hasPinned)
            val density = LocalDensity.current
            var draggingHostId by remember { mutableStateOf<Long?>(null) }
            var dragOffsetY by remember { mutableStateOf(0f) }
            val rowHeights = remember { mutableStateMapOf<Long, Float>() }
            fun commitHostReorder(
                sectionKey: String,
                sectionHosts: List<HostProfile>,
                hostId: Long,
                deltaY: Float,
            ) {
                val ids = sectionHosts.map { it.id }
                val from = ids.indexOf(hostId)
                if (from < 0) return
                val heightPx =
                    rowHeights[hostId]?.takeIf { it > 0f }
                        ?: with(density) { 62.dp.toPx() }
                val steps = (deltaY / heightPx).roundToInt()
                if (steps == 0) return
                val to = (from + steps).coerceIn(0, ids.lastIndex)
                if (to == from) return
                val reordered = ids.toMutableList()
                reordered.removeAt(from)
                reordered.add(to, hostId)
                onReorderHosts(sectionKey, reordered)
            }
            val hostContent:
                @Composable (HostProfile, String, List<HostProfile>) -> Unit =
                { host, sectionKey, sectionHosts ->
                    val isConnected = host.id in connectedHostIds
                    val isDragging = draggingHostId == host.id
                    HostRow(
                        host = host,
                        displayStyle = hostStyles[host.id] ?: HostDisplayStyle(),
                        isConnected = isConnected,
                        forwardStatus = portForwardStatus[host.id],
                        isSelected = host.id in selectedIds,
                        selectionMode = selectionMode,
                        dragEnabled = !selectionMode && trimmedSearch.isEmpty() && sectionHosts.size > 1,
                        isDragging = isDragging,
                        dragOffsetY = if (isDragging) dragOffsetY else 0f,
                        onHeightMeasured = { height ->
                            val previous = rowHeights[host.id]
                            if (previous == null || kotlin.math.abs(previous - height) > 0.5f) {
                                rowHeights[host.id] = height
                            }
                        },
                        onDragStart = {
                            draggingHostId = host.id
                            dragOffsetY = 0f
                        },
                        onDrag = { deltaY -> dragOffsetY += deltaY },
                        onDragEnd = {
                            val delta = dragOffsetY
                            draggingHostId = null
                            dragOffsetY = 0f
                            commitHostReorder(sectionKey, sectionHosts, host.id, delta)
                        },
                        onDragCancel = {
                            draggingHostId = null
                            dragOffsetY = 0f
                        },
                        onLongPress = {
                            if (selectionMode) toggleSelection(host.id)
                            else {
                                selectionMode = true
                                selectedIds = setOf(host.id)
                            }
                        },
                        onToggleSelect = { toggleSelection(host.id) },
                        onEdit = {
                            clearSelection()
                            onEditServer(host.id)
                        },
                        onConnect = {
                            if (selectionMode) {
                                toggleSelection(host.id)
                            } else {
                                clearSelection()
                                connectHostWithPermission(host.id)
                            }
                        },
                        onNewConnection = {
                            if (!selectionMode) {
                                clearSelection()
                                openNewConnectionWithPermission(host.id)
                            }
                        },
                        onDisconnect = { pendingDisconnectHostId = host.id },
                    )
                }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 2.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                if (trimmedSearch.isEmpty() && recentHosts.isNotEmpty()) {
                    item(key = "recent-connections") {
                        RecentConnectionsRow(
                            hosts = recentHosts,
                            onConnect = { hostId -> connectHostWithPermission(hostId) },
                        )
                    }
                }
                if (!useSections) {
                    item(key = "hosts-header") {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(start = 4.dp, top = 6.dp, bottom = 2.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            DuduText(
                                text = stringResource(R.string.server_list_header_hosts),
                                style = typography.labelSmall.copy(fontSize = 13.sp),
                                color = colors.textSecondary,
                                modifier = Modifier.weight(1f),
                            )
                            if (hosts.isNotEmpty()) {
                                DuduText(
                                    pluralStringResource(R.plurals.server_list_hosts_count, hosts.size, hosts.size),
                                    style = typography.labelSmall,
                                    color = colors.textMuted,
                                )
                            }
                        }
                    }
                    if (localShellEnabled) {
                        item(key = "local-shell") {
                            LocalShellRow(
                                isOpen = hasOpenLocalShell,
                                onOpen = { openLocalShellWithPermission() },
                            )
                        }
                    }
                    if (hosts.isEmpty()) {
                        item(key = "empty") {
                            if (searchQuery.isBlank()) {
                                EmptyState()
                            } else {
                                DuduText(
                                    stringResource(R.string.server_list_no_hosts_match),
                                    style = typography.body,
                                    color = colors.textMuted,
                                    modifier = Modifier.padding(16.dp),
                                )
                            }
                        }
                    } else {
                        val orderedHosts = applyHostOrder(hosts, hostOrders["__all"])
                        val sectionKey = "__all"
                        items(orderedHosts, key = { it.id }) { host ->
                            hostContent(host, sectionKey, orderedHosts)
                        }
                    }
                } else {
                    if (localShellEnabled) {
                        item(key = "local-shell") {
                            LocalShellRow(
                                isOpen = hasOpenLocalShell,
                                onOpen = { openLocalShellWithPermission() },
                            )
                        }
                    }
                    val pinnedHosts =
                        applyHostOrder(hosts.filter { it.pinned }, hostOrders["__pinned"])
                    val rest = hosts.filterNot { it.pinned }
                    if (pinnedHosts.isNotEmpty()) {
                        item(key = "section-pinned") {
                            HostSectionHeader(
                                title = stringResource(R.string.server_list_pinned),
                                count = pinnedHosts.size,
                                collapsible = false,
                                collapsed = false,
                                onToggle = {},
                            )
                        }
                        items(pinnedHosts, key = { it.id }) { host ->
                            hostContent(host, "__pinned", pinnedHosts)
                        }
                    }
                    if (hasGroups) {
                        val orderedGroupNames =
                            applyGroupOrder(
                                rest.filter { it.groupName.isNotBlank() }
                                    .map { it.groupName.trim() }
                                    .distinct(),
                                groupOrder,
                            )
                        val grouped =
                            orderedGroupNames.associateWith { group ->
                                applyHostOrder(
                                    rest.filter { it.groupName.trim() == group },
                                    hostOrders["group:$group"],
                                )
                            }
                        fun moveGroup(from: Int, to: Int) {
                            if (from !in orderedGroupNames.indices || to !in orderedGroupNames.indices) {
                                return
                            }
                            val reordered = orderedGroupNames.toMutableList()
                            val moved = reordered.removeAt(from)
                            reordered.add(to, moved)
                            onSetGroupOrder(reordered)
                        }
                        orderedGroupNames.forEachIndexed { index, group ->
                            val members = grouped[group].orEmpty()
                            val isCollapsed = group in collapsedGroups
                            item(key = "section-group:$group") {
                                HostSectionHeader(
                                    title = group,
                                    count = members.size,
                                    collapsible = true,
                                    collapsed = isCollapsed,
                                    onToggle = {
                                        onSetGroupCollapsed(group, !isCollapsed)
                                    },
                                    onMoveUp =
                                        if (index > 0) {
                                            ({ moveGroup(index, index - 1) })
                                        } else {
                                            null
                                        },
                                    onMoveDown =
                                        if (index < orderedGroupNames.lastIndex) {
                                            ({ moveGroup(index, index + 1) })
                                        } else {
                                            null
                                        },
                                )
                            }
                            if (!isCollapsed) {
                                items(members, key = { it.id }) { host ->
                                    hostContent(host, "group:$group", members)
                                }
                            }
                        }
                        val ungrouped =
                            applyHostOrder(
                                rest.filter { it.groupName.isBlank() },
                                hostOrders["__ungrouped"],
                            )
                        if (ungrouped.isNotEmpty()) {
                            val key = "__ungrouped"
                            val isCollapsed = key in collapsedGroups
                            item(key = "section-ungrouped") {
                                HostSectionHeader(
                                    title = stringResource(R.string.server_list_ungrouped),
                                    count = ungrouped.size,
                                    collapsible = true,
                                    collapsed = isCollapsed,
                                    onToggle = {
                                        onSetGroupCollapsed(key, !isCollapsed)
                                    },
                                )
                            }
                            if (!isCollapsed) {
                                items(ungrouped, key = { it.id }) { host ->
                                    hostContent(host, key, ungrouped)
                                }
                            }
                        }
                    } else if (rest.isNotEmpty()) {
                        val orderedRest = applyHostOrder(rest, hostOrders["__hosts"])
                        item(key = "section-hosts") {
                            HostSectionHeader(
                                title = stringResource(R.string.server_list_header_hosts),
                                count = orderedRest.size,
                                collapsible = false,
                                collapsed = false,
                                onToggle = {},
                            )
                        }
                        items(orderedRest, key = { it.id }) { host ->
                            hostContent(host, "__hosts", orderedRest)
                        }
                    }
                }
            }
        }

        DuduButton(
            onClick = onAddServer,
            variant = DuduButtonVariant.Filled,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(16.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                DuduIcon(Icon.Add, color = colors.onAccent, size = 18.dp)
                DuduText(
                    stringResource(R.string.server_list_add_server),
                    style = typography.label,
                    color = colors.onAccent,
                )
            }
        }

        if (showQuickConnect) {
            QuickConnectDialog(
                keys = keys,
                onDismiss = { showQuickConnect = false },
                onConnect = { host, port, username, password, keyId ->
                    showQuickConnect = false
                    scope.launch {
                        val id = onQuickConnect(host, port, username, password, keyId)
                        if (id != null) connectHostWithPermission(id)
                    }
                },
            )
        }

        if (showBatchCommand) {
            BatchCommandDialog(
                hostCount = selectedHosts.size.coerceAtLeast(1),
                snippets = commandSnippets,
                batchRun = batchRun,
                onRun = { command -> onRunBatchCommand(selectedIds.toList(), command) },
                onClear = onClearBatchCommand,
                onDismiss = {
                    onClearBatchCommand()
                    showBatchCommand = false
                    clearSelection()
                },
            )
        }

        pendingDeleteIds?.let { ids ->
            val names = hosts.filter { it.id in ids }.map { it.name }
            val label =
                if (names.size == 1) names.first()
                else stringResource(R.string.server_list_selected_count, names.size)
            DuduDialog(
                title = stringResource(R.string.terminal_delete_file_title, label),
                confirmLabel = stringResource(R.string.dialog_confirm_delete),
                dismissLabel = stringResource(R.string.dialog_dismiss),
                onConfirm = {
                    onDeleteServers(ids)
                    pendingDeleteIds = null
                    clearSelection()
                },
                onDismiss = { pendingDeleteIds = null },
            ) {
                DuduText(
                    stringResource(R.string.server_list_delete_selected_warning),
                    style = typography.body,
                    color = colors.warning,
                )
            }
        }

        if (pendingGroupDialog) {
            var groupName by remember(selectedIds) {
                mutableStateOf(
                    selectedHosts.map { it.groupName.trim() }.distinct().singleOrNull().orEmpty()
                )
            }
            DuduDialog(
                title = stringResource(R.string.server_list_move_group_title),
                confirmLabel = stringResource(R.string.action_save),
                onConfirm = {
                    onSetGroup(selectedIds, groupName)
                    pendingGroupDialog = false
                    clearSelection()
                },
                onDismiss = { pendingGroupDialog = false },
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    DuduTextField(
                        value = groupName,
                        onValueChange = { groupName = it },
                        label = stringResource(R.string.field_group),
                        placeholder = stringResource(R.string.add_server_group_placeholder),
                        singleLine = true,
                        autoFocus = true,
                    )
                    DuduText(
                        stringResource(R.string.server_list_move_group_hint),
                        style = typography.bodySmall,
                        color = colors.textMuted,
                    )
                }
            }
        }

        val pendingDisconnectHost = hosts.firstOrNull { it.id == pendingDisconnectHostId }
        if (pendingDisconnectHost != null) {
            val sessionCount = openTabs.count { it.spec.hostId == pendingDisconnectHost.id }
            DuduDialog(
                title = stringResource(R.string.server_list_disconnect_title, pendingDisconnectHost.name),
                confirmLabel = stringResource(R.string.dialog_confirm_disconnect),
                dismissLabel = stringResource(R.string.dialog_dismiss),
                onConfirm = {
                    clearSelection()
                    openTabs
                        .asSequence()
                        .filter { it.spec.hostId == pendingDisconnectHost.id }
                        .map { it.id }
                        .toList()
                        .forEach(sessionRepo::closeTab)
                    pendingDisconnectHostId = null
                },
                onDismiss = { pendingDisconnectHostId = null },
            ) {
                DuduText(
                    pluralStringResource(
                        R.plurals.server_list_disconnect_body,
                        sessionCount,
                        sessionCount,
                    ),
                    style = typography.body,
                    color = colors.warning,
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun RecentConnectionsRow(
    hosts: List<HostProfile>,
    onConnect: (Long) -> Unit,
) {
    val colors = DuduColors.current
    val typography = DuduTypography.current
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        DuduText(
            text = stringResource(R.string.server_list_recent),
            style = typography.labelSmall.copy(fontSize = 13.sp),
            color = colors.textSecondary,
            modifier = Modifier.padding(start = 4.dp, top = 6.dp, bottom = 2.dp),
        )
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            hosts.forEach { host ->
                DuduCard(
                    modifier = Modifier
                        .combinedClickable(onClick = { onConnect(host.id) })
                        .semantics { testTag = "recent_host_${host.id}" },
                    background = colors.surface,
                    border = colors.border.copy(alpha = 0.35f),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(26.dp)
                                .clip(CircleShape)
                                .background(colors.accent.copy(alpha = 0.13f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            DuduIcon(Icon.Terminal, color = colors.accent, size = 14.dp)
                        }
                        Column {
                            DuduText(
                                text = host.name,
                                style = typography.labelSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            DuduText(
                                text = host.transport.endpoint(host.username, host.host, host.port),
                                style = typography.bodySmall,
                                color = colors.textMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickConnectDialog(
    keys: List<SshKey>,
    onDismiss: () -> Unit,
    onConnect: (host: String, port: Int, username: String, password: String, keyId: Long?) -> Unit,
) {
    val colors = DuduColors.current
    val typography = DuduTypography.current
    var host by remember { mutableStateOf("") }
    var port by remember { mutableStateOf("22") }
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var useKey by remember { mutableStateOf(false) }
    var selectedKeyId by remember { mutableStateOf(keys.firstOrNull()?.id) }
    var showKeyPicker by remember { mutableStateOf(false) }
    val selectedKey = keys.firstOrNull { it.id == selectedKeyId }
    val parsedPort = port.toIntOrNull() ?: 22
    val canConnect =
        host.isNotBlank() && username.isNotBlank() && (!useKey || selectedKey != null)
    DuduDialog(
        title = stringResource(R.string.quick_connect_title),
        confirmLabel = stringResource(R.string.action_connect),
        onConfirm = {
            if (canConnect) {
                onConnect(
                    host,
                    parsedPort,
                    username,
                    password,
                    if (useKey) selectedKey?.id else null,
                )
            }
        },
        onDismiss = onDismiss,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            DuduText(
                stringResource(R.string.quick_connect_hint),
                style = typography.bodySmall,
                color = colors.textMuted,
            )
            DuduTextField(
                value = host,
                onValueChange = { host = it.filterNot { c -> c.isWhitespace() } },
                label = stringResource(R.string.field_host),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                autoFocus = true,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                DuduTextField(
                    value = username,
                    onValueChange = { username = it.filterNot { c -> c.isWhitespace() } },
                    label = stringResource(R.string.field_username),
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                    autoFocus = false,
                )
                DuduTextField(
                    value = port,
                    onValueChange = { value -> port = value.filter { it.isDigit() }.take(5) },
                    label = stringResource(R.string.field_port),
                    singleLine = true,
                    modifier = Modifier.width(78.dp),
                    autoFocus = false,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                )
            }
            if (keys.isNotEmpty()) {
                DuduSegmentedControl(
                    options = listOf(false, true),
                    labels =
                        mapOf(
                            false to stringResource(R.string.auth_password),
                            true to stringResource(R.string.quick_connect_use_key),
                        ),
                    selected = useKey,
                    onSelect = { useKey = it },
                )
            }
            if (useKey) {
                Box {
                    DuduButton(
                        onClick = { showKeyPicker = true },
                        variant = DuduButtonVariant.Outlined,
                        bracketed = true,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        DuduText(
                            selectedKey?.name ?: stringResource(R.string.quick_connect_choose_key),
                            style = typography.label,
                            color = if (selectedKey != null) colors.textPrimary else colors.textMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    if (showKeyPicker) {
                        Popup(
                            onDismissRequest = { showKeyPicker = false },
                            properties = PopupProperties(focusable = true),
                        ) {
                            Column(
                                modifier = Modifier
                                    .heightIn(max = 220.dp)
                                    .clip(DuduShapes.medium)
                                    .background(colors.surface)
                                    .border(1.dp, colors.border, DuduShapes.medium)
                                    .padding(4.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                keys.forEach { key ->
                                    val isSelected = key.id == selectedKeyId
                                    DuduButton(
                                        onClick = {
                                            selectedKeyId = key.id
                                            showKeyPicker = false
                                        },
                                        variant =
                                            if (isSelected) DuduButtonVariant.Filled
                                            else DuduButtonVariant.Ghost,
                                        bracketed = true,
                                        contentPadding =
                                            PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                    ) {
                                        DuduText(
                                            text =
                                                if (key.certificateOpenSsh.isNotBlank()) {
                                                    "${key.name} · cert"
                                                } else key.name,
                                            style = typography.label,
                                            color =
                                                if (isSelected) colors.onAccent
                                                else colors.textPrimary,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                DuduTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = stringResource(R.string.field_password),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    autoFocus = false,
                    visualTransformation = PasswordVisualTransformation(),
                )
            }
        }
    }
}

@Composable
private fun EmptyState() {
    val colors = DuduColors.current
    val typography = DuduTypography.current
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        DuduIcon(Icon.Terminal, color = colors.textMuted, size = 36.dp)
        DuduText(
            stringResource(R.string.server_list_empty_title),
            style = typography.title,
            color = colors.textSecondary,
        )
        DuduText(
            stringResource(R.string.server_list_empty_hint),
            style = typography.bodySmall,
            color = colors.textMuted,
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun LocalShellRow(
    isOpen: Boolean,
    onOpen: () -> Unit,
) {
    val colors = DuduColors.current
    val typography = DuduTypography.current

    DuduCard(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(onClick = onOpen),
        background = colors.surface,
        border = if (isOpen) colors.success.copy(alpha = 0.55f) else colors.border.copy(alpha = 0.35f),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(colors.accent.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center,
            ) {
                DuduIcon(Icon.Device, color = colors.accent, size = 20.dp)
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    DuduText(stringResource(R.string.server_list_local_shell), style = typography.title)
                    TuiBadge(text = stringResource(R.string.badge_android), color = colors.accentSecondary)
                }
                DuduText(
                    stringResource(R.string.server_list_local_shell_subtitle),
                    style = typography.bodySmall,
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (isOpen) {
                Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(colors.success))
            }
            DuduIcon(Icon.ChevronRight, color = colors.textMuted, size = 18.dp)
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun HostRow(
    host: HostProfile,
    displayStyle: HostDisplayStyle = HostDisplayStyle(),
    isConnected: Boolean,
    forwardStatus: PortForwardStatus?,
    isSelected: Boolean,
    selectionMode: Boolean,
    dragEnabled: Boolean = false,
    isDragging: Boolean = false,
    dragOffsetY: Float = 0f,
    onHeightMeasured: (Float) -> Unit = {},
    onDragStart: () -> Unit = {},
    onDrag: (Float) -> Unit = {},
    onDragEnd: () -> Unit = {},
    onDragCancel: () -> Unit = {},
    onLongPress: () -> Unit,
    onToggleSelect: () -> Unit,
    onEdit: () -> Unit,
    onConnect: () -> Unit,
    onNewConnection: () -> Unit = onConnect,
    onDisconnect: () -> Unit,
) {
    val colors = DuduColors.current
    val typography = DuduTypography.current
    val plugins = PluginManager.getInstance(LocalContext.current)
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val maxSwipePx = with(density) { 132.dp.toPx() }
    val disconnectThresholdPx = with(density) { 72.dp.toPx() }
    val swipeOffsetX = remember(host.id) { Animatable(0f) }
    val hostLabel = host.transport.endpoint(host.username, host.host, host.port)
    val styleColor = hostColorTagColor(displayStyle.colorTag, colors)

    LaunchedEffect(isConnected) {
        if (!isConnected) {
            swipeOffsetX.snapTo(0f)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .zIndex(if (isDragging) 1f else 0f)
            .graphicsLayer { translationY = dragOffsetY }
            .onGloballyPositioned { onHeightMeasured(it.size.height.toFloat()) }
            .clip(DuduShapes.card),
    ) {
        if (isConnected) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(colors.warning.copy(alpha = 0.85f))
                    .padding(end = 14.dp),
                contentAlignment = Alignment.CenterEnd,
            ) {
                DuduText(
                    stringResource(R.string.server_list_swipe_disconnect),
                    style = typography.labelSmall,
                    color = colors.background,
                )
            }
        }

        DuduCard(
            modifier = Modifier
                .fillMaxWidth()
                .offset { IntOffset(swipeOffsetX.value.roundToInt(), 0) }
                .pointerInput(host.id, isConnected) {
                    if (!isConnected) return@pointerInput
                    detectHorizontalDragGestures(
                        onHorizontalDrag = { change, dragAmount ->
                            change.consume()
                            val next = (swipeOffsetX.value + dragAmount).coerceIn(-maxSwipePx, 0f)
                            scope.launch { swipeOffsetX.snapTo(next) }
                        },
                        onDragEnd = {
                            if (swipeOffsetX.value <= -disconnectThresholdPx) {
                                onDisconnect()
                            }
                            scope.launch { swipeOffsetX.animateTo(0f, animationSpec = tween(140)) }
                        },
                    )
                }
                .combinedClickable(
                    onClick = { if (selectionMode) onToggleSelect() else onConnect() },
                    onLongClick = onLongPress,
                ),
            background = colors.surface,
            border = when {
                isSelected -> colors.accent.copy(alpha = 0.65f)
                isConnected -> colors.success.copy(alpha = 0.50f)
                displayStyle.production -> colors.error.copy(alpha = 0.55f)
                displayStyle.colorTag != HostColorTag.None -> styleColor.copy(alpha = 0.50f)
                else -> colors.border.copy(alpha = 0.35f)
            },
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(start = 12.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(styleColor.copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center,
                ) {
                    DuduIcon(Icon.Terminal, color = styleColor, size = 20.dp)
                    if (isConnected) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(colors.surface)
                                .padding(2.dp)
                                .clip(CircleShape)
                                .background(colors.success),
                        )
                    }
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(1.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        DuduText(
                            text = host.name,
                            style = typography.title,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        if (host.pinned) {
                            DuduIcon(Icon.StarFilled, color = colors.accent, size = 14.dp)
                        }
                        if (displayStyle.production) {
                            TuiBadge(
                                text = stringResource(R.string.host_production_badge),
                                color = colors.error,
                            )
                        }
                        if (host.transport == Transport.TailscaleSSH) {
                            TuiBadge(text = stringResource(R.string.badge_tailscale), color = colors.accent)
                        }
                        host.transportId?.let { id ->
                            TuiBadge(
                                text = plugins.transports[id]?.displayName ?: id,
                                color = colors.accentSecondary,
                            )
                        }
                    }
                    DuduText(
                        text = hostLabel,
                        style = typography.bodySmall,
                        color = colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    forwardStatus?.let { PortForwardStatusLine(it) }
                }
                if (selectionMode) {
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .clip(CircleShape)
                            .background(
                                if (isSelected) colors.accent else colors.surfaceVariant
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (isSelected) {
                            DuduIcon(Icon.Check, color = colors.onAccent, size = 16.dp)
                        }
                    }
                } else {
                    if (dragEnabled) {
                        Box(
                            modifier =
                                Modifier.size(32.dp)
                                    .clip(DuduShapes.small)
                                    .pointerInput(host.id) {
                                        detectDragGestures(
                                            onDragStart = { onDragStart() },
                                            onDragEnd = { onDragEnd() },
                                            onDragCancel = { onDragCancel() },
                                            onDrag = { change, dragAmount ->
                                                change.consume()
                                                onDrag(dragAmount.y)
                                            },
                                        )
                                    },
                            contentAlignment = Alignment.Center,
                        ) {
                            DuduText(
                                text = "\u22EE\u22EE",
                                style = typography.labelSmall,
                                color = colors.textMuted,
                            )
                        }
                    }
                    DuduIconButton(
                        icon = Icon.Edit,
                        contentDescription = stringResource(R.string.action_edit),
                        onClick = onEdit,
                        tint = colors.textMuted,
                        buttonSize = 40.dp,
                        iconSize = 19.dp,
                        modifier = Modifier.semantics { testTag = "host_edit_${host.id}" },
                    )
                    if (isConnected) {
                        DuduIconButton(
                            icon = Icon.Add,
                            contentDescription =
                                stringResource(R.string.server_list_cd_new_connection, host.name),
                            onClick = onNewConnection,
                            tint = colors.accent,
                            buttonSize = 34.dp,
                            iconSize = 18.dp,
                            modifier =
                                Modifier.semantics {
                                    testTag = "host_new_connection_${host.id}"
                                },
                        )
                    }
                    DuduButton(
                        onClick = { if (isConnected) onDisconnect() else onConnect() },
                        variant = DuduButtonVariant.Ghost,
                        backgroundColor = if (isConnected) colors.warning.copy(alpha = 0.15f) else colors.accent.copy(alpha = 0.13f),
                        testTag = "host_connect_${host.id}",
                        contentDescription =
                            if (isConnected) {
                                stringResource(R.string.server_list_cd_disconnect_from, host.name)
                            } else {
                                stringResource(R.string.server_list_cd_connect_to, host.name)
                            },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 5.dp),
                    ) {
                        DuduText(
                            text =
                                if (isConnected) {
                                    stringResource(R.string.action_disconnect)
                                } else {
                                    stringResource(R.string.action_connect)
                                },
                            style = typography.labelSmall,
                            color = if (isConnected) colors.warning else colors.accent,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun HostSectionHeader(
    title: String,
    count: Int,
    collapsible: Boolean,
    collapsed: Boolean,
    onToggle: () -> Unit,
    onMoveUp: (() -> Unit)? = null,
    onMoveDown: (() -> Unit)? = null,
) {
    val colors = DuduColors.current
    val typography = DuduTypography.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (collapsible) {
                    Modifier
                        .heightIn(min = 40.dp)
                        .clip(DuduShapes.small)
                        .combinedClickable(onClick = onToggle)
                } else {
                    Modifier
                }
            )
            .padding(start = 4.dp, top = 6.dp, bottom = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (collapsible) {
            DuduIcon(
                icon = if (collapsed) Icon.ChevronRight else Icon.ChevronDown,
                color = colors.textMuted,
                size = 16.dp,
            )
        }
        DuduText(
            text = title,
            style = typography.labelSmall.copy(fontSize = 13.sp),
            color = colors.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        DuduText(
            text = count.toString(),
            style = typography.labelSmall,
            color = colors.textMuted,
        )
        if (onMoveUp != null || onMoveDown != null) {
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                if (onMoveUp != null) {
                    DuduButton(
                        onClick = onMoveUp,
                        variant = DuduButtonVariant.Ghost,
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                        contentDescription = stringResource(R.string.server_list_group_move_up),
                    ) {
                        DuduText(
                            "\u2191",
                            style = typography.labelSmall,
                            color = colors.textMuted,
                        )
                    }
                }
                if (onMoveDown != null) {
                    DuduButton(
                        onClick = onMoveDown,
                        variant = DuduButtonVariant.Ghost,
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                        contentDescription = stringResource(R.string.server_list_group_move_down),
                    ) {
                        DuduText(
                            "\u2193",
                            style = typography.labelSmall,
                            color = colors.textMuted,
                        )
                    }
                }
            }
        }
    }
}

private fun applyHostOrder(
    hosts: List<HostProfile>,
    order: List<Long>?,
): List<HostProfile> {
    if (order.isNullOrEmpty()) return hosts
    val rank = order.withIndex().associate { it.value to it.index }
    return hosts.sortedBy { rank[it.id] ?: Int.MAX_VALUE }
}

private fun applyGroupOrder(groups: List<String>, order: List<String>): List<String> {
    if (order.isEmpty()) return groups.sortedBy { it.lowercase() }
    val rank = order.withIndex().associate { it.value to it.index }
    return groups.sortedWith(
        compareBy<String> { rank[it] ?: Int.MAX_VALUE }.thenBy { it.lowercase() }
    )
}

@Composable
private fun PortForwardStatusLine(status: PortForwardStatus) {
    val colors = DuduColors.current
    val (text, color) =
        when (status) {
            PortForwardStatus.Starting ->
                stringResource(R.string.port_forward_status_starting) to colors.textMuted
            is PortForwardStatus.Active ->
                stringResource(
                    R.string.port_forward_status_active,
                    status.forwards.joinToString(", ") { it.label },
                ) to colors.success
            is PortForwardStatus.Failed ->
                stringResource(R.string.port_forward_status_failed, status.message) to colors.error
        }
    DuduText(
        text,
        style = DuduTypography.current.labelSmall,
        color = color,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
    )
}


@Composable
private fun BatchCommandDialog(
    hostCount: Int,
    snippets: List<CommandSnippet>,
    batchRun: BatchCommandRunState?,
    onRun: (String) -> Unit,
    onClear: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = DuduColors.current
    val typography = DuduTypography.current
    var command by remember { mutableStateOf("") }
    if (batchRun == null) {
        DuduDialog(
            title = stringResource(R.string.batch_command_title, hostCount),
            confirmLabel = stringResource(R.string.batch_command_run),
            onConfirm = { if (command.isNotBlank()) onRun(command) },
            onDismiss = onDismiss,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                DuduText(
                    text = stringResource(R.string.batch_command_hint),
                    style = typography.bodySmall,
                    color = colors.textMuted,
                )
                if (snippets.isNotEmpty()) {
                    Row(
                        modifier =
                            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        snippets.forEach { snippet ->
                            DuduButton(
                                onClick = { command = snippet.command },
                                variant = DuduButtonVariant.Ghost,
                                bracketed = true,
                                contentPadding =
                                    PaddingValues(horizontal = 8.dp, vertical = 3.dp),
                            ) {
                                DuduText(
                                    text = snippet.name,
                                    style = typography.labelSmall,
                                    color = colors.accent,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
                DuduTextField(
                    value = command,
                    onValueChange = { command = it },
                    label = stringResource(R.string.batch_command_input_label),
                    singleLine = false,
                    autoFocus = true,
                )
            }
        }
    } else {
        DuduDialog(
            title = stringResource(R.string.batch_command_title, batchRun.results.size),
            confirmLabel = stringResource(R.string.action_close),
            onConfirm = {
                if (!batchRun.isRunning) {
                    onClear()
                    onDismiss()
                }
            },
            onDismiss = {
                if (!batchRun.isRunning) {
                    onClear()
                    onDismiss()
                }
            },
            showDismiss = false,
        ) {
            Column(
                modifier =
                    Modifier.fillMaxWidth()
                        .heightIn(max = 420.dp)
                        .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                DuduText(
                    text = batchRun.command,
                    style = typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                    color = colors.textSecondary,
                )
                batchRun.results.forEach { result ->
                    val statusText =
                        when (result.status) {
                            BatchCommandStatus.Pending ->
                                stringResource(R.string.batch_command_pending)
                            BatchCommandStatus.Running ->
                                stringResource(R.string.batch_command_running)
                            BatchCommandStatus.Done -> stringResource(R.string.batch_command_ok)
                            BatchCommandStatus.Failed ->
                                result.error
                                    ?: result.exitCode?.let {
                                        stringResource(R.string.batch_command_exit, it)
                                    }
                                    ?: stringResource(R.string.batch_command_failed)
                        }
                    val statusColor =
                        when (result.status) {
                            BatchCommandStatus.Done -> colors.success
                            BatchCommandStatus.Failed -> colors.error
                            BatchCommandStatus.Running -> colors.accent
                            BatchCommandStatus.Pending -> colors.textMuted
                        }
                    Column(
                        modifier =
                            Modifier.fillMaxWidth()
                                .clip(DuduShapes.medium)
                                .background(colors.surfaceVariant)
                                .border(1.dp, colors.border, DuduShapes.medium)
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            DuduText(
                                text = result.hostName,
                                style = typography.label,
                                color = colors.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            DuduText(
                                text = statusText,
                                style = typography.labelSmall,
                                color = statusColor,
                                maxLines = 1,
                            )
                        }
                        if (result.output.isNotBlank()) {
                            DuduText(
                                text = result.output.take(4000),
                                style =
                                    typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                                color = colors.textSecondary,
                            )
                        }
                    }
                }
            }
        }
    }
}
