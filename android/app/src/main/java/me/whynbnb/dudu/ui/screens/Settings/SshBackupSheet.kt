package me.whynbnb.dudu.ui.screens.Settings

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import android.content.Intent
import android.net.Uri
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import me.whynbnb.dudu.R
import me.whynbnb.dudu.data.backup.BackupImportPlan
import me.whynbnb.dudu.data.repository.ClipboardHistoryRepository
import me.whynbnb.dudu.data.backup.DUDU_BACKUP_MIME_TYPE
import me.whynbnb.dudu.data.backup.KeyImportAction
import me.whynbnb.dudu.model.SshKey
import me.whynbnb.dudu.ui.components.DuduButton
import me.whynbnb.dudu.ui.components.DuduButtonVariant
import me.whynbnb.dudu.ui.components.DuduCard
import me.whynbnb.dudu.ui.components.DuduDialog
import me.whynbnb.dudu.ui.components.DuduIcon
import me.whynbnb.dudu.ui.components.DuduIconButton
import me.whynbnb.dudu.ui.components.DuduSegmentedControl
import me.whynbnb.dudu.ui.components.DuduText
import me.whynbnb.dudu.ui.components.DuduSwitch
import me.whynbnb.dudu.ui.components.DuduTextField
import me.whynbnb.dudu.service.backup.BackupInterval
import me.whynbnb.dudu.service.backup.ScheduledBackupManager
import me.whynbnb.dudu.service.backup.ScheduledBackupState
import me.whynbnb.dudu.ui.security.VerificationResult
import me.whynbnb.dudu.ui.security.requireUserVerification
import me.whynbnb.dudu.ui.theme.DuduColors
import me.whynbnb.dudu.ui.theme.DuduShapes
import me.whynbnb.dudu.ui.theme.DuduTypography

/** Internal step tracking for the backup sheet flow. */
private sealed interface SheetStep {
    /** Default view: key list, counts, export/import buttons. */
    data object Overview : SheetStep

    /** Show export passphrase fields. */
    data object ExportPassphrase : SheetStep

    /** Show import passphrase field. */
    data object ImportPassphrase : SheetStep

    /** Show import preview summary before confirming. */
    data class ImportPreview(val plan: BackupImportPlan) : SheetStep

}

@Composable
internal fun SshBackupSheet(
    visible: Boolean,
    viewModel: SettingsBackupViewModel,
    onDismiss: () -> Unit,
) {
    val colors = DuduColors.current
    val typography = DuduTypography.current
    val context = LocalContext.current

    // VM state
    val keys by viewModel.keys.collectAsStateWithLifecycle()
    val hosts by viewModel.hosts.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val error by viewModel.error.collectAsStateWithLifecycle()
    val success by viewModel.success.collectAsStateWithLifecycle()
    val importPlan by viewModel.importPlan.collectAsStateWithLifecycle()
    val exportUseMasterKey by viewModel.exportUseMasterKey.collectAsStateWithLifecycle()
    val exportPassphrase by viewModel.exportPassphrase.collectAsStateWithLifecycle()
    val exportPassphraseConfirm by viewModel.exportPassphraseConfirm.collectAsStateWithLifecycle()
    val importPassphrase by viewModel.importPassphrase.collectAsStateWithLifecycle()
    val scheduledManager = remember(context) { ScheduledBackupManager.getInstance(context) }
    val scheduledState by scheduledManager.state.collectAsStateWithLifecycle()
    var showScheduledDialog by remember { mutableStateOf(false) }
    var scheduledUriDraft by remember { mutableStateOf<String?>(null) }

    // Sheet step – derived from VM state so they stay in sync
    val step = when {
        importPlan != null -> SheetStep.ImportPreview(importPlan!!)
        else -> {
            // Local-only steps managed inside the sheet
            null
        }
    }
    var localStep by remember { mutableStateOf<SheetStep>(SheetStep.Overview) }
    var selectedKeyDetails by remember { mutableStateOf<SshKey?>(null) }
    val effectiveStep: SheetStep = step ?: localStep

    // SAF launchers – stay at composable scope
    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument(DUDU_BACKUP_MIME_TYPE),
    ) { uri ->
        if (uri != null) {
            viewModel.performExport(uri)
        } else {
            // User cancelled SAF picker – clear export options
            viewModel.updateExportPassphrase("")
            viewModel.updateExportPassphraseConfirm("")
            viewModel.updateExportUseMasterKey(true)
        }
        localStep = SheetStep.Overview
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            viewModel.performImport(uri)
        } else {
            // User cancelled SAF picker – clear import passphrase
            viewModel.updateImportPassphrase("")
        }
        localStep = SheetStep.Overview
    }

    val scheduledDestinationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument(DUDU_BACKUP_MIME_TYPE),
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_WRITE_URI_PERMISSION,
                )
            }
            scheduledUriDraft = uri.toString()
        }
    }

    // ── Dismiss handler ────────────────────────────────────────────────────
    fun handleDismiss() {
        viewModel.dismissSheet()
        localStep = SheetStep.Overview
        onDismiss()
    }

    fun handleBack() {
        when (effectiveStep) {
            SheetStep.Overview -> handleDismiss()
            SheetStep.ExportPassphrase -> {
                viewModel.updateExportPassphrase("")
                viewModel.updateExportPassphraseConfirm("")
                viewModel.updateExportUseMasterKey(true)
                localStep = SheetStep.Overview
            }
            SheetStep.ImportPassphrase -> {
                viewModel.updateImportPassphrase("")
                localStep = SheetStep.Overview
            }
            is SheetStep.ImportPreview -> {
                viewModel.cancelImport()
                localStep = SheetStep.Overview
            }
        }
    }

    BackHandler(enabled = visible) {
        if (selectedKeyDetails != null) {
            selectedKeyDetails = null
            return@BackHandler
        }
        handleBack()
    }

    // ── Scrim + Sheet ──────────────────────────────────────────────────────
    Box(modifier = Modifier.fillMaxSize()) {
        // Scrim overlay
        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(),
            exit = fadeOut(),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(colors.background.copy(alpha = 0.72f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { handleDismiss() },
                    ),
            )
        }

        // Sheet panel
        AnimatedVisibility(
            visible = visible,
            enter = slideInVertically { it },
            exit = slideOutVertically { it },
            modifier = Modifier.align(Alignment.BottomCenter),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.82f)
                    .clip(DuduShapes.sheet)
                    .background(colors.surfaceVariant)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {},
                    )
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                // ── Header ────────────────────────────────────────────────
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top,
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        DuduText(stringResource(R.string.settings_backup_title), style = typography.headline)
                        DuduText(
                            text = when (effectiveStep) {
                                is SheetStep.Overview -> stringResource(R.string.backup_subtitle_overview)
                                is SheetStep.ExportPassphrase -> stringResource(R.string.backup_subtitle_export)
                                is SheetStep.ImportPassphrase -> stringResource(R.string.backup_subtitle_import)
                                is SheetStep.ImportPreview -> stringResource(R.string.backup_subtitle_preview)
                            },
                            style = typography.body,
                            color = colors.textSecondary,
                        )
                    }

                    DuduIconButton(
                        icon = DuduIcon.Close,
                        contentDescription = stringResource(R.string.action_cancel),
                        onClick = { handleDismiss() },
                        tint = colors.textMuted,
                    )
                }

                // ── Scrollable content ─────────────────────────────────────
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    when (effectiveStep) {
                        is SheetStep.Overview -> OverviewContent(
                            keys = keys,
                            hosts = hosts,
                            busy = isBusy,
                            scheduled = scheduledState,
                            onExport = { localStep = SheetStep.ExportPassphrase },
                            onImport = { localStep = SheetStep.ImportPassphrase },
                            onOpenKey = { key -> selectedKeyDetails = key },
                            onOpenScheduled = {
                                scheduledUriDraft = scheduledState.destinationUri
                                showScheduledDialog = true
                            },
                        )

                        is SheetStep.ExportPassphrase -> ExportPassphraseContent(
                            useMasterKey = exportUseMasterKey,
                            onUseMasterKeyChange = viewModel::updateExportUseMasterKey,
                            passphrase = exportPassphrase,
                            passphraseConfirm = exportPassphraseConfirm,
                            onPassphraseChange = viewModel::updateExportPassphrase,
                            onPassphraseConfirmChange = viewModel::updateExportPassphraseConfirm,
                            valid = viewModel.exportPassphraseValid(),
                            busy = isBusy,
                            onExport = {
                                requireUserVerification(
                                    context = context,
                                    title = context.getString(R.string.verification_export_title),
                                    subtitle = context.getString(R.string.verification_export_subtitle),
                                ) { result ->
                                    if (result == VerificationResult.Success || result == VerificationResult.Unavailable) {
                                        exportLauncher.launch(defaultBackupFileName())
                                    }
                                    // On Failed, stay on the same step
                                }
                            },
                            onCancel = {
                                viewModel.updateExportPassphrase("")
                                viewModel.updateExportPassphraseConfirm("")
                                viewModel.updateExportUseMasterKey(true)
                                localStep = SheetStep.Overview
                            },
                        )

                        is SheetStep.ImportPassphrase -> ImportPassphraseContent(
                            passphrase = importPassphrase,
                            onPassphraseChange = viewModel::updateImportPassphrase,
                            valid = viewModel.importPassphraseValid(),
                            busy = isBusy,
                            onImport = {
                                requireUserVerification(
                                    context = context,
                                    title = context.getString(R.string.verification_import_title),
                                    subtitle = context.getString(R.string.verification_import_subtitle),
                                ) { result ->
                                    if (result == VerificationResult.Success || result == VerificationResult.Unavailable) {
                                        importLauncher.launch(arrayOf(DUDU_BACKUP_MIME_TYPE, "*/*"))
                                    }
                                    // On Failed, stay on the same step
                                }
                            },
                            onCancel = {
                                viewModel.updateImportPassphrase("")
                                localStep = SheetStep.Overview
                            },
                        )

                        is SheetStep.ImportPreview -> ImportPreviewContent(
                            plan = effectiveStep.plan,
                            busy = isBusy,
                            onConfirm = viewModel::confirmImport,
                            onCancel = {
                                viewModel.cancelImport()
                                localStep = SheetStep.Overview
                            },
                        )

                    }

                    // ── Status messages ────────────────────────────────────
                    if (isBusy) {
                        DuduCard(modifier = Modifier.fillMaxWidth()) {
                            DuduText(
                                text = stringResource(R.string.backup_working),
                                style = typography.body,
                                color = colors.textMuted,
                                modifier = Modifier.padding(12.dp),
                            )
                        }
                    }

                    error?.let { msg ->
                        DuduCard(modifier = Modifier.fillMaxWidth(), background = colors.error.copy(alpha = 0.12f)) {
                            DuduText(
                                text = msg,
                                style = typography.body,
                                color = colors.error,
                                modifier = Modifier.padding(12.dp),
                            )
                        }
                    }

                    success?.let { msg ->
                        DuduCard(modifier = Modifier.fillMaxWidth(), background = colors.accent.copy(alpha = 0.12f)) {
                            DuduText(
                                text = msg,
                                style = typography.body,
                                color = colors.accent,
                                modifier = Modifier.padding(12.dp),
                            )
                        }
                    }
                }

                // ── Bottom action (only for overview) ──────────────────────
                if (effectiveStep is SheetStep.Overview && (error != null || success != null)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        DuduButton(
                            onClick = {
                                viewModel.clearMessages()
                            },
                            variant = DuduButtonVariant.Outlined,
                            bracketed = true,
                            modifier = Modifier.weight(1f),
                        ) {
                            DuduText(stringResource(R.string.action_dismiss), style = typography.label)
                        }
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = visible && selectedKeyDetails != null,
            enter = slideInVertically { it } + fadeIn(),
            exit = slideOutVertically { it } + fadeOut(),
            modifier = Modifier.fillMaxSize(),
        ) {
            val key = selectedKeyDetails ?: return@AnimatedVisibility
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(colors.background.copy(alpha = 0.40f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { selectedKeyDetails = null },
                    ),
            ) {
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .fillMaxHeight(0.55f)
                        .clip(DuduShapes.sheet)
                        .background(colors.surfaceVariant)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {},
                        )
                        .windowInsetsPadding(WindowInsets.safeDrawing)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        DuduText(stringResource(R.string.backup_key_details_title), style = typography.headline)
                        DuduButton(
                            onClick = { selectedKeyDetails = null },
                            variant = DuduButtonVariant.Ghost,
                            bracketed = false,
                            borderColor = colors.textMuted,
                            contentPadding = PaddingValues(6.dp),
                        ) {
                            DuduText("x", style = typography.label, color = colors.textMuted)
                        }
                    }

                    KeyDetailsContent(
                        key = key,
                        onBack = { selectedKeyDetails = null },
                    )
                }
            }
        }
        if (showScheduledDialog) {
            ScheduledBackupDialog(
                state = scheduledState,
                selectedUri = scheduledUriDraft,
                onChooseDestination = { scheduledDestinationLauncher.launch(defaultBackupFileName()) },
                onSave = { interval, uri, passphrase, updatePassphrase ->
                    scheduledManager.configure(
                        interval = interval,
                        destinationUri = uri,
                        passphrase = passphrase,
                        updatePassphrase = updatePassphrase,
                    )
                    showScheduledDialog = false
                },
                onDismiss = { showScheduledDialog = false },
            )
        }
    }
}

// ── Overview content ───────────────────────────────────────────────────────────

@Composable
private fun OverviewContent(
    keys: List<SshKey>,
    hosts: List<me.whynbnb.dudu.model.HostProfile>,
    busy: Boolean,
    scheduled: ScheduledBackupState,
    onExport: () -> Unit,
    onImport: () -> Unit,
    onOpenKey: (SshKey) -> Unit,
    onOpenScheduled: () -> Unit,
) {
    val colors = DuduColors.current
    val typography = DuduTypography.current

    DuduCard(
        modifier = Modifier.fillMaxWidth(),
        background = colors.background,
        border = colors.border,
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            DuduText(
                text = stringResource(R.string.backup_include_scope),
                style = typography.bodySmall,
                color = colors.textSecondary,
            )
            DuduText(
                text = stringResource(R.string.backup_overview_counts, keys.size, hosts.size),
                style = typography.labelSmall,
                color = colors.textMuted,
            )
            // Key list (safe metadata only)
            if (keys.isNotEmpty()) {
                DuduText(
                    text = stringResource(R.string.backup_configured_keys),
                    style = typography.labelSmall,
                    color = colors.textSecondary,
                )
                keys.forEach { key ->
                    KeyInfoRow(key = key, onClick = { onOpenKey(key) })
                }
            } else {
                DuduText(
                    text = stringResource(R.string.backup_no_keys),
                    style = typography.body,
                    color = colors.textSecondary,
                )
            }

            // Warning about encrypted secrets
            DuduText(
                text = stringResource(R.string.backup_include_warning),
                style = typography.bodySmall,
                color = colors.textMuted,
            )
        }
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        DuduButton(
            onClick = onExport,
            enabled = !busy,
            variant = DuduButtonVariant.Outlined,
            bracketed = true,
            modifier = Modifier.weight(1f),
        ) {
            DuduText(stringResource(R.string.action_export), style = typography.label, color = colors.accent)
        }
        DuduButton(
            onClick = onImport,
            enabled = !busy,
            variant = DuduButtonVariant.Outlined,
            bracketed = true,
            modifier = Modifier.weight(1f),
        ) {
            DuduText(stringResource(R.string.action_import), style = typography.label, color = colors.accent)
        }
    }

    DuduCard(
        modifier = Modifier.fillMaxWidth().clickable { onOpenScheduled() },
        background = colors.background,
        border = colors.border,
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                DuduText(
                    stringResource(R.string.backup_scheduled_title),
                    style = typography.label,
                )
                DuduText(
                    text =
                        when (scheduled.interval) {
                            BackupInterval.Daily -> stringResource(R.string.backup_scheduled_daily)
                            BackupInterval.Weekly -> stringResource(R.string.backup_scheduled_weekly)
                            null -> stringResource(R.string.backup_scheduled_off)
                        },
                    style = typography.labelSmall,
                    color = if (scheduled.interval != null) colors.accent else colors.textMuted,
                )
            }
            DuduText(
                stringResource(R.string.backup_scheduled_hint),
                style = typography.bodySmall,
                color = colors.textMuted,
            )
            scheduled.lastRunMs?.let { lastRun ->
                val formatted = remember(lastRun) {
                    SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date(lastRun))
                }
                DuduText(
                    text =
                        if (scheduled.lastSuccess == true) {
                            stringResource(R.string.backup_scheduled_last_ok, formatted)
                        } else {
                            stringResource(R.string.backup_scheduled_last_failed, formatted)
                        },
                    style = typography.labelSmall,
                    color = if (scheduled.lastSuccess == true) colors.success else colors.error,
                )
            }
        }
    }
}

// ── Key info row (safe metadata only) ──────────────────────────────────────────

@Composable
private fun KeyInfoRow(key: SshKey, onClick: () -> Unit) {
    val colors = DuduColors.current
    val typography = DuduTypography.current
    val shortPublic = publicKeyShortPrefix(key)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            DuduText(text = key.name, style = typography.label)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                DuduText(
                    text = key.algorithm,
                    style = typography.bodySmall,
                    color = colors.textMuted,
                )
                if (shortPublic.isNotBlank()) {
                    DuduText(
                        text = shortPublic,
                        style = typography.bodySmall,
                        color = colors.textMuted,
                    )
                }
            }
        }
        DuduText(stringResource(R.string.backup_view), style = typography.bodySmall, color = colors.accent)
    }
}

@Composable
private fun KeyDetailsContent(
    key: SshKey,
    onBack: () -> Unit,
) {
    val colors = DuduColors.current
    val typography = DuduTypography.current
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current

    DuduCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            DuduText(stringResource(R.string.backup_key_name), style = typography.labelSmall, color = colors.textMuted)
            DuduText(key.name, style = typography.label)
            DuduText(stringResource(R.string.backup_public_key), style = typography.labelSmall, color = colors.textMuted)
            DuduText(key.publicKeyOpenSsh, style = typography.body)
        }
    }

    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        DuduButton(onClick = onBack, variant = DuduButtonVariant.Ghost, bracketed = true, modifier = Modifier.weight(1f)) {
            DuduText(stringResource(R.string.action_back), style = typography.label, color = colors.textMuted)
        }
        DuduButton(
            onClick = {
                clipboard.setText(AnnotatedString(key.publicKeyOpenSsh))
                ClipboardHistoryRepository.getInstance(context).record(key.publicKeyOpenSsh)
            },
            variant = DuduButtonVariant.Outlined,
            bracketed = true,
            modifier = Modifier.weight(1f),
        ) {
            DuduText(stringResource(R.string.backup_copy_public), style = typography.label, color = colors.accent)
        }
    }
}

/** Extracts a short public key prefix for safe display (never shows full PEM). */
private fun publicKeyShortPrefix(key: SshKey): String {
    val pk = key.publicKeyOpenSsh.trim()
    if (pk.isEmpty()) return ""
    // Show first line break or first 32 chars, whichever is shorter
    val firstLine = pk.substringBefore('\n').trim()
    return if (firstLine.length <= 36) firstLine else firstLine.take(32) + "…"
}

// ── Export passphrase content ───────────────────────────────────────────────────

@Composable
private fun ExportPassphraseContent(
    useMasterKey: Boolean,
    onUseMasterKeyChange: (Boolean) -> Unit,
    passphrase: String,
    passphraseConfirm: String,
    onPassphraseChange: (String) -> Unit,
    onPassphraseConfirmChange: (String) -> Unit,
    valid: Boolean,
    busy: Boolean,
    onExport: () -> Unit,
    onCancel: () -> Unit,
) {
    val colors = DuduColors.current
    val typography = DuduTypography.current

    DuduCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    DuduText(
                        text = stringResource(R.string.backup_master_key_protection),
                        style = typography.label,
                    )
                    DuduText(
                        text = stringResource(R.string.backup_master_key_protection_hint),
                        style = typography.bodySmall,
                        color = colors.textMuted,
                    )
                }
                DuduSwitch(
                    checked = useMasterKey,
                    onCheckedChange = onUseMasterKeyChange,
                )
            }

            if (useMasterKey) {
                DuduTextField(
                    value = passphrase,
                    onValueChange = onPassphraseChange,
                    label = stringResource(R.string.backup_master_key),
                    placeholder =
                        stringResource(
                            R.string.backup_master_key_min_placeholder,
                            BACKUP_MIN_PASSPHRASE_LENGTH,
                        ),
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    autoFocus = true,
                )
                DuduTextField(
                    value = passphraseConfirm,
                    onValueChange = onPassphraseConfirmChange,
                    label = stringResource(R.string.backup_confirm_master_key),
                    placeholder = stringResource(R.string.backup_reenter_master_key),
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    autoFocus = false,
                )
                if (passphrase.length in 1 until BACKUP_MIN_PASSPHRASE_LENGTH) {
                    DuduText(
                        text =
                            stringResource(
                                R.string.backup_master_key_too_short,
                                BACKUP_MIN_PASSPHRASE_LENGTH,
                            ),
                        style = typography.bodySmall,
                        color = colors.textMuted,
                    )
                } else if (passphrase.length >= BACKUP_MIN_PASSPHRASE_LENGTH && !valid) {
                    DuduText(
                        text = stringResource(R.string.backup_master_key_mismatch),
                        style = typography.bodySmall,
                        color = colors.error,
                    )
                }
            } else {
                DuduText(
                    text = stringResource(R.string.backup_without_master_key_warning),
                    style = typography.bodySmall,
                    color = colors.warning,
                )
            }

            DuduText(
                text = stringResource(R.string.backup_export_hint),
                style = typography.bodySmall,
                color = colors.textMuted,
            )
        }
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        DuduButton(
            onClick = onCancel,
            variant = DuduButtonVariant.Ghost,
            bracketed = true,
            borderColor = colors.textMuted,
            modifier = Modifier.weight(1f),
        ) {
            DuduText(
                stringResource(R.string.action_cancel),
                style = typography.label,
                color = colors.textMuted,
            )
        }
        DuduButton(
            onClick = onExport,
            enabled = !busy && valid,
            variant = DuduButtonVariant.Outlined,
            bracketed = true,
            borderColor = colors.accent,
            modifier = Modifier.weight(1f),
        ) {
            DuduText(
                stringResource(R.string.action_export),
                style = typography.label,
                color = colors.accent,
            )
        }
    }
}

// ── Import passphrase content ───────────────────────────────────────────────────

@Composable
private fun ImportPassphraseContent(
    passphrase: String,
    onPassphraseChange: (String) -> Unit,
    valid: Boolean,
    busy: Boolean,
    onImport: () -> Unit,
    onCancel: () -> Unit,
) {
    val colors = DuduColors.current
    val typography = DuduTypography.current

    DuduCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            DuduTextField(
                value = passphrase,
                onValueChange = onPassphraseChange,
                label = stringResource(R.string.backup_import_master_key),
                placeholder = stringResource(R.string.backup_import_master_key_placeholder),
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                autoFocus = true,
            )
            DuduText(
                text = stringResource(R.string.backup_import_hint),
                style = typography.bodySmall,
                color = colors.textMuted,
            )
        }
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        DuduButton(
            onClick = onCancel,
            variant = DuduButtonVariant.Ghost,
            bracketed = true,
            borderColor = colors.textMuted,
            modifier = Modifier.weight(1f),
        ) {
            DuduText(
                stringResource(R.string.action_cancel),
                style = typography.label,
                color = colors.textMuted,
            )
        }
        DuduButton(
            onClick = onImport,
            enabled = !busy && valid,
            variant = DuduButtonVariant.Outlined,
            bracketed = true,
            borderColor = colors.accent,
            modifier = Modifier.weight(1f),
        ) {
            DuduText(
                stringResource(R.string.action_import),
                style = typography.label,
                color = colors.accent,
            )
        }
    }
}

// ── Import preview content ─────────────────────────────────────────────────────

@Composable
private fun ImportPreviewContent(
    plan: BackupImportPlan,
    busy: Boolean,
    onConfirm: () -> Unit,
    onCancel: () -> Unit,
) {
    val colors = DuduColors.current
    val typography = DuduTypography.current

    DuduCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            DuduText(stringResource(R.string.backup_import_summary), style = typography.label)

            val summaryParts = mutableListOf<String>()
            val keyInsert = plan.keyInsertCount
            val keyReuse = plan.keyReuseCount
            val keyRenamed = plan.renamedKeyCount
            val hostImported = plan.hostActions.size
            val hostRenamed = plan.renamedHostCount
            val preferenceCount = plan.preferenceEntryCount

            if (keyInsert > 0) {
                summaryParts +=
                    pluralStringResource(R.plurals.backup_summary_new_keys, keyInsert, keyInsert)
            }
            if (keyReuse > 0) {
                summaryParts +=
                    pluralStringResource(R.plurals.backup_summary_reused_keys, keyReuse, keyReuse)
            }
            if (keyRenamed > 0) {
                summaryParts +=
                    pluralStringResource(
                        R.plurals.backup_summary_renamed_keys,
                        keyRenamed,
                        keyRenamed,
                    )
            }
            if (hostImported > 0) {
                summaryParts +=
                    pluralStringResource(R.plurals.backup_summary_hosts, hostImported, hostImported)
            }
            if (hostRenamed > 0) {
                summaryParts +=
                    pluralStringResource(
                        R.plurals.backup_summary_renamed_hosts,
                        hostRenamed,
                        hostRenamed,
                    )
            }
            if (preferenceCount > 0) {
                summaryParts +=
                    pluralStringResource(
                        R.plurals.backup_summary_preferences,
                        preferenceCount,
                        preferenceCount,
                    )
            }

            DuduText(
                text = summaryParts.joinToString(", ").ifEmpty {
                    stringResource(R.string.backup_summary_nothing)
                },
                style = typography.body,
                color = colors.textSecondary,
            )

            // Show which keys will be reused
            val reusedKeys = plan.keyActions.filterIsInstance<KeyImportAction.Reuse>()
            if (reusedKeys.isNotEmpty()) {
                Spacer(modifier = Modifier.height(4.dp))
                DuduText(
                    stringResource(R.string.backup_reused_keys_header),
                    style = typography.labelSmall,
                    color = colors.textMuted,
                )
                reusedKeys.forEach { action ->
                    DuduText(
                        text = "  • ${action.name}",
                        style = typography.bodySmall,
                        color = colors.textMuted,
                    )
                }
            }

            // Show which keys will be inserted
            val insertedKeys = plan.keyActions.filterIsInstance<KeyImportAction.Insert>()
            if (insertedKeys.isNotEmpty()) {
                Spacer(modifier = Modifier.height(4.dp))
                DuduText(
                    stringResource(R.string.backup_new_keys_header),
                    style = typography.labelSmall,
                    color = colors.textMuted,
                )
                insertedKeys.forEach { action ->
                    val note =
                        if (action.renamed) {
                            stringResource(R.string.backup_renamed_suffix)
                        } else {
                            ""
                        }
                    DuduText(
                        text = "  • ${action.key.name}$note",
                        style = typography.bodySmall,
                        color = colors.textMuted,
                    )
                }
            }

            // Show which hosts will be imported
            val renamedHosts = plan.hostActions.filter { it.renamed }
            val normalHosts = plan.hostActions.filter { !it.renamed }
            if (normalHosts.isNotEmpty()) {
                Spacer(modifier = Modifier.height(4.dp))
                DuduText(
                    stringResource(R.string.backup_hosts_to_add),
                    style = typography.labelSmall,
                    color = colors.textMuted,
                )
                normalHosts.forEach { action ->
                    DuduText(
                        text = "  • ${action.host.name} → ${action.host.host}",
                        style = typography.bodySmall,
                        color = colors.textMuted,
                    )
                }
            }
            if (renamedHosts.isNotEmpty()) {
                Spacer(modifier = Modifier.height(4.dp))
                DuduText(
                    stringResource(R.string.backup_renamed_hosts),
                    style = typography.labelSmall,
                    color = colors.textMuted,
                )
                renamedHosts.forEach { action ->
                    DuduText(
                        text =
                            "  • " +
                                stringResource(
                                    R.string.backup_host_conflict_resolved,
                                    action.host.name,
                                ),
                        style = typography.bodySmall,
                        color = colors.textMuted,
                    )
                }
            }

            DuduText(
                text = stringResource(R.string.backup_summary_note),
                style = typography.bodySmall,
                color = colors.textMuted,
            )
        }
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        DuduButton(
            onClick = onCancel,
            variant = DuduButtonVariant.Ghost,
            bracketed = true,
            borderColor = colors.textMuted,
            modifier = Modifier.weight(1f),
        ) {
            DuduText(
                stringResource(R.string.action_cancel),
                style = typography.label,
                color = colors.textMuted,
            )
        }
        DuduButton(
            onClick = onConfirm,
            enabled = !busy && plan.hasChanges,
            variant = DuduButtonVariant.Outlined,
            bracketed = true,
            borderColor = colors.accent,
            modifier = Modifier.weight(1f),
        ) {
            DuduText(stringResource(R.string.action_confirm_import), style = typography.label, color = colors.accent)
        }
    }
}

@Composable
private fun ScheduledBackupDialog(
    state: ScheduledBackupState,
    selectedUri: String?,
    onChooseDestination: () -> Unit,
    onSave: (BackupInterval?, String?, String?, Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = DuduColors.current
    val typography = DuduTypography.current
    var frequency by remember(state.interval) {
        mutableStateOf(
            when (state.interval) {
                BackupInterval.Daily -> "daily"
                BackupInterval.Weekly -> "weekly"
                null -> "off"
            }
        )
    }
    var usePassphrase by remember(state.hasPassphrase) { mutableStateOf(state.hasPassphrase) }
    var passphrase by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    val keepExisting =
        state.hasPassphrase && usePassphrase && passphrase.isEmpty() && confirm.isEmpty()
    val passphraseValid =
        !usePassphrase || keepExisting ||
            (passphrase.length >= BACKUP_MIN_PASSPHRASE_LENGTH && passphrase == confirm)
    val enabling = frequency != "off"
    val destinationValid = !enabling || !selectedUri.isNullOrBlank()
    val canSave = destinationValid && passphraseValid
    val destinationLabel =
        selectedUri?.let { uri ->
            runCatching { Uri.parse(uri).lastPathSegment }.getOrNull()?.takeIf { it.isNotBlank() } ?: uri
        } ?: stringResource(R.string.backup_scheduled_not_set)
    DuduDialog(
        title = stringResource(R.string.backup_scheduled_title),
        confirmLabel = stringResource(R.string.action_save),
        onConfirm = {
            if (canSave) {
                val interval =
                    when (frequency) {
                        "daily" -> BackupInterval.Daily
                        "weekly" -> BackupInterval.Weekly
                        else -> null
                    }
                val updatePassphrase =
                    if (!usePassphrase) {
                        state.hasPassphrase
                    } else if (keepExisting) {
                        false
                    } else {
                        true
                    }
                val newPassphrase =
                    if (usePassphrase && !keepExisting) passphrase else null
                onSave(interval, selectedUri, newPassphrase, updatePassphrase)
            }
        },
        onDismiss = onDismiss,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            DuduText(
                stringResource(R.string.backup_scheduled_frequency),
                style = typography.labelSmall,
                color = colors.textSecondary,
            )
            DuduSegmentedControl(
                options = listOf("off", "daily", "weekly"),
                labels =
                    mapOf(
                        "off" to stringResource(R.string.backup_scheduled_off),
                        "daily" to stringResource(R.string.backup_scheduled_daily),
                        "weekly" to stringResource(R.string.backup_scheduled_weekly),
                    ),
                selected = frequency,
                onSelect = { frequency = it },
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    DuduText(
                        stringResource(R.string.backup_scheduled_destination),
                        style = typography.labelSmall,
                        color = colors.textSecondary,
                    )
                    DuduText(
                        destinationLabel,
                        style = typography.bodySmall,
                        color = colors.textMuted,
                        maxLines = 1,
                    )
                }
                DuduButton(
                    onClick = onChooseDestination,
                    variant = DuduButtonVariant.Outlined,
                    bracketed = true,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                ) {
                    DuduText(
                        stringResource(R.string.backup_scheduled_choose),
                        style = typography.labelSmall,
                        color = colors.accent,
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                DuduText(
                    stringResource(R.string.backup_scheduled_protect),
                    style = typography.body,
                    modifier = Modifier.weight(1f),
                )
                DuduSwitch(
                    checked = usePassphrase,
                    onCheckedChange = { usePassphrase = it },
                )
            }
            if (usePassphrase) {
                if (state.hasPassphrase) {
                    DuduText(
                        stringResource(R.string.backup_scheduled_keep_passphrase),
                        style = typography.bodySmall,
                        color = colors.textMuted,
                    )
                }
                DuduTextField(
                    value = passphrase,
                    onValueChange = { passphrase = it },
                    label = stringResource(R.string.backup_master_key),
                    singleLine = true,
                    autoFocus = false,
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth(),
                )
                DuduTextField(
                    value = confirm,
                    onValueChange = { confirm = it },
                    label = stringResource(R.string.backup_confirm_master_key),
                    singleLine = true,
                    autoFocus = false,
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            if (!destinationValid || !passphraseValid) {
                DuduText(
                    stringResource(R.string.backup_scheduled_invalid),
                    style = typography.bodySmall,
                    color = colors.error,
                )
            } else {
                DuduText(
                    stringResource(R.string.backup_scheduled_hint),
                    style = typography.bodySmall,
                    color = colors.textMuted,
                )
            }
        }
    }
}

private fun defaultBackupFileName(): String {
    val date = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
    return "dudu-full-backup-$date.dudu-backup"
}
