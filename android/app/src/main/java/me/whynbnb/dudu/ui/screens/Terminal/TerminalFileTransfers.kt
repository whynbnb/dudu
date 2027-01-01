package me.whynbnb.dudu.ui.screens.Terminal

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.DocumentsContract
import android.provider.OpenableColumns
import android.webkit.MimeTypeMap
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import me.whynbnb.dudu.R
import me.whynbnb.dudu.data.repository.ClipboardHistoryRepository
import me.whynbnb.dudu.service.clipboard.ClipboardAutoClear
import me.whynbnb.dudu.ui.components.DuduButton
import me.whynbnb.dudu.ui.components.DuduButtonVariant
import me.whynbnb.dudu.ui.components.DuduDialog
import me.whynbnb.dudu.ui.components.DuduText
import me.whynbnb.dudu.ui.components.DuduTextField
import me.whynbnb.dudu.ui.screens.Files.ConnectionTab
import me.whynbnb.dudu.ui.screens.Files.FileBrowserEntry
import me.whynbnb.dudu.ui.screens.Files.FileEntryType
import me.whynbnb.dudu.ui.screens.Files.FilePreviewClassifier
import me.whynbnb.dudu.ui.screens.Files.FilePreviewKind
import me.whynbnb.dudu.ui.screens.Files.FileBrowserScreen
import me.whynbnb.dudu.ui.screens.Files.FileBrowserUiState
import me.whynbnb.dudu.ui.screens.Files.UploadProgress
import me.whynbnb.dudu.ui.screens.Files.formatFileSize
import me.whynbnb.dudu.ui.theme.DuduColors
import me.whynbnb.dudu.ui.theme.DuduShapes
import me.whynbnb.dudu.ui.theme.DuduTypography
import java.io.File
import java.io.InputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal const val SFTP_PARTIAL_SUFFIX = ".dudu-part"

enum class TransferDirection {
    Upload,
    Download,
    Copy,
    Move,
    Delete,
}

enum class TransferStatus {
    Queued,
    Running,
    Completed,
    Failed,
    Cancelled,
}

data class TransferItem(
    val id: Long,
    val direction: TransferDirection,
    val title: String,
    val status: TransferStatus = TransferStatus.Queued,
    val bytesDone: Long = 0L,
    val bytesTotal: Long = 0L,
    val currentFile: String? = null,
    val message: String? = null,
    val canRetry: Boolean = false,
) {
    val percent: Int
        get() =
            if (bytesTotal > 0) ((bytesDone * 100) / bytesTotal).toInt().coerceIn(0, 100) else 0
}

internal enum class UploadConflictResolution {
    Replace,
    KeepBoth,
    Skip,
}

internal data class LocalUploadTree(
    val name: String,
    val isDirectory: Boolean,
    val uri: Uri? = null,
    val sizeBytes: Long = 0L,
    val children: List<LocalUploadTree> = emptyList(),
)

internal data class PendingUploadPlan(
    val tabId: String,
    val targetDir: String,
    val files: List<LocalUploadTree>,
    val folder: LocalUploadTree?,
    val existingEntries: Map<String, FileBrowserEntry>,
    val conflictingNames: List<String>,
)

private class DownloadResumeState(var offset: Long = 0L)

private class TransferTask(
    val id: Long,
    val direction: TransferDirection,
    val title: String,
    val totalBytes: Long,
    val canRetry: Boolean,
    val successToast: (() -> String)?,
    val failureToast: ((Throwable) -> String)?,
    val silentSummary: Boolean,
    val run: suspend (TransferReporter) -> Unit,
)

private class TransferReporter(val id: Long, private val updateFn: (Long, (TransferItem) -> TransferItem) -> Unit) {
    fun update(block: (TransferItem) -> TransferItem) {
        updateFn(id, block)
    }

    fun progress(bytesDone: Long, totalBytes: Long, currentFile: String? = null) {
        update {
            it.copy(
                bytesDone = bytesDone,
                bytesTotal = totalBytes,
                currentFile = currentFile ?: it.currentFile,
            )
        }
    }
}

@Stable
internal class TerminalFileTransfers(
    private val context: Context,
    private val vm: TerminalViewModel,
    private val scope: CoroutineScope,
) {
    private var pendingDownload by mutableStateOf<PendingDownload?>(null)
    private var pendingDownloadName by mutableStateOf("download.bin")
    private var pendingDelete by mutableStateOf<List<FileBrowserEntry>>(emptyList())
    private var pendingRename by mutableStateOf<FileBrowserEntry?>(null)
    private var pendingNewFolder by mutableStateOf(false)
    private var pendingNewFile by mutableStateOf(false)
    private var pendingEdit by mutableStateOf<PendingFileEdit?>(null)
    private var pendingPreview by mutableStateOf<PendingFilePreview?>(null)
    private var pendingChmod by mutableStateOf<FileBrowserEntry?>(null)
    private var uploadConflictState by mutableStateOf<PendingUploadPlan?>(null)
    private var importLauncher: (() -> Unit)? = null
    private var folderImportLauncher: (() -> Unit)? = null
    private var downloadLauncher: ((String) -> Unit)? = null

    private val _transfers = MutableStateFlow<List<TransferItem>>(emptyList())
    val transfers: StateFlow<List<TransferItem>> = _transfers.asStateFlow()

    private val queueLock = Any()
    private val pendingTasks = ArrayDeque<TransferTask>()
    private var workerActive = false
    private var activeJob: Job? = null
    private var activeTaskId: Long? = null
    private val retryTasks = mutableMapOf<Long, TransferTask>()
    private var nextTransferId = 1L
    private var drainSilentSuccess = 0
    private var drainSilentFailure = 0
    private var drainLastError: String? = null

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

    val pendingFilePreview: PendingFilePreview?
        get() = pendingPreview

    val pendingChmodEntry: FileBrowserEntry?
        get() = pendingChmod

    val pendingUploadConflict: PendingUploadPlan?
        get() = uploadConflictState

    internal fun attachLaunchers(
        onImport: () -> Unit,
        onImportFolder: () -> Unit,
        onDownload: (String) -> Unit,
    ) {
        importLauncher = onImport
        folderImportLauncher = onImportFolder
        downloadLauncher = onDownload
    }

    fun importFiles() {
        importLauncher?.invoke()
    }

    fun importFolder() {
        folderImportLauncher?.invoke()
    }

    private fun updateItem(id: Long, block: (TransferItem) -> TransferItem) {
        _transfers.update { list ->
            list.map { item -> if (item.id == id) block(item) else item }
        }
    }

    private fun enqueue(
        direction: TransferDirection,
        title: String,
        totalBytes: Long = 0L,
        canRetry: Boolean,
        successToast: (() -> String)? = null,
        failureToast: ((Throwable) -> String)? = null,
        silentSummary: Boolean = false,
        run: suspend (TransferReporter) -> Unit,
    ): Long {
        val id = nextTransferId++
        val task =
            TransferTask(
                id = id,
                direction = direction,
                title = title,
                totalBytes = totalBytes,
                canRetry = canRetry,
                successToast = successToast,
                failureToast = failureToast,
                silentSummary = silentSummary,
                run = run,
            )
        retryTasks[id] = task
        _transfers.update { list ->
            list +
                TransferItem(
                    id = id,
                    direction = direction,
                    title = title,
                    status = TransferStatus.Queued,
                    bytesTotal = totalBytes.coerceAtLeast(0L),
                    canRetry = canRetry,
                )
        }
        var launchWorker = false
        synchronized(queueLock) {
            pendingTasks.addLast(task)
            if (!workerActive) {
                workerActive = true
                launchWorker = true
            }
        }
        if (launchWorker) {
            scope.launch(Dispatchers.IO) { processQueue() }
        }
        return id
    }

    private suspend fun processQueue() {
        while (true) {
            val task =
                synchronized(queueLock) {
                    val next = pendingTasks.removeFirstOrNull()
                    if (next == null) {
                        workerActive = false
                    }
                    next
                } ?: break
            runTask(task)
        }
        val (success, failed, lastError) =
            synchronized(queueLock) {
                val snapshot = Triple(drainSilentSuccess, drainSilentFailure, drainLastError)
                drainSilentSuccess = 0
                drainSilentFailure = 0
                drainLastError = null
                snapshot
            }
        withContext(Dispatchers.Main) {
            if (success + failed > 0) {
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
        }
    }

    private suspend fun runTask(task: TransferTask) {
        updateItem(task.id) {
            it.copy(status = TransferStatus.Running, message = null, currentFile = null)
        }
        val reporter = TransferReporter(task.id) { id, block -> updateItem(id, block) }
        val outcomeDeferred = CompletableDeferred<Throwable?>()
        val job =
            scope.launch(Dispatchers.IO) {
                try {
                    task.run(reporter)
                    outcomeDeferred.complete(null)
                } catch (err: CancellationException) {
                    outcomeDeferred.complete(err)
                } catch (err: Throwable) {
                    outcomeDeferred.complete(err)
                }
            }
        activeJob = job
        activeTaskId = task.id
        val outcome = outcomeDeferred.await()
        activeJob = null
        activeTaskId = null
        when (outcome) {
            null -> {
                updateItem(task.id) { it.copy(status = TransferStatus.Completed, message = null) }
                if (task.successToast != null) {
                    val message = task.successToast()
                    withContext(Dispatchers.Main) {
                        Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
                    }
                } else if (task.silentSummary) {
                    synchronized(queueLock) { drainSilentSuccess++ }
                }
            }
            is CancellationException -> {
                updateItem(task.id) {
                    it.copy(
                        status = TransferStatus.Cancelled,
                        message = null,
                        canRetry =
                            if (task.direction == TransferDirection.Download) false
                            else task.canRetry,
                    )
                }
            }
            else -> {
                val message =
                    outcome.message?.takeIf { it.isNotBlank() }
                        ?: outcome.javaClass.simpleName
                updateItem(task.id) {
                    it.copy(status = TransferStatus.Failed, message = message, canRetry = task.canRetry)
                }
                if (task.silentSummary) {
                    synchronized(queueLock) {
                        drainSilentFailure++
                        drainLastError = message
                    }
                } else {
                    val text =
                        task.failureToast?.invoke(outcome)
                            ?: context.getString(
                                R.string.transfer_failed_toast,
                                task.title,
                                message,
                            )
                    withContext(Dispatchers.Main) {
                        Toast.makeText(context, text, Toast.LENGTH_LONG).show()
                    }
                }
            }
        }
    }

    fun cancelTransfer(id: Long) {
        if (activeTaskId == id) {
            activeJob?.cancel()
        } else {
            val removed = synchronized(queueLock) { pendingTasks.removeAll { it.id == id } }
            if (removed) {
                updateItem(id) { it.copy(status = TransferStatus.Cancelled, message = null) }
            }
        }
    }

    fun cancelTransfer() {
        activeTaskId?.let { cancelTransfer(it) }
    }

    fun retryTransfer(id: Long) {
        val task = retryTasks[id] ?: return
        val item = _transfers.value.firstOrNull { it.id == id } ?: return
        if (!item.canRetry) return
        if (item.status != TransferStatus.Failed && item.status != TransferStatus.Cancelled) return
        updateItem(id) {
            it.copy(
                status = TransferStatus.Queued,
                bytesDone = 0L,
                currentFile = null,
                message = null,
            )
        }
        var launchWorker = false
        synchronized(queueLock) {
            pendingTasks.addLast(task)
            if (!workerActive) {
                workerActive = true
                launchWorker = true
            }
        }
        if (launchWorker) {
            scope.launch(Dispatchers.IO) { processQueue() }
        }
    }

    fun clearFinishedTransfers() {
        val removeIds =
            _transfers.value
                .filter {
                    it.status == TransferStatus.Completed ||
                        it.status == TransferStatus.Failed ||
                        it.status == TransferStatus.Cancelled
                }
                .map { it.id }
                .toSet()
        if (removeIds.isEmpty()) return
        removeIds.forEach { retryTasks.remove(it) }
        _transfers.update { list -> list.filterNot { it.id in removeIds } }
    }

    internal fun onImportResult(uris: List<Uri>) {
        if (uris.isEmpty()) return
        val tabId = vm.activeTabId.value ?: return
        val targetDir = vm.currentDirectory(tabId)
        scope.launch {
            val files =
                withContext(Dispatchers.IO) {
                    uris.mapIndexedNotNull { index, uri ->
                        val info = runCatching { queryDocumentInfo(uri) }.getOrNull()
                        val name =
                            info?.first?.takeIf { it.isNotBlank() }
                                ?: uri.lastPathSegment?.substringAfterLast('/')
                                ?: "uploaded_${index}"
                        LocalUploadTree(
                            name = name,
                            isDirectory = false,
                            uri = uri,
                            sizeBytes = info?.second ?: 0L,
                        )
                    }
                }
            if (files.isEmpty()) return@launch
            val existingEntries =
                withContext(Dispatchers.IO) {
                    runCatching { vm.listRemoteEntries(tabId, targetDir) }
                        .getOrNull()
                        .orEmpty()
                        .filter { !it.name.endsWith(SFTP_PARTIAL_SUFFIX) }
                        .associateBy { it.name }
                }
            val conflicting = files.map { it.name }.filter { it in existingEntries }
            val plan =
                PendingUploadPlan(
                    tabId = tabId,
                    targetDir = targetDir,
                    files = files,
                    folder = null,
                    existingEntries = existingEntries,
                    conflictingNames = conflicting,
                )
            withContext(Dispatchers.Main) {
                if (conflicting.isEmpty()) {
                    startUploadPlan(plan, UploadConflictResolution.Replace)
                } else {
                    uploadConflictState = plan
                }
            }
        }
    }

    internal fun onImportFolderResult(uri: Uri?) {
        if (uri == null) return
        val tabId = vm.activeTabId.value ?: return
        val targetDir = vm.currentDirectory(tabId)
        runCatching {
            context.contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION,
            )
        }
        scope.launch {
            try {
                val folder =
                    withContext(Dispatchers.IO) {
                        val rootId = DocumentsContract.getTreeDocumentId(uri)
                        val rootName =
                            queryTreeRootName(uri)
                                ?: uri.lastPathSegment?.substringAfterLast('/')
                                ?: context.getString(R.string.files_default_upload_folder)
                        LocalUploadTree(
                            name = rootName,
                            isDirectory = true,
                            children = readTreeChildren(uri, rootId),
                        )
                    }
                val existingEntries =
                    withContext(Dispatchers.IO) {
                        runCatching { vm.listRemoteEntries(tabId, targetDir) }
                            .getOrNull()
                            .orEmpty()
                            .filter { !it.name.endsWith(SFTP_PARTIAL_SUFFIX) }
                            .associateBy { it.name }
                    }
                val conflicting =
                    if (folder.name in existingEntries) listOf(folder.name) else emptyList()
                val plan =
                    PendingUploadPlan(
                        tabId = tabId,
                        targetDir = targetDir,
                        files = emptyList(),
                        folder = folder,
                        existingEntries = existingEntries,
                        conflictingNames = conflicting,
                    )
                withContext(Dispatchers.Main) {
                    if (conflicting.isEmpty()) {
                        startUploadPlan(plan, UploadConflictResolution.Replace)
                    } else {
                        uploadConflictState = plan
                    }
                }
            } catch (err: CancellationException) {
                throw err
            } catch (err: Throwable) {
                withContext(Dispatchers.Main) {
                    Toast.makeText(
                            context,
                            context.getString(
                                R.string.files_upload_read_failed,
                                err.message.orEmpty(),
                            ),
                            Toast.LENGTH_LONG,
                        )
                        .show()
                }
            }
        }
    }

    fun resolveUploadConflict(resolution: UploadConflictResolution) {
        val plan = uploadConflictState ?: return
        uploadConflictState = null
        startUploadPlan(plan, resolution)
    }

    fun cancelPendingUpload() {
        uploadConflictState = null
    }

    private fun startUploadPlan(plan: PendingUploadPlan, resolution: UploadConflictResolution) {
        val folder = plan.folder
        if (folder != null) {
            startFolderUpload(plan, folder, resolution)
            return
        }
        val used = mutableSetOf<String>()
        plan.files.forEach { file ->
            val exists = file.name in plan.existingEntries || file.name in used
            val finalName =
                when (resolution) {
                    UploadConflictResolution.Replace ->
                        if (file.name in used) uniqueRemoteName(file.name, used, false) else file.name
                    UploadConflictResolution.KeepBoth ->
                        if (exists) {
                            uniqueRemoteName(
                                file.name,
                                plan.existingEntries.keys + used,
                                false,
                            )
                        } else {
                            file.name
                        }
                    UploadConflictResolution.Skip -> if (exists) null else file.name
                }
            if (finalName != null) {
                used.add(finalName)
                enqueueFileUpload(plan.tabId, plan.targetDir, finalName, file, true)
            }
        }
    }

    private fun startFolderUpload(
        plan: PendingUploadPlan,
        folder: LocalUploadTree,
        resolution: UploadConflictResolution,
    ) {
        val existingRoot = plan.existingEntries[folder.name]
        val exists = existingRoot != null
        if (resolution == UploadConflictResolution.Skip && exists) return
        val rootName =
            if (resolution == UploadConflictResolution.KeepBoth && exists) {
                uniqueRemoteName(folder.name, plan.existingEntries.keys, true)
            } else {
                folder.name
            }
        val rootPath = remotePath(plan.targetDir, rootName)
        val totalBytes = sumFileSizes(folder)
        val completedFiles = mutableSetOf<String>()
        val completedSizes = mutableMapOf<String, Long>()
        enqueue(
            direction = TransferDirection.Upload,
            title = rootName,
            totalBytes = totalBytes,
            canRetry = true,
            successToast = { context.getString(R.string.files_folder_uploaded, rootName) },
            failureToast = null,
            silentSummary = false,
        ) { reporter ->
            try {
                if (
                    resolution == UploadConflictResolution.Replace &&
                        existingRoot != null &&
                        existingRoot.type != FileEntryType.Directory
                ) {
                    vm.deleteRemotePath(plan.tabId, existingRoot.path, false)
                }
                uploadFolderNode(
                    tabId = plan.tabId,
                    targetPath = rootPath,
                    relativePrefix = "",
                    node = folder,
                    resolution = resolution,
                    completedFiles = completedFiles,
                    completedSizes = completedSizes,
                    totalBytes = totalBytes,
                    reporter = reporter,
                )
            } finally {
                runCatching { vm.refreshFiles(plan.tabId) }
            }
        }
    }

    private suspend fun uploadFolderNode(
        tabId: String,
        targetPath: String,
        relativePrefix: String,
        node: LocalUploadTree,
        resolution: UploadConflictResolution,
        completedFiles: MutableSet<String>,
        completedSizes: MutableMap<String, Long>,
        totalBytes: Long,
        reporter: TransferReporter,
    ) {
        ensureRemoteDirectoryForUpload(tabId, targetPath, resolution)
        node.children.forEach { child ->
            currentCoroutineContext().ensureActive()
            val childPath = remotePath(targetPath, child.name)
            val relPath = if (relativePrefix.isEmpty()) child.name else "$relativePrefix/${child.name}"
            if (child.isDirectory) {
                uploadFolderNode(
                    tabId = tabId,
                    targetPath = childPath,
                    relativePrefix = relPath,
                    node = child,
                    resolution = resolution,
                    completedFiles = completedFiles,
                    completedSizes = completedSizes,
                    totalBytes = totalBytes,
                    reporter = reporter,
                )
            } else {
                if (relPath in completedFiles) return@forEach
                val uri = child.uri ?: return@forEach
                val baseBytes = completedSizes.values.sum()
                uploadFileFromUri(
                    tabId = tabId,
                    uri = uri,
                    sourceSize = child.sizeBytes,
                    targetDir = targetPath,
                    tempName = child.name + SFTP_PARTIAL_SUFFIX,
                    tempPath = remotePath(targetPath, child.name + SFTP_PARTIAL_SUFFIX),
                    finalPath = childPath,
                    replaceExisting = true,
                    baseBytes = baseBytes,
                    totalBytes = totalBytes,
                    reporter = reporter,
                    currentLabel = relPath,
                ) { uploadedSize ->
                    completedFiles.add(relPath)
                    completedSizes[relPath] = uploadedSize
                }
            }
        }
    }

    private suspend fun ensureRemoteDirectoryForUpload(
        tabId: String,
        path: String,
        resolution: UploadConflictResolution,
    ) {
        try {
            vm.ensureRemoteDirectory(tabId, path)
        } catch (err: CancellationException) {
            throw err
        } catch (first: Throwable) {
            if (resolution != UploadConflictResolution.Replace) throw first
            val parent = path.substringBeforeLast('/', "").ifBlank { "/" }
            val name = path.substringAfterLast('/')
            val existing =
                runCatching { vm.listRemoteEntries(tabId, parent) }
                    .getOrNull()
                    ?.firstOrNull { it.name == name }
            if (existing != null && existing.type != FileEntryType.Directory) {
                vm.deleteRemotePath(tabId, existing.path, false)
            }
            vm.ensureRemoteDirectory(tabId, path)
        }
    }

    private fun enqueueFileUpload(
        tabId: String,
        targetDir: String,
        finalName: String,
        file: LocalUploadTree,
        replaceExisting: Boolean,
    ) {
        val tempName = finalName + SFTP_PARTIAL_SUFFIX
        enqueue(
            direction = TransferDirection.Upload,
            title = finalName,
            totalBytes = file.sizeBytes,
            canRetry = true,
            successToast = null,
            failureToast = null,
            silentSummary = true,
        ) { reporter ->
            val uri = file.uri ?: error("Missing file")
            try {
                uploadFileFromUri(
                    tabId = tabId,
                    uri = uri,
                    sourceSize = file.sizeBytes,
                    targetDir = targetDir,
                    tempName = tempName,
                    tempPath = remotePath(targetDir, tempName),
                    finalPath = remotePath(targetDir, finalName),
                    replaceExisting = replaceExisting,
                    baseBytes = 0L,
                    totalBytes = file.sizeBytes,
                    reporter = reporter,
                    currentLabel = finalName,
                ) {}
            } finally {
                runCatching { vm.refreshFiles(tabId) }
            }
        }
    }

    private suspend fun uploadFileFromUri(
        tabId: String,
        uri: Uri,
        sourceSize: Long,
        targetDir: String,
        tempName: String,
        tempPath: String,
        finalPath: String,
        replaceExisting: Boolean,
        baseBytes: Long,
        totalBytes: Long,
        reporter: TransferReporter,
        currentLabel: String,
        onUploaded: (Long) -> Unit,
    ) {
        val existingTempSize = vm.remoteFileSize(tabId, targetDir, tempName) ?: 0L
        if (sourceSize > 0 && existingTempSize == sourceSize) {
            reporter.progress(baseBytes + sourceSize, totalBytes, currentLabel)
            vm.commitUpload(tabId, tempPath, finalPath, replaceExisting)
            onUploaded(sourceSize)
            return
        }
        val offset =
            if (sourceSize > 0 && existingTempSize in 1 until sourceSize) existingTempSize else 0L
        reporter.progress(baseBytes + offset, totalBytes, currentLabel)
        val input =
            context.contentResolver.openInputStream(uri)
                ?: error(context.getString(R.string.files_upload_open_failed))
        var uploadOpen = false
        try {
            input.use { stream ->
                skipFully(stream, offset)
                vm.beginUploadAt(tabId, tempPath, offset)
                uploadOpen = true
                val buffer = ByteArray(65536)
                var written = offset
                var lastReport = written
                while (true) {
                    currentCoroutineContext().ensureActive()
                    val read = stream.read(buffer)
                    if (read < 0) break
                    if (read == 0) continue
                    vm.writeUploadChunk(tabId, if (read == buffer.size) buffer else buffer.copyOf(read))
                    written += read
                    if (
                        written - lastReport >= 262144 ||
                            (sourceSize > 0 && written == sourceSize)
                    ) {
                        lastReport = written
                        reporter.progress(baseBytes + written, totalBytes, currentLabel)
                    }
                }
                vm.closeUploadWrite(tabId)
                uploadOpen = false
                val finalSize = if (sourceSize > 0) sourceSize else written
                reporter.progress(baseBytes + finalSize, totalBytes, currentLabel)
                vm.commitUpload(tabId, tempPath, finalPath, replaceExisting)
                onUploaded(finalSize)
            }
        } catch (err: CancellationException) {
            withContext(NonCancellable) {
                if (uploadOpen) {
                    runCatching { vm.closeUploadWrite(tabId) }
                }
                runCatching { vm.deleteRemotePath(tabId, tempPath, false) }
            }
            throw err
        } catch (err: Throwable) {
            if (uploadOpen) {
                withContext(NonCancellable) { runCatching { vm.closeUploadWrite(tabId) } }
            }
            throw err
        }
    }

    private fun skipFully(input: InputStream, offset: Long) {
        var remaining = offset
        val scratch = ByteArray(8192)
        while (remaining > 0) {
            val skipped = input.skip(remaining)
            if (skipped > 0) {
                remaining -= skipped
                continue
            }
            val want = minOf(scratch.size.toLong(), remaining).toInt()
            val read = input.read(scratch, 0, want)
            if (read < 0) throw IllegalStateException("Source file changed")
            remaining -= read
        }
    }

    private fun queryDocumentInfo(uri: Uri): Pair<String, Long>? {
        return context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            if (!cursor.moveToFirst()) return@use null
            val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
            val name = if (nameIdx >= 0) cursor.getString(nameIdx) else null
            val size =
                if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) {
                    cursor.getLong(sizeIdx).coerceAtLeast(0L)
                } else {
                    0L
                }
            if (name == null) null else name to size
        }
    }

    private fun queryTreeRootName(treeUri: Uri): String? {
        val docUri =
            DocumentsContract.buildDocumentUriUsingTree(
                treeUri,
                DocumentsContract.getTreeDocumentId(treeUri),
            )
        val projection = arrayOf(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
        return context.contentResolver.query(docUri, projection, null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) cursor.getString(0) else null
        }
    }

    private fun readTreeChildren(treeUri: Uri, parentDocumentId: String): List<LocalUploadTree> {
        val childrenUri =
            DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, parentDocumentId)
        val projection =
            arrayOf(
                DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                DocumentsContract.Document.COLUMN_MIME_TYPE,
                DocumentsContract.Document.COLUMN_SIZE,
            )
        val entries = mutableListOf<LocalUploadTree>()
        val directoryIds = mutableListOf<Pair<String, String>>()
        context.contentResolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
            while (cursor.moveToNext()) {
                val id = cursor.getString(0) ?: continue
                val name = cursor.getString(1) ?: continue
                val mime = cursor.getString(2)
                val size = if (!cursor.isNull(3)) cursor.getLong(3).coerceAtLeast(0L) else 0L
                if (mime == DocumentsContract.Document.MIME_TYPE_DIR) {
                    directoryIds.add(name to id)
                } else {
                    val docUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, id)
                    entries.add(
                        LocalUploadTree(
                            name = name,
                            isDirectory = false,
                            uri = docUri,
                            sizeBytes = size,
                        )
                    )
                }
            }
        }
        directoryIds.forEach { (name, id) ->
            entries.add(
                LocalUploadTree(
                    name = name,
                    isDirectory = true,
                    children = readTreeChildren(treeUri, id),
                )
            )
        }
        return entries
    }

    private fun uniqueRemoteName(name: String, taken: Set<String>, isDirectory: Boolean): String {
        if (name !in taken) return name
        val dot = if (isDirectory) -1 else name.lastIndexOf('.')
        val base = if (dot > 0) name.substring(0, dot) else name
        val ext = if (dot > 0) name.substring(dot) else ""
        var index = 1
        while (true) {
            val candidate = "$base ($index)$ext"
            if (candidate !in taken) return candidate
            index++
        }
    }

    private fun remotePath(parent: String, name: String): String {
        val base = parent.trim().trimEnd('/').ifEmpty { "/" }
        return if (base == "/") "/$name" else "$base/$name"
    }

    private fun sumFileSizes(node: LocalUploadTree): Long =
        if (!node.isDirectory) {
            node.sizeBytes.coerceAtLeast(0L)
        } else {
            node.children.sumOf { sumFileSizes(it) }
        }

    fun copyEntries(tabId: String, entries: List<FileBrowserEntry>, destinationDir: String) {
        if (entries.isEmpty()) return
        val title =
            if (entries.size == 1) {
                entries.first().name
            } else {
                context.getString(R.string.files_transfer_count, entries.size)
            }
        val totalBytes = entries.sumOf { it.sizeBytes ?: 0L }
        enqueue(
            direction = TransferDirection.Copy,
            title = title,
            totalBytes = totalBytes,
            canRetry = false,
            successToast = { context.getString(R.string.files_copied_count, entries.size) },
            failureToast = { context.getString(R.string.files_copy_failed, it.message.orEmpty()) },
        ) { reporter ->
            vm.copyEntries(tabId, entries, destinationDir) { progress ->
                reporter.progress(progress.bytesWritten, totalBytes, progress.fileName)
            }
        }
    }

    fun moveEntries(tabId: String, entries: List<FileBrowserEntry>, destinationDir: String) {
        if (entries.isEmpty()) return
        val title =
            if (entries.size == 1) {
                entries.first().name
            } else {
                context.getString(R.string.files_transfer_count, entries.size)
            }
        enqueue(
            direction = TransferDirection.Move,
            title = title,
            totalBytes = entries.sumOf { it.sizeBytes ?: 0L },
            canRetry = false,
            successToast = { context.getString(R.string.files_moved_count, entries.size) },
            failureToast = { context.getString(R.string.files_move_failed, it.message.orEmpty()) },
        ) { reporter ->
            vm.moveEntries(tabId, entries, destinationDir) { progress ->
                reporter.progress(progress.bytesWritten, 0L, progress.fileName)
            }
        }
    }

    fun deleteEntries(tabId: String, entries: List<FileBrowserEntry>) {
        pendingDelete = emptyList()
        if (entries.isEmpty()) return
        val title =
            if (entries.size == 1) {
                entries.first().name
            } else {
                context.getString(R.string.files_transfer_count, entries.size)
            }
        enqueue(
            direction = TransferDirection.Delete,
            title = title,
            canRetry = false,
            successToast = { context.getString(R.string.files_deleted_count, entries.size) },
            failureToast = {
                context.getString(R.string.terminal_delete_failed, it.message.orEmpty())
            },
        ) { reporter ->
            reporter.progress(0L, 0L, null)
            vm.deleteEntries(tabId, entries)
        }
    }

    fun openFile(tabId: String, entry: FileBrowserEntry) {
        scope.launch(Dispatchers.IO) {
            runCatching {
                    val bytes = vm.readFile(tabId, entry, 32 * 1024 * 1024)
                    val kind =
                        FilePreviewClassifier.classify(entry.name, bytes, entry.sizeBytes)
                    if (kind != FilePreviewKind.Unsupported) {
                        val bitmap =
                            if (kind == FilePreviewKind.Image) decodePreviewBitmap(bytes) else null
                        withContext(Dispatchers.Main) {
                            pendingPreview = PendingFilePreview(entry, kind, bytes, bitmap)
                        }
                    } else {
                        openExternally(entry.name.ifBlank { "remote_file" }, bytes)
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

    fun openPreviewExternally() {
        val preview = pendingPreview ?: return
        pendingPreview = null
        scope.launch(Dispatchers.IO) {
            runCatching {
                    openExternally(preview.entry.name.ifBlank { "remote_file" }, preview.bytes)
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

    fun dismissPreview() {
        pendingPreview = null
    }

    private suspend fun openExternally(safeName: String, bytes: ByteArray) {
        val outFile = File(context.cacheDir, safeName)
        outFile.writeBytes(bytes)
        val uri =
            FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                outFile,
            )
        val ext = safeName.substringAfterLast('.', "").lowercase()
        val mime =
            MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext)
                ?: "application/octet-stream"
        val viewIntent =
            Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, mime)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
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

    private fun decodePreviewBitmap(bytes: ByteArray): Bitmap? {
        return runCatching {
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
                var sampleSize = 1
                val maxDimension = maxOf(bounds.outWidth, bounds.outHeight)
                while (maxDimension / sampleSize > MAX_PREVIEW_IMAGE_DIMENSION) {
                    sampleSize *= 2
                }
                val options = BitmapFactory.Options().apply { inSampleSize = sampleSize }
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)
            }
            .getOrNull()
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
        val name = pendingDownloadName
        if (entry.type == FileEntryType.Directory) {
            enqueueDirectoryDownload(tabId, entry, uri, name)
        } else {
            enqueueFileDownload(tabId, entry, uri, name)
        }
    }

    private fun enqueueFileDownload(
        tabId: String,
        entry: FileBrowserEntry,
        uri: Uri,
        name: String,
    ) {
        val state = DownloadResumeState()
        val total = entry.sizeBytes ?: 0L
        enqueue(
            direction = TransferDirection.Download,
            title = name,
            totalBytes = total,
            canRetry = true,
            successToast = { context.getString(R.string.terminal_downloaded, name) },
            failureToast = {
                context.getString(R.string.terminal_download_failed, it.message.orEmpty())
            },
        ) { reporter ->
            var offset = state.offset
            if (total > 0 && offset >= total) offset = 0L
            val opened: Pair<java.io.OutputStream, Long> =
                try {
                    if (offset > 0) {
                        val out =
                            context.contentResolver.openOutputStream(uri, "wa")
                                ?: error("Cannot open destination")
                        out to offset
                    } else {
                        val out =
                            context.contentResolver.openOutputStream(uri, "w")
                                ?: error("Cannot open destination")
                        out to 0L
                    }
                } catch (err: CancellationException) {
                    throw err
                } catch (err: Throwable) {
                    if (offset > 0) {
                        val out =
                            context.contentResolver.openOutputStream(uri, "w")
                                ?: error("Cannot open destination")
                        out to 0L
                    } else {
                        throw err
                    }
                }
            val (out, actualOffset) = opened
            state.offset = actualOffset
            try {
                out.use { output ->
                    vm.openDownloadAt(tabId, entry.path, actualOffset)
                    try {
                        var written = actualOffset
                        reporter.progress(written, total, name)
                        while (true) {
                            currentCoroutineContext().ensureActive()
                            val chunk = vm.readDownloadChunk(tabId)
                            if (chunk.isEmpty()) break
                            output.write(chunk)
                            written += chunk.size
                            state.offset = written
                            reporter.progress(written, total, name)
                        }
                    } finally {
                        withContext(NonCancellable) { runCatching { vm.closeDownload(tabId) } }
                    }
                    output.flush()
                }
                state.offset = 0L
            } catch (err: CancellationException) {
                deleteDestination(uri)
                state.offset = 0L
                throw err
            }
        }
    }

    private fun enqueueDirectoryDownload(
        tabId: String,
        entry: FileBrowserEntry,
        uri: Uri,
        name: String,
    ) {
        val totalBytes = entry.sizeBytes ?: 0L
        enqueue(
            direction = TransferDirection.Download,
            title = name,
            totalBytes = totalBytes,
            canRetry = true,
            successToast = { context.getString(R.string.terminal_downloaded, name) },
            failureToast = {
                context.getString(R.string.terminal_download_failed, it.message.orEmpty())
            },
        ) { reporter ->
            try {
                val output =
                    context.contentResolver.openOutputStream(uri, "w")
                        ?: error("Cannot open destination")
                output.use { out ->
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
                                reporter.progress(written, totalBytes, name)
                            },
                        )
                    }
                }
            } catch (err: CancellationException) {
                deleteDestination(uri)
                throw err
            }
        }
    }

    private fun deleteDestination(uri: Uri) {
        runCatching { context.contentResolver.delete(uri, null, null) }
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
        private const val MAX_PREVIEW_IMAGE_DIMENSION = 2048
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
    val folderImportLauncher =
        rememberLauncherForActivityResult(
            contract = ActivityResultContracts.OpenDocumentTree()
        ) { uri: Uri? ->
            transfers.onImportFolderResult(uri)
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
        onImportFolder = { folderImportLauncher.launch(null) },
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
    val transferItems by transfers.transfers.collectAsStateWithLifecycle()
    var showTransferQueue by remember { mutableStateOf(false) }
    Column(modifier = modifier.fillMaxSize()) {
        if (transferItems.isNotEmpty()) {
            TransferSummaryBar(
                items = transferItems,
                onOpen = { showTransferQueue = true },
            )
        }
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
                ClipboardAutoClear.setPrimaryClip(
                    context,
                    context.getString(R.string.terminal_clipboard_path_label),
                    path,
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
            onImportFolder = { transfers.importFolder() },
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
            modifier = Modifier.weight(1f).fillMaxWidth(),
        )
    }
    if (showTransferQueue) {
        TransferQueueDialog(
            items = transferItems,
            onCancel = transfers::cancelTransfer,
            onRetry = transfers::retryTransfer,
            onClearFinished = transfers::clearFinishedTransfers,
            onDismiss = { showTransferQueue = false },
        )
    }
    transfers.pendingUploadConflict?.let { plan ->
        UploadConflictDialog(
            plan = plan,
            onResolve = transfers::resolveUploadConflict,
            onDismiss = transfers::cancelPendingUpload,
        )
    }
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
    transfers.pendingFilePreview?.let { preview ->
        FilePreviewDialog(
            preview = preview,
            onOpenExternal = transfers::openPreviewExternally,
            onDismiss = transfers::dismissPreview,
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
private fun TransferSummaryBar(
    items: List<TransferItem>,
    onOpen: () -> Unit,
) {
    val colors = DuduColors.current
    val typography = DuduTypography.current
    val running = items.firstOrNull { it.status == TransferStatus.Running }
    val queuedCount = items.count { it.status == TransferStatus.Queued }
    val failedCount = items.count { it.status == TransferStatus.Failed }
    val active = running ?: items.firstOrNull { it.status == TransferStatus.Queued }
    val summary =
        when {
            running != null ->
                stringResource(R.string.transfer_summary_running, running.title)
            active != null && queuedCount > 1 ->
                stringResource(R.string.transfer_summary_queued_count, queuedCount)
            active != null -> stringResource(R.string.transfer_summary_queued, active.title)
            failedCount > 0 -> stringResource(R.string.transfer_summary_failed, failedCount)
            else -> stringResource(R.string.transfer_queue_title)
        }
    Column(
        modifier =
            Modifier.fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 4.dp)
                .clip(DuduShapes.medium)
                .background(colors.surfaceVariant)
                .border(1.dp, colors.border, DuduShapes.medium)
                .clickable(onClick = onOpen)
                .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                DuduText(
                    text = summary,
                    style = typography.label,
                    color = colors.textPrimary,
                    maxLines = 1,
                )
                val detail =
                    when {
                        running != null && running.currentFile != null ->
                            running.currentFile
                        running != null && running.bytesTotal > 0 ->
                            "${formatFileSize(running.bytesDone)} / ${formatFileSize(running.bytesTotal)}"
                        queuedCount > 0 && running != null ->
                            stringResource(R.string.transfer_summary_queued_count, queuedCount)
                        else -> null
                    }
                if (detail != null) {
                    DuduText(
                        text = detail,
                        style = typography.labelSmall,
                        color = colors.textMuted,
                        maxLines = 1,
                    )
                }
            }
            DuduButton(
                onClick = onOpen,
                variant = DuduButtonVariant.Ghost,
                bracketed = true,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 5.dp),
            ) {
                DuduText(
                    stringResource(R.string.transfer_queue_open),
                    style = typography.labelSmall,
                    color = colors.accent,
                )
            }
        }
        if (running != null) {
            TransferProgressBar(
                percent = running.percent,
                showIndeterminate = running.bytesTotal <= 0L,
            )
        }
    }
}

@Composable
private fun TransferQueueDialog(
    items: List<TransferItem>,
    onCancel: (Long) -> Unit,
    onRetry: (Long) -> Unit,
    onClearFinished: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = DuduColors.current
    val typography = DuduTypography.current
    val hasFinished =
        items.any {
            it.status == TransferStatus.Completed ||
                it.status == TransferStatus.Failed ||
                it.status == TransferStatus.Cancelled
        }
    DuduDialog(
        title = stringResource(R.string.transfer_queue_title),
        confirmLabel = stringResource(R.string.action_close),
        onConfirm = onDismiss,
        onDismiss = onDismiss,
        dismissLabel = null,
        showDismiss = false,
    ) {
        Column(
            modifier =
                Modifier.fillMaxWidth()
                    .heightIn(max = 380.dp)
                    .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (items.isEmpty()) {
                DuduText(
                    stringResource(R.string.transfer_queue_empty),
                    style = typography.bodySmall,
                    color = colors.textMuted,
                )
            }
            items.forEach { item ->
                TransferQueueRow(
                    item = item,
                    onCancel = { onCancel(item.id) },
                    onRetry = { onRetry(item.id) },
                )
            }
            if (hasFinished) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    DuduButton(
                        onClick = onClearFinished,
                        variant = DuduButtonVariant.Ghost,
                        bracketed = true,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 5.dp),
                    ) {
                        DuduText(
                            stringResource(R.string.transfer_queue_clear),
                            style = typography.labelSmall,
                            color = colors.textMuted,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TransferQueueRow(
    item: TransferItem,
    onCancel: () -> Unit,
    onRetry: () -> Unit,
) {
    val colors = DuduColors.current
    val typography = DuduTypography.current
    val statusText =
        when (item.status) {
            TransferStatus.Queued -> stringResource(R.string.transfer_queue_queued)
            TransferStatus.Running -> stringResource(R.string.transfer_queue_running)
            TransferStatus.Completed -> stringResource(R.string.transfer_queue_completed)
            TransferStatus.Failed -> stringResource(R.string.transfer_queue_failed)
            TransferStatus.Cancelled -> stringResource(R.string.transfer_queue_cancelled)
        }
    val directionText =
        when (item.direction) {
            TransferDirection.Upload -> stringResource(R.string.transfer_direction_upload)
            TransferDirection.Download -> stringResource(R.string.transfer_direction_download)
            TransferDirection.Copy -> stringResource(R.string.transfer_direction_copy)
            TransferDirection.Move -> stringResource(R.string.transfer_direction_move)
            TransferDirection.Delete -> stringResource(R.string.transfer_direction_delete)
        }
    Column(
        modifier =
            Modifier.fillMaxWidth()
                .clip(DuduShapes.medium)
                .background(colors.surfaceVariant)
                .border(1.dp, colors.border, DuduShapes.medium)
                .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                DuduText(
                    text = item.title,
                    style = typography.label,
                    color = colors.textPrimary,
                    maxLines = 1,
                )
                val detail =
                    buildString {
                        append(directionText)
                        append(" · ")
                        append(statusText)
                        if (item.status == TransferStatus.Running && item.bytesTotal > 0) {
                            append(" · ")
                            append(item.percent)
                            append('%')
                        }
                    }
                DuduText(
                    text = detail,
                    style = typography.labelSmall,
                    color = colors.textMuted,
                    maxLines = 1,
                )
            }
            when {
                item.status == TransferStatus.Running || item.status == TransferStatus.Queued -> {
                    DuduButton(
                        onClick = onCancel,
                        variant = DuduButtonVariant.Ghost,
                        bracketed = true,
                        contentPadding = PaddingValues(horizontal = 9.dp, vertical = 4.dp),
                    ) {
                        DuduText(
                            stringResource(R.string.transfer_queue_cancel),
                            style = typography.labelSmall,
                            color = colors.error,
                        )
                    }
                }
                item.canRetry && item.status != TransferStatus.Completed -> {
                    val canResume = item.status == TransferStatus.Failed && item.bytesDone > 0L
                    DuduButton(
                        onClick = onRetry,
                        variant = DuduButtonVariant.Ghost,
                        bracketed = true,
                        contentPadding = PaddingValues(horizontal = 9.dp, vertical = 4.dp),
                    ) {
                        DuduText(
                            stringResource(
                                if (canResume) R.string.transfer_queue_resume
                                else R.string.transfer_queue_retry
                            ),
                            style = typography.labelSmall,
                            color = colors.accent,
                        )
                    }
                }
            }
        }
        if (item.status == TransferStatus.Running) {
            TransferProgressBar(
                percent = item.percent,
                showIndeterminate = item.bytesTotal <= 0L,
            )
            val currentFile = item.currentFile
            if (currentFile != null && currentFile != item.title) {
                DuduText(
                    text = currentFile,
                    style = typography.labelSmall,
                    color = colors.textMuted,
                    maxLines = 1,
                )
            }
            val progressText =
                if (item.bytesTotal > 0) {
                    "${formatFileSize(item.bytesDone)} / ${formatFileSize(item.bytesTotal)}"
                } else if (item.bytesDone > 0) {
                    formatFileSize(item.bytesDone)
                } else {
                    null
                }
            if (progressText != null) {
                DuduText(
                    text = progressText,
                    style = typography.labelSmall,
                    color = colors.textMuted,
                )
            }
        }
        if (item.status == TransferStatus.Failed && !item.message.isNullOrBlank()) {
            DuduText(
                text = item.message,
                style = typography.labelSmall,
                color = colors.error,
                maxLines = 2,
            )
        }
    }
}

@Composable
private fun TransferProgressBar(
    percent: Int,
    showIndeterminate: Boolean,
) {
    val colors = DuduColors.current
    Box(
        modifier =
            Modifier.fillMaxWidth()
                .height(6.dp)
                .background(colors.surface)
                .border(1.dp, colors.border),
        contentAlignment = Alignment.CenterStart,
    ) {
        if (showIndeterminate) {
            Box(
                modifier =
                    Modifier.fillMaxWidth(0.25f).fillMaxHeight().background(colors.accent)
            )
        } else {
            Box(
                modifier =
                    Modifier.fillMaxWidth(percent.coerceIn(0, 100) / 100f)
                        .fillMaxHeight()
                        .background(colors.accent)
            )
        }
    }
}

@Composable
private fun UploadConflictDialog(
    plan: PendingUploadPlan,
    onResolve: (UploadConflictResolution) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = DuduColors.current
    val typography = DuduTypography.current
    val shape = DuduShapes.dialog
    val isFolder = plan.folder != null
    val title =
        stringResource(
            if (isFolder) R.string.upload_conflict_folder_title
            else R.string.upload_conflict_title
        )
    val message =
        when {
            plan.folder != null ->
                stringResource(R.string.upload_conflict_message, plan.folder.name)
            plan.conflictingNames.size == 1 ->
                stringResource(R.string.upload_conflict_message, plan.conflictingNames.first())
            else -> {
                val names =
                    plan.conflictingNames.take(3).joinToString(", ") +
                        if (plan.conflictingNames.size > 3) "…" else ""
                stringResource(
                    R.string.upload_conflict_message_many,
                    plan.conflictingNames.size,
                    names,
                )
            }
        }
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(),
    ) {
        Column(
            modifier =
                Modifier.fillMaxWidth()
                    .clip(shape)
                    .background(colors.surface, shape)
                    .border(BorderStroke(1.dp, colors.border), shape)
                    .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            DuduText(text = title, style = typography.title)
            DuduText(text = message, style = typography.body, color = colors.textSecondary)
            DuduButton(
                onClick = { onResolve(UploadConflictResolution.Replace) },
                modifier = Modifier.fillMaxWidth(),
                variant = DuduButtonVariant.Outlined,
                bracketed = true,
            ) {
                DuduText(
                    stringResource(
                        if (isFolder) R.string.upload_conflict_replace_folder
                        else R.string.upload_conflict_replace
                    ),
                    style = typography.label,
                    color = colors.textPrimary,
                )
            }
            DuduButton(
                onClick = { onResolve(UploadConflictResolution.KeepBoth) },
                modifier = Modifier.fillMaxWidth(),
                variant = DuduButtonVariant.Filled,
                bracketed = true,
            ) {
                DuduText(
                    stringResource(R.string.upload_conflict_keep_both),
                    style = typography.label,
                    color = colors.onAccent,
                )
            }
            DuduButton(
                onClick = { onResolve(UploadConflictResolution.Skip) },
                modifier = Modifier.fillMaxWidth(),
                variant = DuduButtonVariant.Outlined,
                bracketed = true,
            ) {
                DuduText(
                    stringResource(
                        if (isFolder) R.string.upload_conflict_skip_folder
                        else R.string.upload_conflict_skip
                    ),
                    style = typography.label,
                    color = colors.textPrimary,
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
            ) {
                DuduButton(
                    onClick = onDismiss,
                    variant = DuduButtonVariant.Ghost,
                    bracketed = true,
                    borderColor = colors.textMuted,
                ) {
                    DuduText(
                        stringResource(R.string.action_cancel),
                        style = typography.label,
                        color = colors.textMuted,
                    )
                }
            }
        }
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
