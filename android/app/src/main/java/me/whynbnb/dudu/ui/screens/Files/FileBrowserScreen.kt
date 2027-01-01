package me.whynbnb.dudu.ui.screens.Files

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import me.whynbnb.dudu.R
import me.whynbnb.dudu.ui.components.DuduButton
import me.whynbnb.dudu.ui.components.DuduButtonVariant
import me.whynbnb.dudu.ui.components.DuduDialog
import me.whynbnb.dudu.ui.components.DuduIcon
import me.whynbnb.dudu.ui.components.DuduIcon as Icon
import me.whynbnb.dudu.ui.components.DuduText
import me.whynbnb.dudu.ui.components.DuduTextField
import me.whynbnb.dudu.ui.theme.DuduColors
import me.whynbnb.dudu.ui.theme.DuduShapes
import me.whynbnb.dudu.ui.theme.DuduTypography

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FileBrowserScreen(
    state: FileBrowserUiState,
    onGoUp: () -> Unit,
    onRefresh: () -> Unit,
    onSelectSort: (FileSort) -> Unit,
    onOpenPath: (String) -> Unit,
    onBackToTerminal: () -> Unit,
    onCopyPath: (String) -> Unit,
    onImportFile: () -> Unit,
    onImportFolder: () -> Unit = {},
    onOpenFile: (FileBrowserEntry) -> Unit,
    onDownloadFile: (FileBrowserEntry) -> Unit,
    onDeleteFile: (FileBrowserEntry) -> Unit,
    onRenameFile: (FileBrowserEntry) -> Unit = {},
    onEditFile: (FileBrowserEntry) -> Unit = {},
    onNewFolder: () -> Unit = {},
    onNewFile: () -> Unit = {},
    onChmodFile: (FileBrowserEntry) -> Unit = {},
    onDeleteEntries: (List<FileBrowserEntry>) -> Unit = {},
    onCopyEntries: (List<FileBrowserEntry>, String) -> Unit = { _, _ -> },
    onMoveEntries: (List<FileBrowserEntry>, String) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier,
) {
    val colors = DuduColors.current
    val typography = DuduTypography.current
    var searchQuery by remember { mutableStateOf("") }
    var showSortDropdown by remember { mutableStateOf(false) }
    var optionsEntryPath by remember { mutableStateOf<String?>(null) }
    var selectionActive by remember { mutableStateOf(false) }
    var selectedPaths by remember { mutableStateOf(setOf<String>()) }
    var destinationAction by remember { mutableStateOf<EntryTransferAction?>(null) }

    fun clearSelection() {
        selectionActive = false
        selectedPaths = emptySet()
        optionsEntryPath = null
    }

    BackHandler {
        when {
            selectionActive -> clearSelection()
            state.currentPath == "/" || state.currentPath == state.resolvedHomePath ->
                onBackToTerminal()
            else -> onGoUp()
        }
    }

    LaunchedEffect(state.currentPath) {
        searchQuery = ""
        clearSelection()
    }

    val filteredEntries =
        remember(state.entries, searchQuery) {
            if (searchQuery.isBlank()) state.entries
            else state.entries.filter { it.name.contains(searchQuery, ignoreCase = true) }
        }
    val selectedEntries = state.entries.filter { it.path in selectedPaths }

    Column(modifier = modifier.fillMaxSize().padding(horizontal = 10.dp, vertical = 6.dp)) {
        if (selectionActive) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                DuduButton(
                    onClick = { clearSelection() },
                    variant = DuduButtonVariant.Ghost,
                    bracketed = true,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                ) {
                    DuduText(
                        stringResource(R.string.action_cancel),
                        style = typography.label,
                        color = colors.textSecondary,
                    )
                }
                DuduText(
                    stringResource(R.string.files_selected_count, selectedEntries.size),
                    style = typography.label,
                    color = colors.accent,
                    modifier = Modifier.weight(1f),
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                DuduButton(
                    onClick = { destinationAction = EntryTransferAction.Copy },
                    enabled = selectedEntries.isNotEmpty(),
                    variant = DuduButtonVariant.Ghost,
                    bracketed = true,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                ) {
                    DuduText(
                        stringResource(R.string.action_copy),
                        style = typography.label,
                        color = colors.accent,
                    )
                }
                DuduButton(
                    onClick = { destinationAction = EntryTransferAction.Move },
                    enabled = selectedEntries.isNotEmpty(),
                    variant = DuduButtonVariant.Ghost,
                    bracketed = true,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                ) {
                    DuduText(
                        stringResource(R.string.files_move),
                        style = typography.label,
                        color = colors.accent,
                    )
                }
                DuduButton(
                    onClick = {
                        onDeleteEntries(selectedEntries)
                        clearSelection()
                    },
                    enabled = selectedEntries.isNotEmpty(),
                    variant = DuduButtonVariant.Ghost,
                    bracketed = true,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                ) {
                    DuduText(
                        stringResource(R.string.action_delete),
                        style = typography.label,
                        color = colors.error,
                    )
                }
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                DuduButton(
                    onClick = onBackToTerminal,
                    variant = DuduButtonVariant.Ghost,
                    bracketed = false,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                ) {
                    TerminalIcon(color = colors.success, modifier = Modifier.size(20.dp))
                }
                DuduTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    label = "",
                    placeholder = stringResource(R.string.files_filter_placeholder),
                    singleLine = true,
                    showLabel = false,
                    autoFocus = false,
                    modifier = Modifier.weight(1f),
                )
                DuduButton(
                    onClick = onRefresh,
                    variant = DuduButtonVariant.Ghost,
                    bracketed = false,
                    contentPadding = PaddingValues(horizontal = 11.dp, vertical = 8.dp),
                ) {
                    RefreshIcon(color = colors.textSecondary, modifier = Modifier.size(18.dp))
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            when {
                state.isLoading -> DuduText(stringResource(R.string.files_loading), style = typography.body)
                state.error != null ->
                    DuduText(state.error, style = typography.body, color = colors.error)
                state.entries.isEmpty() ->
                    DuduText(
                        stringResource(R.string.files_empty_directory),
                        style = typography.body,
                        color = colors.textMuted,
                    )
                filteredEntries.isEmpty() ->
                    DuduText(stringResource(R.string.files_no_matches), style = typography.body, color = colors.textMuted)
                else ->
                    key(state.currentPath) {
                        val lazyState = rememberLazyListState()
                        LazyColumn(
                            state = lazyState,
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            items(filteredEntries, key = { it.path }) { entry ->
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    Row(
                                        modifier =
                                            Modifier.fillMaxWidth()
                                                .clip(DuduShapes.small)
                                                .background(
                                                    when {
                                                        entry.path in selectedPaths ->
                                                            colors.accent.copy(alpha = 0.16f)
                                                        optionsEntryPath == entry.path ->
                                                            colors.surfaceVariant
                                                        else -> colors.surface
                                                    }
                                                )
                                                .defaultMinSize(minHeight = 48.dp)
                                                .combinedClickable(
                                                    onClick = {
                                                        if (selectionActive) {
                                                            selectedPaths =
                                                                if (entry.path in selectedPaths) {
                                                                    selectedPaths - entry.path
                                                                } else {
                                                                    selectedPaths + entry.path
                                                                }
                                                            optionsEntryPath = null
                                                        } else {
                                                            optionsEntryPath = null
                                                            when (entry.type) {
                                                                FileEntryType.Directory,
                                                                FileEntryType.Symlink ->
                                                                    onOpenPath(entry.path)
                                                                else -> Unit
                                                            }
                                                        }
                                                    },
                                                    onLongClick = {
                                                        if (selectionActive) {
                                                            selectedPaths =
                                                                if (entry.path in selectedPaths) {
                                                                    selectedPaths - entry.path
                                                                } else {
                                                                    selectedPaths + entry.path
                                                                }
                                                            optionsEntryPath = null
                                                        } else {
                                                            optionsEntryPath =
                                                                if (optionsEntryPath == entry.path) null
                                                                else entry.path
                                                        }
                                                    },
                                                )
                                                .padding(horizontal = 10.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        if (selectionActive) {
                                            Box(
                                                modifier = Modifier
                                                    .size(18.dp)
                                                    .clip(DuduShapes.small)
                                                    .background(
                                                        if (entry.path in selectedPaths) colors.accent
                                                        else colors.surfaceVariant
                                                    ),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                if (entry.path in selectedPaths) {
                                                    DuduIcon(
                                                        icon = Icon.Check,
                                                        color = colors.onAccent,
                                                        size = 12.dp,
                                                    )
                                                }
                                            }
                                            Spacer(modifier = Modifier.width(8.dp))
                                        }
                                        FileEntryIcon(
                                            entry = entry,
                                            modifier = Modifier.size(20.dp),
                                        )
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            DuduText(entry.name, style = typography.body)
                                            val meta =
                                                listOfNotNull(
                                                        entry.sizeBytes?.let { formatFileSize(it) },
                                                        entry.modifiedAtText,
                                                    )
                                                    .joinToString("  ")
                                            if (meta.isNotBlank()) {
                                                DuduText(
                                                    meta,
                                                    style = typography.labelSmall,
                                                    color = colors.textMuted,
                                                )
                                            }
                                        }
                                        if (!selectionActive) {
                                            DuduButton(
                                                onClick = { onCopyPath(entry.path) },
                                                variant = DuduButtonVariant.Ghost,
                                                bracketed = false,
                                                contentPadding =
                                                    PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                            ) {
                                                CopyIcon(
                                                    color = colors.textMuted,
                                                    modifier = Modifier.size(16.dp),
                                                )
                                            }
                                        }
                                    }
                                    if (!selectionActive && optionsEntryPath == entry.path) {
                                        Box(
                                            modifier = Modifier.fillMaxWidth().padding(end = 8.dp),
                                            contentAlignment = Alignment.CenterEnd,
                                        ) {
                                            Column(
                                                modifier =
                                                    Modifier
                                                        .clip(DuduShapes.medium)
                                                        .background(
                                                            colors.background,
                                                            DuduShapes.medium,
                                                        )
                                                        .border(1.dp, colors.border, DuduShapes.medium)
                                                        .padding(4.dp),
                                                verticalArrangement = Arrangement.spacedBy(2.dp),
                                            ) {
                                                DuduButton(
                                                    onClick = {
                                                        selectionActive = true
                                                        selectedPaths = selectedPaths + entry.path
                                                        optionsEntryPath = null
                                                    },
                                                    variant = DuduButtonVariant.Ghost,
                                                    bracketed = true,
                                                    contentPadding =
                                                        PaddingValues(
                                                            horizontal = 10.dp,
                                                            vertical = 6.dp,
                                                        ),
                                                ) {
                                                    DuduText(
                                                        stringResource(R.string.files_select),
                                                        style = typography.label,
                                                        color = colors.accent,
                                                    )
                                                }
                                                if (entry.type != FileEntryType.Directory) {
                                                    DuduButton(
                                                        onClick = {
                                                            onOpenFile(entry)
                                                            optionsEntryPath = null
                                                        },
                                                        variant = DuduButtonVariant.Ghost,
                                                        bracketed = true,
                                                        contentPadding =
                                                            PaddingValues(
                                                                horizontal = 10.dp,
                                                                vertical = 6.dp,
                                                            ),
                                                    ) {
                                                        DuduText(
                                                            stringResource(R.string.action_open),
                                                            style = typography.label,
                                                            color = colors.textMuted,
                                                        )
                                                    }
                                                    DuduButton(
                                                        onClick = {
                                                            onEditFile(entry)
                                                            optionsEntryPath = null
                                                        },
                                                        variant = DuduButtonVariant.Ghost,
                                                        bracketed = true,
                                                        contentPadding =
                                                            PaddingValues(
                                                                horizontal = 10.dp,
                                                                vertical = 6.dp,
                                                            ),
                                                    ) {
                                                        DuduText(
                                                            stringResource(R.string.files_edit_file),
                                                            style = typography.label,
                                                            color = colors.textMuted,
                                                        )
                                                    }
                                                    DuduButton(
                                                        onClick = {
                                                            onDownloadFile(entry)
                                                            optionsEntryPath = null
                                                        },
                                                        variant = DuduButtonVariant.Ghost,
                                                        bracketed = true,
                                                        contentPadding =
                                                            PaddingValues(
                                                                horizontal = 10.dp,
                                                                vertical = 6.dp,
                                                            ),
                                                    ) {
                                                        DuduText(
                                                            stringResource(R.string.action_download),
                                                            style = typography.label,
                                                            color = colors.textMuted,
                                                        )
                                                    }
                                                }
                                                if (entry.type == FileEntryType.Directory) {
                                                    DuduButton(
                                                        onClick = {
                                                            onDownloadFile(entry)
                                                            optionsEntryPath = null
                                                        },
                                                        variant = DuduButtonVariant.Ghost,
                                                        bracketed = true,
                                                        contentPadding =
                                                            PaddingValues(
                                                                horizontal = 10.dp,
                                                                vertical = 6.dp,
                                                            ),
                                                    ) {
                                                        DuduText(
                                                            stringResource(R.string.action_download),
                                                            style = typography.label,
                                                            color = colors.textMuted,
                                                        )
                                                    }
                                                }
                                                DuduButton(
                                                    onClick = {
                                                        onChmodFile(entry)
                                                        optionsEntryPath = null
                                                    },
                                                    variant = DuduButtonVariant.Ghost,
                                                    bracketed = true,
                                                    contentPadding =
                                                        PaddingValues(
                                                            horizontal = 10.dp,
                                                            vertical = 6.dp,
                                                        ),
                                                ) {
                                                    DuduText(
                                                        stringResource(R.string.files_permissions),
                                                        style = typography.label,
                                                        color = colors.textMuted,
                                                    )
                                                }
                                                DuduButton(
                                                    onClick = {
                                                        onRenameFile(entry)
                                                        optionsEntryPath = null
                                                    },
                                                    variant = DuduButtonVariant.Ghost,
                                                    bracketed = true,
                                                    contentPadding =
                                                        PaddingValues(
                                                            horizontal = 10.dp,
                                                            vertical = 6.dp,
                                                        ),
                                                ) {
                                                    DuduText(
                                                        stringResource(R.string.action_rename),
                                                        style = typography.label,
                                                        color = colors.textMuted,
                                                    )
                                                }
                                                DuduButton(
                                                    onClick = {
                                                        onDeleteFile(entry)
                                                        optionsEntryPath = null
                                                    },
                                                    variant = DuduButtonVariant.Ghost,
                                                    bracketed = true,
                                                    contentPadding =
                                                        PaddingValues(
                                                            horizontal = 10.dp,
                                                            vertical = 6.dp,
                                                        ),
                                                ) {
                                                    DuduText(
                                                        stringResource(R.string.action_delete),
                                                        style = typography.label,
                                                        color = colors.error,
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                DuduButton(
                    onClick = {
                        if (
                            state.currentPath == "/" || state.currentPath == state.resolvedHomePath
                        ) {
                            onBackToTerminal()
                        } else {
                            onGoUp()
                        }
                    },
                    variant = DuduButtonVariant.Ghost,
                    bracketed = true,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                ) {
                    DuduText("\u2190", style = typography.label, color = colors.textSecondary)
                }

                Box {
                    DuduButton(
                        onClick = { showSortDropdown = true },
                        variant = DuduButtonVariant.Ghost,
                        bracketed = true,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    ) {
                        DuduText("\u21C5", style = typography.label, color = colors.textSecondary)
                    }
                    if (showSortDropdown) {
                        Popup(
                            onDismissRequest = { showSortDropdown = false },
                            properties = PopupProperties(focusable = true),
                        ) {
                            Column(
                                modifier =
                                    Modifier
                                        .clip(DuduShapes.medium)
                                        .background(colors.background, DuduShapes.medium)
                                        .border(1.dp, colors.border, DuduShapes.medium)
                                        .padding(4.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                FileSort.entries.forEach { sort ->
                                    val isSelected = sort == state.sort
                                    DuduButton(
                                        onClick = {
                                            onSelectSort(sort)
                                            showSortDropdown = false
                                        },
                                        variant =
                                            if (isSelected) DuduButtonVariant.Filled
                                            else DuduButtonVariant.Ghost,
                                        bracketed = true,
                                        contentPadding =
                                            PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                    ) {
                                        DuduText(
                                            sort.name.lowercase(),
                                            style = typography.label,
                                            color =
                                                if (isSelected) colors.onAccent
                                                else colors.textMuted,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                DuduButton(
                    onClick = onNewFolder,
                    variant = DuduButtonVariant.Ghost,
                    bracketed = true,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    contentDescription = stringResource(R.string.files_new_folder),
                ) {
                    DuduText("+", style = typography.label, color = colors.textSecondary)
                }
                DuduButton(
                    onClick = onNewFile,
                    variant = DuduButtonVariant.Ghost,
                    bracketed = true,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    contentDescription = stringResource(R.string.files_new_file),
                ) {
                    DuduText(
                        stringResource(R.string.files_new_file_short),
                        style = typography.labelSmall,
                        color = colors.textSecondary,
                    )
                }
                DuduButton(
                    onClick = onImportFile,
                    variant = DuduButtonVariant.Ghost,
                    bracketed = true,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    contentDescription = stringResource(R.string.files_upload_files),
                ) {
                    DuduText("\u2191", style = typography.label, color = colors.textSecondary)
                }
                DuduButton(
                    onClick = onImportFolder,
                    variant = DuduButtonVariant.Ghost,
                    bracketed = true,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    contentDescription = stringResource(R.string.files_upload_folder),
                ) {
                    DuduText(
                        stringResource(R.string.files_upload_folder_short),
                        style = typography.labelSmall,
                        color = colors.textSecondary,
                    )
                }
            }
            }

            Spacer(modifier = Modifier.height(4.dp))

            DuduText(
                state.currentPath,
                style = typography.labelSmall,
                color = colors.textMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 4.dp),
            )
        }
    }

    destinationAction?.let { action ->
        DestinationPathDialog(
            title =
                stringResource(
                    if (action == EntryTransferAction.Copy) R.string.files_copy_to_title
                    else R.string.files_move_to_title,
                ),
            label = stringResource(R.string.files_destination_label),
            initialPath = state.currentPath,
            confirmLabel =
                stringResource(
                    if (action == EntryTransferAction.Copy) R.string.action_copy
                    else R.string.files_move,
                ),
            onConfirm = { path ->
                when (action) {
                    EntryTransferAction.Copy -> onCopyEntries(selectedEntries, path)
                    EntryTransferAction.Move -> onMoveEntries(selectedEntries, path)
                }
                destinationAction = null
                clearSelection()
            },
            onDismiss = { destinationAction = null },
        )
    }
}

private enum class EntryTransferAction { Copy, Move }

@Composable
private fun DestinationPathDialog(
    title: String,
    label: String,
    initialPath: String,
    confirmLabel: String,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = DuduColors.current
    val typography = DuduTypography.current
    var path by remember(initialPath) { mutableStateOf(initialPath) }
    val valid = path.trim().isNotEmpty()
    DuduDialog(
        title = title,
        confirmLabel = confirmLabel,
        onConfirm = { if (valid) onConfirm(path.trim()) },
        onDismiss = onDismiss,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            DuduTextField(
                value = path,
                onValueChange = { path = it },
                label = label,
                singleLine = true,
                autoFocus = true,
            )
            if (!valid) {
                DuduText(
                    stringResource(R.string.files_invalid_name),
                    style = typography.bodySmall,
                    color = colors.error,
                )
            }
        }
    }
}

