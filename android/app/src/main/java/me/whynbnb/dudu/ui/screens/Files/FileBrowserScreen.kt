package me.whynbnb.dudu.ui.screens.Files

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import me.whynbnb.dudu.R
import me.whynbnb.dudu.ui.components.DuduButton
import me.whynbnb.dudu.ui.components.DuduButtonVariant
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
    onOpenFile: (FileBrowserEntry) -> Unit,
    onDownloadFile: (FileBrowserEntry) -> Unit,
    onDeleteFile: (FileBrowserEntry) -> Unit,
    onRenameFile: (FileBrowserEntry) -> Unit = {},
    onEditFile: (FileBrowserEntry) -> Unit = {},
    onNewFolder: () -> Unit = {},
    onChmodFile: (FileBrowserEntry) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val colors = DuduColors.current
    val typography = DuduTypography.current
    var searchQuery by remember { mutableStateOf("") }
    var showSortDropdown by remember { mutableStateOf(false) }
    var optionsEntryPath by remember { mutableStateOf<String?>(null) }

    BackHandler {
        if (state.currentPath == "/" || state.currentPath == state.resolvedHomePath) {
            onBackToTerminal()
        } else {
            onGoUp()
        }
    }

    LaunchedEffect(state.currentPath) { searchQuery = "" }

    val filteredEntries =
        remember(state.entries, searchQuery) {
            if (searchQuery.isBlank()) state.entries
            else state.entries.filter { it.name.contains(searchQuery, ignoreCase = true) }
        }

    Column(modifier = modifier.fillMaxSize().padding(horizontal = 10.dp, vertical = 6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            DuduButton(
                onClick = onBackToTerminal,
                variant = DuduButtonVariant.Ghost,
                bracketed = false,
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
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
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
            ) {
                RefreshIcon(color = colors.textSecondary, modifier = Modifier.size(18.dp))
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
                                                    if (optionsEntryPath == entry.path) colors.surfaceVariant
                                                    else colors.surface
                                                )
                                                .defaultMinSize(minHeight = 44.dp)
                                                .combinedClickable(
                                                    onClick = {
                                                        optionsEntryPath = null
                                                        when (entry.type) {
                                                            FileEntryType.Directory,
                                                            FileEntryType.Symlink ->
                                                                onOpenPath(entry.path)
                                                            else -> Unit
                                                        }
                                                    },
                                                    onLongClick = {
                                                        optionsEntryPath =
                                                            if (optionsEntryPath == entry.path) null
                                                            else entry.path
                                                    },
                                                )
                                                .padding(horizontal = 10.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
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
                                        DuduButton(
                                            onClick = { onCopyPath(entry.path) },
                                            variant = DuduButtonVariant.Ghost,
                                            bracketed = false,
                                            contentPadding =
                                                PaddingValues(horizontal = 4.dp, vertical = 4.dp),
                                        ) {
                                            CopyIcon(
                                                color = colors.textMuted,
                                                modifier = Modifier.size(16.dp),
                                            )
                                        }
                                    }
                                    if (optionsEntryPath == entry.path) {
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
            Row(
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
                    onClick = onImportFile,
                    variant = DuduButtonVariant.Ghost,
                    bracketed = true,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                ) {
                    DuduText("\u2191", style = typography.label, color = colors.textSecondary)
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            DuduText(state.currentPath, style = typography.labelSmall, color = colors.textMuted)
        }
    }
}
