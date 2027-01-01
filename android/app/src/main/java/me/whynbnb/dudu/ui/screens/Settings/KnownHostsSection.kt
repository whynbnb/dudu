package me.whynbnb.dudu.ui.screens.Settings

import android.content.Context
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import me.whynbnb.dudu.R
import me.whynbnb.dudu.service.ssh.HostKeyStore
import me.whynbnb.dudu.service.ssh.KnownHostsImporter
import me.whynbnb.dudu.ui.components.DuduButton
import me.whynbnb.dudu.ui.components.DuduButtonVariant
import me.whynbnb.dudu.ui.components.DuduDialog
import me.whynbnb.dudu.ui.components.DuduIcon
import me.whynbnb.dudu.ui.components.DuduIconButton
import me.whynbnb.dudu.ui.components.DuduText
import me.whynbnb.dudu.ui.theme.DuduColors
import me.whynbnb.dudu.ui.theme.DuduTypography
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
internal fun KnownHostsDialog(visible: Boolean, onDismiss: () -> Unit) {
    if (!visible) return
    val context = LocalContext.current
    val store = remember(context) {
        HostKeyStore(context.getSharedPreferences(HostKeyStore.PREFS_NAME, Context.MODE_PRIVATE))
    }
    var entries by remember { mutableStateOf(store.list()) }
    val colors = DuduColors.current
    val typography = DuduTypography.current
    val scope = rememberCoroutineScope()
    val importLauncher =
        rememberLauncherForActivityResult(contract = ActivityResultContracts.OpenDocument()) { uri ->
            if (uri == null) return@rememberLauncherForActivityResult
            scope.launch {
                val imported =
                    withContext(Dispatchers.IO) {
                        runCatching {
                            val text =
                                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use {
                                    it.readText()
                                } ?: return@runCatching null
                            val parsed = KnownHostsImporter.parse(text)
                            parsed.forEach {
                                store.saveKey(it.host, it.port, it.algorithm, it.keyBytes)
                            }
                            parsed.size
                        }.getOrNull()
                    }
                if (imported == null) {
                    Toast.makeText(
                        context,
                        context.getString(R.string.known_hosts_import_failed),
                        Toast.LENGTH_SHORT,
                    ).show()
                } else {
                    entries = store.list()
                    val message =
                        if (imported > 0) {
                            context.getString(R.string.known_hosts_import_done, imported)
                        } else {
                            context.getString(R.string.known_hosts_import_none)
                        }
                    Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
                }
            }
        }
    DuduDialog(
        title = stringResource(R.string.settings_known_hosts_title),
        confirmLabel = stringResource(R.string.action_close),
        onConfirm = onDismiss,
        onDismiss = onDismiss,
        showDismiss = false,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
            ) {
                DuduButton(
                    onClick = { importLauncher.launch(arrayOf("*/*")) },
                    variant = DuduButtonVariant.Ghost,
                    bracketed = true,
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(
                        horizontal = 10.dp,
                        vertical = 5.dp,
                    ),
                ) {
                    DuduText(
                        stringResource(R.string.known_hosts_import),
                        style = typography.labelSmall,
                        color = colors.accent,
                    )
                }
            }
            if (entries.isEmpty()) {
                DuduText(
                    stringResource(R.string.known_hosts_empty),
                    style = typography.bodySmall,
                    color = colors.textMuted,
                )
            } else {
                DuduText(
                    stringResource(R.string.known_hosts_hint),
                    style = typography.bodySmall,
                    color = colors.textMuted,
                )
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().heightIn(max = 340.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    items(entries, key = { "${it.host}:${it.port}:${it.algorithm}" }) { entry ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                DuduText(
                                    text = if (entry.port == 22) entry.host else "${entry.host}:${entry.port}",
                                    style = typography.label,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                DuduText(
                                    text = "${entry.algorithm} · ${entry.fingerprint}",
                                    style = typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                                    color = colors.textMuted,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            DuduIconButton(
                                icon = DuduIcon.Delete,
                                contentDescription = stringResource(R.string.known_hosts_remove),
                                tint = colors.error,
                                buttonSize = 34.dp,
                                iconSize = 18.dp,
                                onClick = {
                                    store.delete(entry)
                                    entries = store.list()
                                    Toast.makeText(
                                        context,
                                        context.getString(R.string.known_hosts_removed, entry.host),
                                        Toast.LENGTH_SHORT,
                                    ).show()
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}
