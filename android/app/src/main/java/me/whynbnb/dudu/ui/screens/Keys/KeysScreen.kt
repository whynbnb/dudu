package me.whynbnb.dudu.ui.screens.Keys

import me.whynbnb.dudu.service.clipboard.ClipboardAutoClear
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import me.whynbnb.dudu.R
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import me.whynbnb.dudu.data.repository.ClipboardHistoryRepository
import me.whynbnb.dudu.model.SshKey
import me.whynbnb.dudu.model.authPublicKeyOpenSsh
import me.whynbnb.dudu.service.ssh.KeyAuditIssue
import me.whynbnb.dudu.service.ssh.KeyAuditReport
import me.whynbnb.dudu.service.ssh.OpenSshCertificate
import me.whynbnb.dudu.ui.components.DuduButton
import me.whynbnb.dudu.ui.components.DuduButtonVariant
import me.whynbnb.dudu.ui.components.DuduCard
import me.whynbnb.dudu.ui.components.DuduDialog
import me.whynbnb.dudu.ui.components.DuduIcon
import me.whynbnb.dudu.ui.components.DuduIconButton
import me.whynbnb.dudu.ui.components.DuduText
import me.whynbnb.dudu.ui.components.DuduTextField
import me.whynbnb.dudu.ui.theme.DuduColors
import me.whynbnb.dudu.ui.theme.DuduShapes
import me.whynbnb.dudu.ui.theme.DuduTypography

@Composable
fun KeysContent(vm: KeysViewModel, modifier: Modifier = Modifier) {
    val colors = DuduColors.current
    val typography = DuduTypography.current
    val context = LocalContext.current
    val state by vm.state.collectAsStateWithLifecycle()

    var renameTarget by remember { mutableStateOf<KeyListItem?>(null) }
    var deleteTarget by remember { mutableStateOf<KeyListItem?>(null) }
    var showGenerateDialog by remember { mutableStateOf(false) }
    var showImportDialog by remember { mutableStateOf(false) }
    var certificateTarget by remember { mutableStateOf<KeyListItem?>(null) }
    var installTarget by remember { mutableStateOf<KeyListItem?>(null) }
    var showAuditDialog by remember { mutableStateOf(false) }
    val flaggedKeys = state.keys.filter { it.audit.needsRotation }

    LaunchedEffect(vm) {
        vm.events.collect { event ->
            when (event) {
                is KeysEvent.Generated ->
                    Toast.makeText(
                        context,
                        context.getString(R.string.keys_event_generated, event.name),
                        Toast.LENGTH_SHORT,
                    ).show()
                is KeysEvent.Imported -> {
                    showImportDialog = false
                    val msg =
                        if (event.publicKeyDerived) {
                            context.getString(R.string.keys_event_imported, event.name)
                        } else {
                            context.getString(R.string.keys_event_imported_partial, event.name)
                        }
                    Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                }
                is KeysEvent.ImportFailed ->
                    Toast.makeText(context, event.message, Toast.LENGTH_SHORT).show()
                is KeysEvent.GenerateFailed ->
                    Toast.makeText(context, event.message, Toast.LENGTH_SHORT).show()
                is KeysEvent.CertificateUpdated -> {
                    certificateTarget = null
                    Toast.makeText(
                        context,
                        context.getString(
                            if (event.removed) R.string.keys_certificate_removed
                            else R.string.keys_certificate_saved
                        ),
                        Toast.LENGTH_SHORT,
                    ).show()
                }
                is KeysEvent.CertificateFailed ->
                    Toast.makeText(context, event.message, Toast.LENGTH_SHORT).show()
                KeysEvent.Renamed -> {
                    renameTarget = null
                    Toast.makeText(
                        context,
                        context.getString(R.string.keys_event_renamed),
                        Toast.LENGTH_SHORT,
                    ).show()
                }
                is KeysEvent.RenameFailed ->
                    Toast.makeText(context, event.message, Toast.LENGTH_SHORT).show()
                is KeysEvent.Installed ->
                    Toast.makeText(
                        context,
                        if (event.alreadyPresent) {
                            context.getString(R.string.keys_install_already, event.hostName)
                        } else {
                            context.getString(
                                R.string.keys_install_success,
                                event.keyName,
                                event.hostName,
                            )
                        },
                        Toast.LENGTH_SHORT,
                    ).show()
                is KeysEvent.InstallFailed ->
                    Toast.makeText(
                        context,
                        context.getString(R.string.keys_install_failed_message, event.message),
                        Toast.LENGTH_LONG,
                    ).show()
                is KeysEvent.Rotated ->
                    Toast.makeText(
                        context,
                        context.getString(
                            R.string.keys_audit_rotated,
                            event.oldName,
                            event.newName,
                            event.updatedHosts,
                        ),
                        Toast.LENGTH_LONG,
                    ).show()
                is KeysEvent.RotateFailed ->
                    Toast.makeText(
                        context,
                        context.getString(R.string.keys_audit_rotate_failed_message, event.message),
                        Toast.LENGTH_LONG,
                    ).show()
                KeysEvent.Deleted -> {
                    deleteTarget = null
                    Toast.makeText(
                        context,
                        context.getString(R.string.keys_event_deleted),
                        Toast.LENGTH_SHORT,
                    ).show()
                }
            }
        }
    }

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            DuduButton(
                onClick = { showGenerateDialog = true },
                variant = DuduButtonVariant.Filled,
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp),
            ) {
                DuduText(
                    stringResource(R.string.keys_generate),
                    style = typography.label,
                    color = colors.onAccent,
                )
            }
            DuduButton(
                onClick = { showImportDialog = true },
                variant = DuduButtonVariant.Outlined,
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp),
            ) {
                DuduText(
                    stringResource(R.string.keys_import),
                    style = typography.label,
                    color = colors.accent,
                )
            }
        }

        if (flaggedKeys.isNotEmpty()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                DuduText(
                    text = stringResource(R.string.keys_audit_banner, flaggedKeys.size),
                    style = typography.bodySmall,
                    color = colors.warning,
                    modifier = Modifier.weight(1f),
                )
                DuduButton(
                    onClick = { showAuditDialog = true },
                    variant = DuduButtonVariant.Ghost,
                    bracketed = true,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                ) {
                    DuduText(
                        stringResource(R.string.keys_audit_review),
                        style = typography.labelSmall,
                        color = colors.warning,
                    )
                }
            }
        }
        if (state.keys.isEmpty()) {
            DuduText(
                text = stringResource(R.string.keys_empty),
                style = typography.body,
                color = colors.textMuted,
                modifier = Modifier.padding(vertical = 8.dp),
            )
        } else {
            DuduCard(modifier = Modifier.fillMaxWidth()) {
                state.keys.forEach { item ->
                    KeyCard(
                        item = item,
                        onRename = { renameTarget = item },
                        onDelete = { deleteTarget = item },
                        onCertificate = { certificateTarget = item },
                        onInstall = { installTarget = item },
                    )
                }
            }
        }
    }

    if (showGenerateDialog) {
        GenerateKeyDialog(
            onConfirm = { name, passphrase ->
                vm.generate(name, passphrase)
                showGenerateDialog = false
            },
            onDismiss = { showGenerateDialog = false },
        )
    }

    if (showImportDialog) {
        ImportKeyDialog(
            onConfirm = { name, pem, passphrase ->
                vm.import(name, pem, passphrase)
                showImportDialog = false
            },
            onDismiss = { showImportDialog = false },
        )
    }

    certificateTarget?.let { target ->
        CertificateDialog(
            key = target.key,
            onConfirm = { certificate ->
                vm.setCertificate(target.key.id, certificate)
            },
            onDismiss = { certificateTarget = null },
        )
    }

    if (showAuditDialog) {
        KeyAuditDialog(
            items = flaggedKeys,
            onRotate = { keyId -> vm.rotateKey(keyId) },
            onDismiss = { showAuditDialog = false },
        )
    }

    installTarget?.let { target ->
        InstallKeyDialog(
            item = target,
            hosts = state.hosts,
            onConfirm = { hostId ->
                vm.installKey(hostId, target.key.id)
                installTarget = null
            },
            onDismiss = { installTarget = null },
        )
    }

    renameTarget?.let { target ->
        RenameKeyDialog(
            currentName = target.key.name,
            onConfirm = { newName -> vm.rename(target.key.id, newName) },
            onDismiss = { renameTarget = null },
        )
    }

    deleteTarget?.let { target ->
        DeleteKeyDialog(
            item = target,
            onConfirm = { vm.delete(target.key.id) },
            onDismiss = { deleteTarget = null },
        )
    }
}

@Composable
private fun KeyCard(
    item: KeyListItem,
    onRename: () -> Unit,
    onDelete: () -> Unit,
    onCertificate: () -> Unit,
    onInstall: () -> Unit,
) {
    val colors = DuduColors.current
    val typography = DuduTypography.current
    val context = LocalContext.current
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    val key = item.key

    Column(
        modifier = Modifier.fillMaxWidth().padding(start = 14.dp, end = 8.dp, top = 10.dp, bottom = 4.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                DuduText(
                    key.name,
                    style = typography.body,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                DuduText(key.algorithm, style = typography.labelSmall, color = colors.textMuted)
            }
            DuduText(
                text = key.authPublicKeyOpenSsh(),
                style = typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                color = colors.textMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            keyAuditSummary(item.audit)?.let { summary ->
                DuduText(
                    text = summary,
                    style = typography.labelSmall,
                    color = colors.warning,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(2.dp, Alignment.End),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            DuduIconButton(
                icon = DuduIcon.Copy,
                contentDescription = stringResource(R.string.action_copy),
                tint = colors.textSecondary,
                buttonSize = 40.dp,
                iconSize = 19.dp,
                onClick = {
                    ClipboardAutoClear.setPrimaryClip(
                        context,
                        context.getString(R.string.add_server_clipboard_label),
                        key.authPublicKeyOpenSsh(),
                    )
                    ClipboardHistoryRepository.getInstance(context).record(key.authPublicKeyOpenSsh())
                    Toast.makeText(
                        context,
                        context.getString(R.string.keys_public_key_copied),
                        Toast.LENGTH_SHORT,
                    ).show()
                },
            )
            DuduIconButton(
                icon = DuduIcon.Upload,
                contentDescription = stringResource(R.string.keys_install_action),
                tint = colors.textSecondary,
                buttonSize = 40.dp,
                iconSize = 19.dp,
                onClick = onInstall,
            )
            DuduIconButton(
                icon = DuduIcon.Key,
                contentDescription = stringResource(R.string.keys_certificate_action),
                tint = if (key.certificateOpenSsh.isNotBlank()) colors.accent else colors.textSecondary,
                buttonSize = 40.dp,
                iconSize = 19.dp,
                onClick = onCertificate,
            )
            DuduIconButton(
                icon = DuduIcon.Edit,
                contentDescription = stringResource(R.string.action_rename),
                tint = colors.textSecondary,
                buttonSize = 40.dp,
                iconSize = 19.dp,
                onClick = onRename,
            )
            DuduIconButton(
                icon = DuduIcon.Delete,
                contentDescription = stringResource(R.string.action_delete),
                tint = colors.error,
                buttonSize = 40.dp,
                iconSize = 19.dp,
                onClick = onDelete,
            )
        }
    }
}

@Composable
private fun keyAuditSummary(audit: KeyAuditReport): String? {
    if (audit.issues.isEmpty()) return null
    val parts =
        audit.issues.map { issue ->
            when (issue) {
                KeyAuditIssue.MissingPublicKey ->
                    stringResource(R.string.keys_audit_issue_no_public_key)
                KeyAuditIssue.LegacyDsa ->
                    stringResource(R.string.keys_audit_issue_dsa)
                KeyAuditIssue.RsaTooSmall ->
                    stringResource(R.string.keys_audit_issue_rsa_small, audit.rsaBits ?: 0)
                KeyAuditIssue.OldKey ->
                    stringResource(R.string.keys_audit_issue_old, audit.ageDays ?: 0L)
            }
        }
    return parts.joinToString(" · ")
}

@Composable
private fun KeyAuditDialog(
    items: List<KeyListItem>,
    onRotate: (Long) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = DuduColors.current
    val typography = DuduTypography.current
    DuduDialog(
        title = stringResource(R.string.keys_audit_title),
        confirmLabel = stringResource(R.string.action_close),
        onConfirm = onDismiss,
        onDismiss = onDismiss,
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
                    stringResource(R.string.keys_audit_empty),
                    style = typography.bodySmall,
                    color = colors.success,
                )
            }
            items.forEach { item ->
                Column(
                    modifier =
                        Modifier.fillMaxWidth()
                            .clip(DuduShapes.medium)
                            .background(colors.surfaceVariant)
                            .border(1.dp, colors.border, DuduShapes.medium)
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        DuduText(
                            item.key.name,
                            style = typography.label,
                            color = colors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        DuduButton(
                            onClick = { onRotate(item.key.id) },
                            variant = DuduButtonVariant.Outlined,
                            bracketed = true,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 3.dp),
                        ) {
                            DuduText(
                                stringResource(R.string.keys_audit_rotate),
                                style = typography.labelSmall,
                                color = colors.accent,
                            )
                        }
                    }
                    keyAuditSummary(item.audit)?.let { summary ->
                        DuduText(
                            summary,
                            style = typography.labelSmall,
                            color = colors.warning,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun InstallKeyDialog(
    item: KeyListItem,
    hosts: List<me.whynbnb.dudu.model.HostProfile>,
    onConfirm: (Long) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = DuduColors.current
    val typography = DuduTypography.current
    var selectedHostId by remember(item.key.id, hosts) {
        mutableStateOf(hosts.firstOrNull()?.id)
    }
    DuduDialog(
        title = stringResource(R.string.keys_install_title, item.key.name),
        confirmLabel = stringResource(R.string.keys_install_action),
        onConfirm = { selectedHostId?.let(onConfirm) },
        onDismiss = onDismiss,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            DuduText(
                stringResource(R.string.keys_install_hint),
                style = typography.bodySmall,
                color = colors.textMuted,
            )
            if (hosts.isEmpty()) {
                DuduText(
                    stringResource(R.string.keys_install_no_servers),
                    style = typography.bodySmall,
                    color = colors.textMuted,
                )
            } else {
                Column(
                    modifier =
                        Modifier.fillMaxWidth()
                            .heightIn(max = 280.dp)
                            .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    hosts.forEach { host ->
                        val selected = host.id == selectedHostId
                        DuduButton(
                            onClick = { selectedHostId = host.id },
                            variant =
                                if (selected) DuduButtonVariant.Filled
                                else DuduButtonVariant.Outlined,
                            bracketed = true,
                            modifier = Modifier.fillMaxWidth(),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(1.dp),
                            ) {
                                DuduText(
                                    host.name,
                                    style = typography.label,
                                    color = if (selected) colors.onAccent else colors.textPrimary,
                                )
                                DuduText(
                                    "${host.username}@${host.host}:${host.port}",
                                    style = typography.labelSmall,
                                    color =
                                        if (selected) colors.onAccent.copy(alpha = 0.8f)
                                        else colors.textMuted,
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
}

@Composable
private fun GenerateKeyDialog(onConfirm: (String, String) -> Unit, onDismiss: () -> Unit) {
    val typography = DuduTypography.current
    var name by remember { mutableStateOf("android-ed25519") }
    var usePassphrase by remember { mutableStateOf(false) }
    var passphrase by remember { mutableStateOf("") }
    DuduDialog(
        title = stringResource(R.string.keys_generate_title),
        confirmLabel = stringResource(R.string.action_generate),
        onConfirm = { onConfirm(name, if (usePassphrase) passphrase else "") },
        onDismiss = onDismiss,
    ) {
        Column {
            DuduTextField(
                value = name,
                onValueChange = { name = it },
                label = stringResource(R.string.field_name),
                singleLine = true,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                DuduText(
                    stringResource(R.string.keys_set_passphrase),
                    style = typography.label,
                )
                me.whynbnb.dudu.ui.components.DuduSwitch(
                    checked = usePassphrase,
                    onCheckedChange = {
                        usePassphrase = it
                        if (!it) passphrase = ""
                    },
                )
            }
            if (usePassphrase) {
                Spacer(modifier = Modifier.height(6.dp))
                DuduTextField(
                    value = passphrase,
                    onValueChange = { passphrase = it },
                    label = stringResource(R.string.field_passphrase),
                    singleLine = true,
                    visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(),
                    autoFocus = false,
                )
            }
        }
    }
}

@Composable
private fun ImportKeyDialog(onConfirm: (String, String, String) -> Unit, onDismiss: () -> Unit) {
    val typography = DuduTypography.current
    val colors = DuduColors.current
    val context = LocalContext.current
    var name by remember { mutableStateOf("imported-key") }
    var privateKey by remember { mutableStateOf("") }
    var usePassphrase by remember { mutableStateOf(false) }
    var passphrase by remember { mutableStateOf("") }

    val fileLauncher =
        rememberLauncherForActivityResult(contract = ActivityResultContracts.OpenDocument()) { uri
            ->
            if (uri == null) return@rememberLauncherForActivityResult
            val content =
                runCatching {
                        context.contentResolver.openInputStream(uri)?.bufferedReader()?.use {
                            it.readText()
                        }
                    }
                    .getOrNull()
            if (content.isNullOrBlank()) {
                Toast.makeText(
                    context,
                    context.getString(R.string.keys_import_read_failed),
                    Toast.LENGTH_SHORT,
                ).show()
            } else {
                privateKey = content
            }
        }

    DuduDialog(
        title = stringResource(R.string.keys_import),
        confirmLabel = stringResource(R.string.action_import),
        onConfirm = { onConfirm(name, privateKey, if (usePassphrase) passphrase else "") },
        onDismiss = onDismiss,
    ) {
        Column {
            DuduTextField(
                value = name,
                onValueChange = { name = it },
                label = stringResource(R.string.field_name),
                singleLine = true,
                autoFocus = false,
            )
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                DuduText(
                    stringResource(R.string.keys_private_key),
                    style = typography.labelSmall,
                    color = colors.textMuted,
                )
                DuduButton(
                    onClick = { fileLauncher.launch(arrayOf("*/*")) },
                    variant = DuduButtonVariant.Ghost,
                    bracketed = true,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                ) {
                    DuduText(
                        stringResource(R.string.keys_choose_file),
                        style = typography.labelSmall,
                        color = colors.accent,
                    )
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            DuduTextField(
                value = privateKey,
                onValueChange = { privateKey = it },
                label = stringResource(R.string.keys_private_key),
                placeholder = "-----BEGIN OPENSSH PRIVATE KEY-----",
                singleLine = false,
                showLabel = false,
                autoFocus = false,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                DuduText(
                    stringResource(R.string.keys_set_passphrase),
                    style = typography.label,
                )
                me.whynbnb.dudu.ui.components.DuduSwitch(
                    checked = usePassphrase,
                    onCheckedChange = {
                        usePassphrase = it
                        if (!it) passphrase = ""
                    },
                )
            }
            if (usePassphrase) {
                Spacer(modifier = Modifier.height(6.dp))
                DuduTextField(
                    value = passphrase,
                    onValueChange = { passphrase = it },
                    label = stringResource(R.string.field_passphrase),
                    singleLine = true,
                    visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(),
                    autoFocus = false,
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            DuduText(
                text =
                    stringResource(R.string.keys_import_hint),
                style = typography.bodySmall,
                color = colors.textMuted,
            )
        }
    }
}

@Composable
private fun CertificateDialog(
    key: SshKey,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val typography = DuduTypography.current
    val colors = DuduColors.current
    val context = LocalContext.current
    var certificate by remember(key.id) { mutableStateOf(key.certificateOpenSsh) }
    val certInfo = remember(certificate) { OpenSshCertificate.parseInfo(certificate) }
    val dateFormat = remember {
        java.text.SimpleDateFormat("yyyy-MM-dd HH:mm", java.util.Locale.getDefault())
    }
    val fileLauncher =
        rememberLauncherForActivityResult(contract = ActivityResultContracts.OpenDocument()) { uri ->
            if (uri == null) return@rememberLauncherForActivityResult
            val content =
                runCatching {
                        context.contentResolver.openInputStream(uri)?.bufferedReader()?.use {
                            it.readText()
                        }
                    }
                    .getOrNull()
            if (content.isNullOrBlank()) {
                Toast.makeText(
                    context,
                    context.getString(R.string.keys_import_read_failed),
                    Toast.LENGTH_SHORT,
                ).show()
            } else {
                certificate = content
            }
        }
    DuduDialog(
        title = stringResource(R.string.keys_certificate_title, key.name),
        confirmLabel = stringResource(R.string.action_save),
        onConfirm = { onConfirm(certificate) },
        onDismiss = onDismiss,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                DuduText(
                    stringResource(R.string.keys_certificate_label),
                    style = typography.labelSmall,
                    color = colors.textMuted,
                )
                DuduButton(
                    onClick = { fileLauncher.launch(arrayOf("*/*")) },
                    variant = DuduButtonVariant.Ghost,
                    bracketed = true,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                ) {
                    DuduText(
                        stringResource(R.string.keys_choose_file),
                        style = typography.labelSmall,
                        color = colors.accent,
                    )
                }
            }
            DuduTextField(
                value = certificate,
                onValueChange = { certificate = it },
                label = "",
                placeholder = "ssh-ed25519-cert-v01@openssh.com AAAA...",
                singleLine = false,
                showLabel = false,
                autoFocus = false,
                modifier = Modifier.fillMaxWidth(),
            )
            certInfo?.let { info ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp)
                        .background(colors.surface, me.whynbnb.dudu.ui.theme.DuduShapes.small)
                        .padding(8.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    DuduText(
                        "${info.keyType} · ${info.certType}",
                        style = typography.labelSmall,
                        color = colors.accent,
                    )
                    if (info.keyId.isNotBlank()) {
                        DuduText(
                            stringResource(R.string.keys_certificate_key_id, info.keyId),
                            style = typography.bodySmall,
                            color = colors.textSecondary,
                        )
                    }
                    if (info.principals.isNotEmpty()) {
                        DuduText(
                            stringResource(
                                R.string.keys_certificate_principals,
                                info.principals.joinToString(", "),
                            ),
                            style = typography.bodySmall,
                            color = colors.textSecondary,
                        )
                    }
                    val validity =
                        if (info.validBeforeEpochSeconds != null) {
                            val from =
                                dateFormat.format(
                                    java.util.Date(info.validAfterEpochSeconds * 1000L)
                                )
                            val until =
                                dateFormat.format(
                                    java.util.Date(info.validBeforeEpochSeconds * 1000L)
                                )
                            "$from → $until"
                        } else {
                            stringResource(R.string.keys_certificate_no_expiry)
                        }
                    DuduText(
                        stringResource(R.string.keys_certificate_validity, validity),
                        style = typography.bodySmall,
                        color = colors.textMuted,
                    )
                    if (info.isExpired()) {
                        DuduText(
                            stringResource(R.string.keys_certificate_expired),
                            style = typography.labelSmall,
                            color = colors.error,
                        )
                    } else if (info.isNotYetValid()) {
                        DuduText(
                            stringResource(R.string.keys_certificate_not_yet_valid),
                            style = typography.labelSmall,
                            color = colors.warning,
                        )
                    }
                }
            }
            DuduText(
                stringResource(R.string.keys_certificate_hint),
                style = typography.bodySmall,
                color = colors.textMuted,
            )
        }
    }
}

@Composable
private fun RenameKeyDialog(
    currentName: String,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var name by remember { mutableStateOf(currentName) }
    DuduDialog(
        title = stringResource(R.string.keys_rename_title),
        confirmLabel = stringResource(R.string.action_rename),
        onConfirm = { onConfirm(name) },
        onDismiss = onDismiss,
    ) {
        DuduTextField(
            value = name,
            onValueChange = { name = it },
            label = stringResource(R.string.field_name),
            singleLine = true,
        )
    }
}

@Composable
private fun DeleteKeyDialog(item: KeyListItem, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    val colors = DuduColors.current
    val typography = DuduTypography.current
    DuduDialog(
        title = stringResource(R.string.keys_delete_title),
        confirmLabel = stringResource(R.string.action_delete),
        onConfirm = onConfirm,
        onDismiss = onDismiss,
    ) {
        Column {
            DuduText(
                text = stringResource(R.string.keys_delete_confirm, item.key.name),
                style = typography.body,
            )
            if (item.usedByServers > 0) {
                Spacer(modifier = Modifier.height(8.dp))
                DuduText(
                    text =
                        pluralStringResource(
                            R.plurals.keys_delete_in_use,
                            item.usedByServers,
                            item.usedByServers,
                        ),
                    style = typography.bodySmall,
                    color = colors.warning,
                )
            }
        }
    }
}
