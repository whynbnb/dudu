package me.whynbnb.dudu.ui.screens.Terminal

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import android.webkit.MimeTypeMap
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import me.whynbnb.dudu.R
import me.whynbnb.dudu.data.repository.ClipboardHistoryRepository
import me.whynbnb.dudu.ui.components.DuduButton
import me.whynbnb.dudu.ui.components.DuduButtonVariant
import me.whynbnb.dudu.ui.components.DuduDialog
import me.whynbnb.dudu.ui.components.DuduText
import me.whynbnb.dudu.ui.components.DuduTextField
import me.whynbnb.dudu.ui.screens.Files.ConnectionTab
import me.whynbnb.dudu.ui.screens.Files.FileBrowserEntry
import me.whynbnb.dudu.ui.screens.Files.FileEntryType
import me.whynbnb.dudu.ui.screens.Files.FileBrowserScreen
import me.whynbnb.dudu.ui.screens.Files.FileBrowserUiState
import me.whynbnb.dudu.ui.screens.Files.UploadProgress
import me.whynbnb.dudu.ui.screens.Files.formatFileSize
import me.whynbnb.dudu.ui.theme.DuduColors
import me.whynbnb.dudu.ui.theme.DuduShapes
import me.whynbnb.dudu.ui.theme.DuduTypography
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Stable
internal class TerminalFileTransfers(
    private val context: Context,
    private val vm: TerminalViewModel,
    private val scope: CoroutineScope,
) {
    private var pendingDownload by mutableStateOf<PendingDownload?>(null)
    private var pendingDownloadName by mutableStateOf("download.bin")
    private var pendingDelete by mutableStateOf<List<FileBrowserEntry>>(emptyList())
    private var transferJob: Job? = null
    private var pendingRename by mutableStateOf<FileBrowserEntry?>(null)
    private var pendingNewFolder by mutableStateOf(false)
    private var pendingNewFile by mutableStateOf(false)
    private var pendingEdit by mutableStateOf<PendingFileEdit?>(null)
    private var pendingChmod by mutableStateOf<FileBrowserEntry?>(null)
    private var importLauncher: (() -> Unit)? = null
    private var downloadLauncher: ((String) -> Unit)? = null

    val pendingDeleteEntries: List<FileBrowserEntry>
        get() = pendingDelete

    val pendingRenameEntry: FileBrowserEntry?
        get() = pendingRename

    val isNewFolderPending: Boolean
        get() = pendingNewFolder

    val isNewFilePending: Boolean
        get() = pendingNewFile

    val pendingFileEdit: PendingFileEdit?
        get() = pendingEdit

    val pendingChmodEntry: FileBrowserEntry?
        get() = pendingChmod

    internal fun attachLaunchers(
        onImport: () -> Unit,
        onDownload: (String) -> Unit,
    ) {
        importLauncher = onImport
        downloadLauncher = onDownload
    }

    fun importFiles() {
        importLauncher?.invoke()
    }

    internal fun onImportResult(uris: List<Uri>) {
        if (uris.isEmpty()) return
        val tabId = vm.activeTabId.value ?: return
        transferJob?.cancel()
        val total = uris.size
        val job =
            scope.launch(Dispatchers.IO) {
                var success = 0
                var failed = 0
                var lastError: String? = null
                try {
                    uris.forEachIndexed { index, uri ->
                        currentCoroutineContext().ensureActive()
                        val fileName =
                            context.contentResolver
                                .query(uri, null, null, null, null)
                                ?.use { cursor ->
                                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                                    if (cursor.moveToFirst() && idx >= 0) cursor.getString(idx) else null
                                } ?: uri.lastPathSegment ?: "uploaded_${index}"
                        val fileSize =
                            context.contentResolver
                                .query(uri, null, null, null, null)
                                ?.use { cursor ->
                                    val idx = cursor.getColumnIndex(OpenableColumns.SIZE)
                                    if (cursor.moveToFirst() && idx >= 0) cursor.getLong(idx) else 0L
                                } ?: 0L
                        var targetPath: String? = null
                        var uploadOpen = false
                        try {
                            val stream =
                                context.contentResolver.openInputStream(uri)
                                    ?: throw IllegalStateException("Cannot open file")
                            stream.use { input ->
                                targetPath = vm.beginUpload(tabId, fileName)
                                uploadOpen = true
                                vm.setUploadProgress(
                                    tabId,
                                    UploadProgress(
                                        fileName = fileName,
                                        bytesWritten = 0,
                                        totalBytes = fileSize,
                                        fileIndex = index,
                                        totalFiles = total,
                                    ),
                                )
                                val buffer = ByteArray(65536)
                                var bytesWritten = 0L
                                var lastProgressBytes = 0L
                                var read: Int
                                while (input.read(buffer).also { read = it } != -1) {
                                    currentCoroutineContext().ensureActive()
                                    vm.writeUploadChunk(tabId, buffer.copyOf(read))
                                    bytesWritten += read
                                    if (
                                        bytesWritten - lastProgressBytes >= 262144 ||
                                            bytesWritten == fileSize
                                    ) {
                                        lastProgressBytes = bytesWritten
                                        vm.setUploadProgress(
                                            tabId,
                                            UploadProgress(
                                                fileName = fileName,
                                                bytesWritten = bytesWritten,
                                                totalBytes = fileSize,
                                                fileIndex = index,
                                                totalFiles = total,
                                            ),
                                        )
                                    }
                                }
                                vm.finishUpload(tabId)
                                uploadOpen = false
                            }
                            success++
                        } catch (e: CancellationException) {
                            if (uploadOpen && targetPath != null) {
                                withContext(NonCancellable) {
                                    runCatching { vm.abortUpload(tabId, targetPath) }
                                }
                            }
                            throw e
                        } catch (e: Exception) {
                            if (uploadOpen && targetPath != null) {
                                withContext(NonCancellable) {
                                    runCatching { vm.abortUpload(tabId, targetPath) }
                                }
                            }
                            failed++
                            lastError = e.message ?: e.javaClass.simpleName
                        } finally {
                            vm.setUploadProgress(tabId, null)
                        }
                    }
                    withContext(Dispatchers.Main) {
                        val msg =
                            when {
                                failed == 0 ->
                                    context.resources.getQuantityString(
                                        R.plurals.terminal_uploaded_files,
                                        success,
                                        success,
                                    )
                                lastError != null ->
                                    context.getString(
                                        R.string.terminal_uploaded_some_failed_reason,
                                        success,
                                        failed,
                                        lastError,
                                    )
                                else ->
                                    context.getString(
                                        R.string.terminal_uploaded_some_failed,
                                        success,
                                        failed,
                                    )
                            }
                        Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                    }
                } catch (e: CancellationException) {
                    vm.setUploadProgress(tabId, null)
                    withContext(NonCancellable) {
                        withContext(Dispatchers.Main) {
                            Toast.makeText(
                                    context,
                                    context.getString(R.string.terminal_transfer_cancelled),
                                    Toast.LENGTH_SHORT,
                                )
                                .show()
                        }
                    }
                    throw e
                }
            }
        transferJob = job
    }

    fun cancelTransfer() {
        transferJob?.cancel()
    }

    private fun runTransfer(
        tabId: String,
        block: suspend () -> Unit,
        successMessage: () -> String,
        failureMessage: (Throwable) -> String,
    ) {
        transferJob?.cancel()
        val job =
            scope.launch(Dispatchers.IO) {
                try {
                    block()
                    vm.setUploadProgress(tabId, null)
                    withContext(Dispatchers.Main) {
                        Toast.makeText(context, successMessage(), Toast.LENGTH_SHORT).show()
                    }
                } catch (e: CancellationException) {
                    vm.setUploadProgress(tabId, null)
                    withContext(NonCancellable) {
                        withContext(Dispatchers.Main) {
                            Toast.makeText(
                                    context,
                                    context.getString(R.string.terminal_transfer_cancelled),
                                    Toast.LENGTH_SHORT,
                                )
                                .show()
                        }
                    }
                    throw e
                } catch (e: Exception) {
                    vm.setUploadProgress(tabId, null)
                    withContext(Dispatchers.Main) {
                        Toast.makeText(context, failureMessage(e), Toast.LENGTH_LONG).show()
                    }
                } finally {
                    vm.setUploadProgress(tabId, null)
                }
            }
        transferJob = job
    }

    fun copyEntries(tabId: String, entries: List<FileBrowserEntry>, destinationDir: String) {
        if (entries.isEmpty()) return
        runTransfer(
            tabId = tabId,
            block = {
                vm.copyEntries(tabId, entries, destinationDir) { progress ->
                    vm.setUploadProgress(tabId, progress)
                }
            },
            successMessage = { context.getString(R.string.files_copied_count, entries.size) },
            failureMessage = { context.getString(R.string.files_copy_failed, it.message.orEmpty()) },
        )
    }

    fun moveEntries(tabId: String, entries: List<FileBrowserEntry>, destinationDir: String) {
        if (entries.isEmpty()) return
        runTransfer(
            tabId = tabId,
            block = {
                vm.moveEntries(tabId, entries, destinationDir) { progress ->
                    vm.setUploadProgress(tabId, progress)
                }
            },
            successMessage = { context.getString(R.string.files_moved_count, entries.size) },
            failureMessage = { context.getString(R.string.files_move_failed, it.message.orEmpty()) },
        )
    }

    fun deleteEntries(tabId: String, entries: List<FileBrowserEntry>) {
        pendingDelete = emptyList()
        if (entries.isEmpty()) return
        runTransfer(
            tabId = tabId,
            block = { vm.deleteEntries(tabId, entries) },
            successMessage = { context.getString(R.string.files_deleted_count, entries.size) },
            failureMessage = { context.getString(R.string.terminal_delete_failed, it.message.orEmpty()) },
        )
    }

    fun openFile(tabId: String, entry: FileBrowserEntry) {
        scope.launch(Dispatchers.IO) {
            runCatching {
                    val bytes = vm.readFile(tabId, entry, 32 * 1024 * 1024)
                    val safeName = entry.name.ifBlank { "remote_file" }
                    val outFile = File(context.cacheDir, safeName)
                    outFile.writeBytes(bytes)
                    val uri =
                        FileProvider.getUriForFile(
                            context,
                            "${context.packageName}.fileprovider",
                            outFile,
                        )
                    val ext =
                        safeName.substringAfterLast('.', "").lowercase()
                    val mime =
                        MimeTypeMap.getSingleton()
                            .getMimeTypeFromExtension(ext)
                            ?: "application/octet-stream"
                    val viewIntent =
                        Intent(Intent.ACTION_VIEW).apply {
                            setDataAndType(uri, mime)
                            addFlags(
                                Intent.FLAG_GRANT_READ_URI_PERMISSION
                            )
                        }
                    withContext(Dispatchers.Main) {
                        context.startActivity(
                            Intent.createChooser(
                                viewIntent,
                                context.getString(R.string.terminal_open_with),
                            )
                        )
                    }
                }
                .onFailure {
                    withContext(Dispatchers.Main) {
                        Toast.makeText(
                                context,
                                context.getString(
                                    R.string.terminal_open_failed,
                                    it.message.orEmpty(),
                                ),
                                Toast.LENGTH_LONG,
                            )
                            .show()
                    }
                }
        }
    }

    fun downloadFile(tabId: String, entry: FileBrowserEntry) {
        val fileName =
            if (entry.type == FileEntryType.Directory) "${entry.name}.zip" else entry.name
        pendingDownload = PendingDownload(tabId, entry)
        pendingDownloadName = fileName
        downloadLauncher?.invoke(fileName)
    }

    internal fun onDownloadDestination(uri: Uri?) {
        val pending = pendingDownload
        pendingDownload = null
        if (uri == null || pending == null) return
        val (tabId, entry) = pending
        transferJob?.cancel()
        val job =
            scope.launch(Dispatchers.IO) {
                try {
                    val totalBytes = entry.sizeBytes ?: 0L
                    vm.setUploadProgress(
                        tabId,
                        UploadProgress(
                            fileName = pendingDownloadName,
                            bytesWritten = 0,
                            totalBytes = totalBytes,
                            fileIndex = 0,
                            totalFiles = 1,
                        ),
                    )
                    val output =
                        context.contentResolver.openOutputStream(uri)
                            ?: error("Cannot open destination")
                    output.use { out ->
                        if (entry.type == FileEntryType.Directory) {
                            ZipOutputStream(out).use { zip ->
                                zip.putNextEntry(ZipEntry(entry.name + "/"))
                                zip.closeEntry()
                                var written = 0L
                                copyDirectoryToZip(
                                    tabId = tabId,
                                    directoryPath = entry.path,
                                    zipPrefix = entry.name,
                                    zip = zip,
                                    totalBytes = totalBytes,
                                    onBytes = { delta ->
                                        written += delta
                                        vm.setUploadProgress(
                                            tabId,
                                            UploadProgress(
                                                fileName = pendingDownloadName,
                                                bytesWritten = written,
                                                totalBytes = totalBytes,
                                                fileIndex = 0,
                                                totalFiles = 1,
                                            ),
                                        )
                                    },
                                )
                            }
                        } else {
                            var written = 0L
                            vm.openDownload(tabId, entry.path)
                            try {
                                while (true) {
                                    currentCoroutineContext().ensureActive()
                                    val chunk = vm.readDownloadChunk(tabId)
                                    if (chunk.isEmpty()) break
                                    out.write(chunk)
                                    written += chunk.size
                                    vm.setUploadProgress(
                                        tabId,
                                        UploadProgress(
                                            fileName = pendingDownloadName,
                                            bytesWritten = written,
                                            totalBytes = totalBytes,
                                            fileIndex = 0,
                                            totalFiles = 1,
                                        ),
                                    )
                                }
                            } finally {
                                withContext(NonCancellable) {
                                    runCatching { vm.closeDownload(tabId) }
                                }
                            }
                        }
                    }
                    vm.setUploadProgress(tabId, null)
                    withContext(Dispatchers.Main) {
                        Toast.makeText(
                                context,
                                context.getString(
                                    R.string.terminal_downloaded,
                                    pendingDownloadName,
                                ),
                                Toast.LENGTH_SHORT,
                            )
                            .show()
                    }
                } catch (e: CancellationException) {
                    vm.setUploadProgress(tabId, null)
                    runCatching { context.contentResolver.delete(uri, null, null) }
                    withContext(NonCancellable) {
                        withContext(Dispatchers.Main) {
                            Toast.makeText(
                                    context,
                                    context.getString(R.string.terminal_transfer_cancelled),
                                    Toast.LENGTH_SHORT,
                                )
                                .show()
                        }
                    }
                    throw e
                } catch (e: Exception) {
                    vm.setUploadProgress(tabId, null)
                    withContext(Dispatchers.Main) {
                        Toast.makeText(
                                context,
                                context.getString(
                                    R.string.terminal_download_failed,
                                    e.message.orEmpty(),
                                ),
                                Toast.LENGTH_LONG,
                            )
                            .show()
                    }
                } finally {
                    vm.setUploadProgress(tabId, null)
                }
            }
        transferJob = job
    }

    private suspend fun copyDirectoryToZip(
        tabId: String,
        directoryPath: String,
        zipPrefix: String,
        zip: ZipOutputStream,
        totalBytes: Long,
        onBytes: (Long) -> Unit,
    ) {
        val children = vm.listRemoteEntries(tabId, directoryPath)
        for (child in children) {
            currentCoroutineContext().ensureActive()
            val entryName = "$zipPrefix/${child.name}"
            if (child.type == FileEntryType.Directory) {
                zip.putNextEntry(ZipEntry("$entryName/"))
                zip.closeEntry()
                copyDirectoryToZip(tabId, child.path, entryName, zip, totalBytes, onBytes)
            } else {
                zip.putNextEntry(ZipEntry(entryName))
                vm.openDownload(tabId, child.path)
                try {
                    while (true) {
                        currentCoroutineContext().ensureActive()
                        val chunk = vm.readDownloadChunk(tabId)
                        if (chunk.isEmpty()) break
                        zip.write(chunk)
                        onBytes(chunk.size.toLong())
                    }
                } finally {
                    withContext(NonCancellable) {
                        runCatching { vm.closeDownload(tabId) }
                    }
                }
                zip.closeEntry()
            }
        }
    }

    fun requestDelete(entry: FileBrowserEntry) {
        pendingDelete = listOf(entry)
    }

    fun requestDelete(entries: List<FileBrowserEntry>) {
        pendingDelete = entries
    }

    fun dismissDelete() {
        pendingDelete = emptyList()
    }

    fun deleteFile(tabId: String, entry: FileBrowserEntry) {
        deleteEntries(tabId, listOf(entry))
    }

    fun requestRename(entry: FileBrowserEntry) {
        pendingRename = entry
    }

    fun dismissRename() {
        pendingRename = null
    }

    fun renameFile(tabId: String, entry: FileBrowserEntry, newName: String) {
        pendingRename = null
        scope.launch(Dispatchers.IO) {
            runCatching { vm.renameFile(tabId, entry, newName) }
                .onSuccess {
                    withContext(Dispatchers.Main) {
                        Toast.makeText(
                                context,
                                context.getString(R.string.files_renamed, newName),
                                Toast.LENGTH_SHORT,
                            )
                            .show()
                    }
                }
                .onFailure {
                    withContext(Dispatchers.Main) {
                        Toast.makeText(
                                context,
                                context.getString(R.string.files_rename_failed, it.message.orEmpty()),
                                Toast.LENGTH_LONG,
                            )
                            .show()
                    }
                }
        }
    }

    fun requestNewFolder() {
        pendingNewFolder = true
    }

    fun dismissNewFolder() {
        pendingNewFolder = false
    }

    fun requestNewFile() {
        pendingNewFile = true
    }

    fun dismissNewFile() {
        pendingNewFile = false
    }

    fun createFile(tabId: String, name: String) {
        pendingNewFile = false
        scope.launch(Dispatchers.IO) {
            runCatching { vm.createFile(tabId, name) }
                .onSuccess {
                    withContext(Dispatchers.Main) {
                        Toast.makeText(
                                context,
                                context.getString(R.string.files_new_file_created, name),
                                Toast.LENGTH_SHORT,
                            )
                            .show()
                    }
                }
                .onFailure {
                    withContext(Dispatchers.Main) {
                        Toast.makeText(
                                context,
                                context.getString(R.string.files_new_file_failed, it.message.orEmpty()),
                                Toast.LENGTH_LONG,
                            )
                            .show()
                    }
                }
        }
    }

    fun createFolder(tabId: String, name: String) {
        pendingNewFolder = false
        scope.launch(Dispatchers.IO) {
            runCatching { vm.createFolder(tabId, name) }
                .onSuccess {
                    withContext(Dispatchers.Main) {
                        Toast.makeText(
                                context,
                                context.getString(R.string.files_new_folder_created, name),
                                Toast.LENGTH_SHORT,
                            )
                            .show()
                    }
                }
                .onFailure {
                    withContext(Dispatchers.Main) {
                        Toast.makeText(
                                context,
                                context.getString(R.string.files_new_folder_failed, it.message.orEmpty()),
                                Toast.LENGTH_LONG,
                            )
                            .show()
                    }
                }
        }
    }

    fun requestEdit(tabId: String, entry: FileBrowserEntry) {
        if (entry.sizeBytes != null && entry.sizeBytes > MAX_EDIT_BYTES) {
            Toast.makeText(context, context.getString(R.string.files_edit_too_large), Toast.LENGTH_SHORT).show()
            return
        }
        scope.launch(Dispatchers.IO) {
            runCatching { vm.readFile(tabId, entry, MAX_EDIT_BYTES) }
                .onSuccess { bytes ->
                    if (bytes.any { it == 0.toByte() }) {
                        withContext(Dispatchers.Main) {
                            Toast.makeText(
                                    context,
                                    context.getString(R.string.files_edit_binary),
                                    Toast.LENGTH_SHORT,
                                )
                                .show()
                        }
                    } else {
                        withContext(Dispatchers.Main) {
                            pendingEdit = PendingFileEdit(entry, String(bytes, Charsets.UTF_8))
                        }
                    }
                }
                .onFailure {
                    withContext(Dispatchers.Main) {
                        Toast.makeText(
                                context,
                                context.getString(R.string.terminal_open_failed, it.message.orEmpty()),
                                Toast.LENGTH_LONG,
                            )
                            .show()
                    }
                }
        }
    }

    fun dismissEdit() {
        pendingEdit = null
    }

    fun requestChmod(entry: FileBrowserEntry) {
        pendingChmod = entry
    }

    fun dismissChmod() {
        pendingChmod = null
    }

    fun chmodFile(tabId: String, entry: FileBrowserEntry, mode: Int) {
        pendingChmod = null
        scope.launch(Dispatchers.IO) {
            runCatching { vm.chmodFile(tabId, entry, mode) }
                .onSuccess {
                    withContext(Dispatchers.Main) {
                        Toast.makeText(
                                context,
                                context.getString(R.string.files_permissions_saved, entry.name),
                                Toast.LENGTH_SHORT,
                            )
                            .show()
                    }
                }
                .onFailure {
                    withContext(Dispatchers.Main) {
                        Toast.makeText(
                                context,
                                context.getString(R.string.files_permissions_failed, it.message.orEmpty()),
                                Toast.LENGTH_LONG,
                            )
                            .show()
                    }
                }
        }
    }

    fun saveEditedFile(tabId: String, entry: FileBrowserEntry, content: String) {
        pendingEdit = null
        scope.launch(Dispatchers.IO) {
            runCatching { vm.writeRemoteFile(tabId, entry.path, content.toByteArray(Charsets.UTF_8)) }
                .onSuccess {
                    withContext(Dispatchers.Main) {
                        Toast.makeText(
                                context,
                                context.getString(R.string.files_saved, entry.name),
                                Toast.LENGTH_SHORT,
                            )
                            .show()
                    }
                }
                .onFailure {
                    withContext(Dispatchers.Main) {
                        Toast.makeText(
                                context,
                                context.getString(R.string.files_save_failed, it.message.orEmpty()),
                                Toast.LENGTH_LONG,
                            )
                            .show()
                    }
                }
        }
    }

    companion object {
        private const val MAX_EDIT_BYTES = 1024 * 1024
    }
}

data class PendingFileEdit(val entry: FileBrowserEntry, val content: String)

private data class PendingDownload(val tabId: String, val entry: FileBrowserEntry)

@Composable
internal fun rememberTerminalFileTransfers(vm: TerminalViewModel): TerminalFileTransfers {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val transfers = remember(vm, context, scope) {
        TerminalFileTransfers(context, vm, scope)
    }
    val importFileLauncher =
        rememberLauncherForActivityResult(
            contract = ActivityResultContracts.GetMultipleContents()
        ) { uris: List<Uri> ->
            transfers.onImportResult(uris)
        }
    val downloadLauncher =
        rememberLauncherForActivityResult(
            contract =
                ActivityResultContracts.CreateDocument("application/octet-stream")
        ) { uri: Uri? ->
            transfers.onDownloadDestination(uri)
        }
    transfers.attachLaunchers(
        onImport = { importFileLauncher.launch("*/*") },
        onDownload = { name -> downloadLauncher.launch(name) },
    )
    return transfers
}

@Composable
internal fun TerminalFilesPane(
    vm: TerminalViewModel,
    state: FileBrowserUiState,
    transfers: TerminalFileTransfers,
    activeTabId: String?,
    clipboard: ClipboardManager?,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val typography = DuduTypography.current
    FileBrowserScreen(
        state = state,
        onGoUp = vm::goUpDirectory,
        onRefresh = vm::refreshFileBrowser,
        onSelectSort = vm::selectFileSort,
        onOpenPath = vm::openPath,
        onBackToTerminal = {
            vm.selectConnectionTab(ConnectionTab.Terminal)
        },
        onCopyPath = { path ->
            clipboard?.setPrimaryClip(
                ClipData.newPlainText(
                    context.getString(R.string.terminal_clipboard_path_label),
                    path,
                )
            )
            ClipboardHistoryRepository.getInstance(context).record(path)
            Toast.makeText(
                    context,
                    context.getString(R.string.terminal_copied_path),
                    Toast.LENGTH_SHORT,
                )
                .show()
        },
        onImportFile = { transfers.importFiles() },
        onOpenFile = { entry ->
            val tabId = activeTabId ?: return@FileBrowserScreen
            transfers.openFile(tabId, entry)
        },
        onDeleteFile = { entry -> transfers.requestDelete(entry) },
        onDeleteEntries = { entries -> transfers.requestDelete(entries) },
        onCopyEntries = { entries, destination ->
            val tabId = activeTabId ?: return@FileBrowserScreen
            transfers.copyEntries(tabId, entries, destination)
        },
        onMoveEntries = { entries, destination ->
            val tabId = activeTabId ?: return@FileBrowserScreen
            transfers.moveEntries(tabId, entries, destination)
        },
        onDownloadFile = { entry ->
            val tabId = activeTabId ?: return@FileBrowserScreen
            transfers.downloadFile(tabId, entry)
        },
        onRenameFile = { entry -> transfers.requestRename(entry) },
        onEditFile = { entry ->
            val tabId = activeTabId ?: return@FileBrowserScreen
            transfers.requestEdit(tabId, entry)
        },
        onNewFolder = { transfers.requestNewFolder() },
        onNewFile = { transfers.requestNewFile() },
        onChmodFile = { entry -> transfers.requestChmod(entry) },
        modifier = modifier,
    )
    transfers.pendingDeleteEntries.let { entries ->
        if (entries.isNotEmpty()) {
            DuduDialog(
                title =
                    if (entries.size == 1) {
                        stringResource(R.string.terminal_delete_file_title, entries.first().name)
                    } else {
                        stringResource(R.string.files_delete_selected_title, entries.size)
                    },
                confirmLabel = stringResource(R.string.dialog_confirm_delete),
                dismissLabel = stringResource(R.string.dialog_dismiss),
                onConfirm = {
                    val tabId = activeTabId
                    if (tabId == null) {
                        transfers.dismissDelete()
                        return@DuduDialog
                    }
                    transfers.deleteEntries(tabId, entries)
                },
                onDismiss = { transfers.dismissDelete() },
            ) {
                DuduText(
                    stringResource(R.string.terminal_delete_warning),
                    style = typography.body,
                )
            }
        }
    }
    transfers.pendingRenameEntry?.let { entry ->
        FileNameDialog(
            title = stringResource(R.string.files_rename_title, entry.name),
            label = stringResource(R.string.field_name),
            initialName = entry.name,
            confirmLabel = stringResource(R.string.action_rename),
            onConfirm = { newName ->
                val tabId = activeTabId
                if (tabId == null) {
                    transfers.dismissRename()
                } else if (newName != entry.name) {
                    transfers.renameFile(tabId, entry, newName)
                } else {
                    transfers.dismissRename()
                }
            },
            onDismiss = transfers::dismissRename,
        )
    }
    if (transfers.isNewFilePending) {
        FileNameDialog(
            title = stringResource(R.string.files_new_file_title),
            label = stringResource(R.string.files_file_name_label),
            initialName = "",
            confirmLabel = stringResource(R.string.action_add),
            onConfirm = { name ->
                val tabId = activeTabId
                if (tabId == null) {
                    transfers.dismissNewFile()
                } else {
                    transfers.createFile(tabId, name)
                }
            },
            onDismiss = transfers::dismissNewFile,
        )
    }
    if (transfers.isNewFolderPending) {
        FileNameDialog(
            title = stringResource(R.string.files_new_folder_title),
            label = stringResource(R.string.files_folder_name_label),
            initialName = "",
            confirmLabel = stringResource(R.string.files_new_folder),
            onConfirm = { name ->
                val tabId = activeTabId
                if (tabId == null) {
                    transfers.dismissNewFolder()
                } else {
                    transfers.createFolder(tabId, name)
                }
            },
            onDismiss = transfers::dismissNewFolder,
        )
    }
    transfers.pendingFileEdit?.let { edit ->
        FileEditDialog(
            edit = edit,
            onConfirm = { content ->
                val tabId = activeTabId
                if (tabId == null) {
                    transfers.dismissEdit()
                } else {
                    transfers.saveEditedFile(tabId, edit.entry, content)
                }
            },
            onDismiss = transfers::dismissEdit,
        )
    }
    transfers.pendingChmodEntry?.let { entry ->
        ChmodDialog(
            entry = entry,
            onConfirm = { mode ->
                val tabId = activeTabId
                if (tabId == null) {
                    transfers.dismissChmod()
                } else {
                    transfers.chmodFile(tabId, entry, mode)
                }
            },
            onDismiss = transfers::dismissChmod,
        )
    }
}

@Composable
private fun ChmodDialog(
    entry: FileBrowserEntry,
    onConfirm: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = DuduColors.current
    val typography = DuduTypography.current
    val initial =
        entry.permissions?.let { "%03o".format(it and 0x1FF) } ?: "644"
    var modeText by remember(entry.path) { mutableStateOf(initial) }
    var showError by remember { mutableStateOf(false) }
    val parsed = modeText.trim().takeIf { it.matches(Regex("[0-7]{3}")) }?.toIntOrNull(8)
    DuduDialog(
        title = stringResource(R.string.files_permissions_title, entry.name),
        confirmLabel = stringResource(R.string.action_save),
        onConfirm = {
            if (parsed != null) onConfirm(parsed) else showError = true
        },
        onDismiss = onDismiss,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("600", "644", "755").forEach { preset ->
                    DuduButton(
                        onClick = {
                            modeText = preset
                            showError = false
                        },
                        variant = if (modeText.trim() == preset) DuduButtonVariant.Filled else DuduButtonVariant.Outlined,
                        bracketed = true,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 5.dp),
                    ) {
                        DuduText(
                            preset,
                            style = typography.labelSmall,
                            color = if (modeText.trim() == preset) colors.onAccent else colors.accent,
                        )
                    }
                }
            }
            DuduTextField(
                value = modeText,
                onValueChange = {
                    modeText = it.filter(Char::isDigit).take(3)
                    showError = false
                },
                label = stringResource(R.string.files_permissions_label),
                singleLine = true,
                autoFocus = false,
            )
            if (showError) {
                DuduText(
                    stringResource(R.string.files_permissions_invalid),
                    style = typography.bodySmall,
                    color = colors.error,
                )
            } else {
                DuduText(
                    stringResource(R.string.files_permissions_hint),
                    style = typography.bodySmall,
                    color = colors.textMuted,
                )
            }
        }
    }
}

@Composable
private fun FileNameDialog(
    title: String,
    label: String,
    initialName: String,
    confirmLabel: String,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = DuduColors.current
    val typography = DuduTypography.current
    var name by remember(initialName) { mutableStateOf(initialName) }
    var showError by remember { mutableStateOf(false) }
    val valid = name.isNotBlank() && !name.contains('/') && name != "." && name != ".."
    DuduDialog(
        title = title,
        confirmLabel = confirmLabel,
        onConfirm = {
            if (valid) onConfirm(name.trim()) else showError = true
        },
        onDismiss = onDismiss,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            DuduTextField(
                value = name,
                onValueChange = {
                    name = it
                    showError = false
                },
                label = label,
                singleLine = true,
                autoFocus = true,
            )
            if (showError) {
                DuduText(
                    stringResource(R.string.files_invalid_name),
                    style = typography.bodySmall,
                    color = colors.error,
                )
            }
        }
    }
}

@Composable
private fun FileEditDialog(
    edit: PendingFileEdit,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val typography = DuduTypography.current
    val colors = DuduColors.current
    var content by remember(edit.entry.path) { mutableStateOf(edit.content) }
    DuduDialog(
        title = stringResource(R.string.files_edit_title, edit.entry.name),
        confirmLabel = stringResource(R.string.action_save),
        onConfirm = { onConfirm(content) },
        onDismiss = onDismiss,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            DuduTextField(
                value = content,
                onValueChange = { content = it },
                label = "",
                placeholder = "",
                singleLine = false,
                showLabel = false,
                autoFocus = false,
                modifier = Modifier.fillMaxWidth().heightIn(max = 360.dp),
            )
            DuduText(
                stringResource(R.string.files_edit_hint, formatFileSize(content.toByteArray(Charsets.UTF_8).size.toLong())),
                style = typography.bodySmall,
                color = colors.textMuted,
            )
        }
    }
}

@Composable
internal fun UploadProgressDialog(
    progress: UploadProgress,
    onCancel: (() -> Unit)? = null,
) {
    val colors = DuduColors.current
    val typography = DuduTypography.current
    val barWidthDp = 240.dp
    val barHeightDp = 12.dp
    val filledWidth =
        if (progress.totalBytes > 0) {
            barWidthDp * progress.percent.coerceAtMost(100) / 100f
        } else {
            barWidthDp * 0.15f
        }

    Box(
        modifier =
            Modifier.fillMaxSize().background(colors.background.copy(alpha = 0.7f)).clickable(
                enabled = false
            ) {},
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier =
                Modifier
                    .clip(DuduShapes.dialog)
                    .background(colors.surfaceVariant)
                    .border(1.dp, colors.border, DuduShapes.dialog)
                    .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            DuduText(
                "\u2500\u2500\u25B2\u2500\u2500",
                style = typography.title,
                color = colors.accent,
            )

            DuduText(text = progress.fileName, style = typography.body, color = colors.textPrimary)

            if (progress.totalFiles > 1) {
                DuduText(
                    text =
                        stringResource(
                            R.string.terminal_file_progress,
                            progress.fileIndex + 1,
                            progress.totalFiles,
                        ),
                    style = typography.labelSmall,
                    color = colors.textMuted,
                )
            }

            Box(
                modifier =
                    Modifier.width(barWidthDp)
                        .height(barHeightDp)
                        .background(colors.surface)
                        .border(1.dp, colors.border),
                contentAlignment = Alignment.CenterStart,
            ) {
                Box(
                    modifier = Modifier.width(filledWidth).fillMaxHeight().background(colors.accent)
                )
            }

            DuduText(
                text =
                    if (progress.totalBytes > 0) {
                        val written = formatFileSize(progress.bytesWritten)
                        val total = formatFileSize(progress.totalBytes)
                        "$written / $total  ${progress.percent}%"
                    } else {
                        formatFileSize(progress.bytesWritten)
                    },
                style = typography.labelSmall,
                color = colors.textMuted,
            )
            if (onCancel != null) {
                DuduButton(
                    onClick = onCancel,
                    variant = DuduButtonVariant.Outlined,
                    bracketed = true,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                ) {
                    DuduText(
                        stringResource(R.string.terminal_cancel_transfer),
                        style = typography.labelSmall,
                        color = colors.error,
                    )
                }
            }
        }
    }
}
