package me.whynbnb.dudu.ui.screens.Settings

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import me.whynbnb.dudu.R
import me.whynbnb.dudu.data.db.AppDatabase
import me.whynbnb.dudu.data.repository.HostRepository
import me.whynbnb.dudu.service.ssh.HostFileImporter
import me.whynbnb.dudu.service.ssh.SshConfigImportPlanner
import me.whynbnb.dudu.service.ssh.SshConfigImporter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
internal fun SshConfigImportSection() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val launcher =
        rememberLauncherForActivityResult(contract = ActivityResultContracts.OpenDocument()) { uri ->
            if (uri == null) return@rememberLauncherForActivityResult
            scope.launch {
                val result =
                    withContext(Dispatchers.IO) {
                        runCatching {
                            val text =
                                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use {
                                    it.readText()
                                } ?: return@runCatching 0 to 0
                            val parsed = SshConfigImporter.parse(text)
                            if (parsed.isEmpty()) return@runCatching 0 to 0
                            val hostRepository =
                                HostRepository(AppDatabase.getInstance(context).hostProfileDao())
                            SshConfigImportPlanner(
                                    hostRepository = hostRepository,
                                    parsed = parsed,
                                    existing = hostRepository.getAll(),
                                )
                                .run()
                        }
                    }
                val (imported, skipped) = result.getOrDefault(0 to 0)
                val message =
                    if (!result.isSuccess) {
                        context.getString(R.string.settings_import_ssh_config_failed)
                    } else if (imported == 0) {
                        if (skipped > 0) {
                            context.getString(R.string.settings_import_ssh_config_none, skipped)
                        } else {
                            context.getString(R.string.settings_import_ssh_config_empty)
                        }
                    } else {
                        context.getString(R.string.settings_import_ssh_config_done, imported, skipped)
                    }
                Toast.makeText(context, message, Toast.LENGTH_LONG).show()
            }
        }
    val hostFileLauncher =
        rememberLauncherForActivityResult(contract = ActivityResultContracts.OpenDocument()) { uri ->
            if (uri == null) return@rememberLauncherForActivityResult
            scope.launch {
                val result =
                    withContext(Dispatchers.IO) {
                        runCatching {
                            val text =
                                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use {
                                    it.readText()
                                } ?: return@runCatching 0 to 0
                            val parsed = HostFileImporter.import(text)
                            if (parsed.isEmpty()) return@runCatching 0 to 0
                            val hostRepository =
                                HostRepository(AppDatabase.getInstance(context).hostProfileDao())
                            SshConfigImportPlanner(
                                    hostRepository = hostRepository,
                                    parsed = parsed,
                                    existing = hostRepository.getAll(),
                                )
                                .run()
                        }
                    }
                val (imported, skipped) = result.getOrDefault(0 to 0)
                val message =
                    if (!result.isSuccess) {
                        context.getString(R.string.settings_import_ssh_config_failed)
                    } else if (imported == 0) {
                        if (skipped > 0) {
                            context.getString(R.string.settings_import_ssh_config_none, skipped)
                        } else {
                            context.getString(R.string.settings_import_ssh_config_empty)
                        }
                    } else {
                        context.getString(R.string.settings_import_ssh_config_done, imported, skipped)
                    }
                Toast.makeText(context, message, Toast.LENGTH_LONG).show()
            }
        }
    SettingsGroup(
        title = stringResource(R.string.settings_import_header),
        badge = stringResource(R.string.settings_advanced_badge),
    ) {
        SettingsActionRow(
            title = stringResource(R.string.settings_import_ssh_config_title),
            description = stringResource(R.string.settings_import_ssh_config_hint),
            actionLabel = stringResource(R.string.action_import),
            onAction = { launcher.launch(arrayOf("*/*")) },
        )
        SettingsActionRow(
            title = stringResource(R.string.settings_import_host_file_title),
            description = stringResource(R.string.settings_import_host_file_hint),
            actionLabel = stringResource(R.string.action_import),
            onAction = { hostFileLauncher.launch(arrayOf("*/*")) },
        )
    }
}
