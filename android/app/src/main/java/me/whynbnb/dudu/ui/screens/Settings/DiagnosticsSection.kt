package me.whynbnb.dudu.ui.screens.Settings

import android.content.Intent
import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.core.content.FileProvider
import me.whynbnb.dudu.R
import me.whynbnb.dudu.service.logging.DiagnosticLog

@Composable
internal fun DiagnosticsSection(
    enabled: Boolean,
    onEnabledChanged: (Boolean) -> Unit,
) {
    val context = LocalContext.current
    SettingsGroup(title = stringResource(R.string.settings_diagnostics_header)) {
        SettingsSwitchRow(
            title = stringResource(R.string.settings_diagnostic_logging),
            description = stringResource(R.string.settings_diagnostic_logging_hint),
            checked = enabled,
            onCheckedChange = onEnabledChanged,
        )
        SettingsActionRow(
            title = stringResource(R.string.settings_diagnostic_log_share),
            description = stringResource(R.string.settings_diagnostic_log_share_hint),
            actionLabel = stringResource(R.string.action_export),
            onAction = {
                val text = DiagnosticLog.read(context)
                if (text.isBlank()) {
                    Toast.makeText(
                        context,
                        context.getString(R.string.settings_diagnostic_log_empty),
                        Toast.LENGTH_SHORT,
                    ).show()
                } else {
                    runCatching {
                        val cacheFile =
                            java.io.File(context.cacheDir, "dudu-diagnostic.log").apply {
                                writeText(text)
                            }
                        val uri =
                            FileProvider.getUriForFile(
                                context,
                                "${context.packageName}.fileprovider",
                                cacheFile,
                            )
                        val share =
                            Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_STREAM, uri)
                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            }
                        context.startActivity(
                            Intent.createChooser(
                                share,
                                context.getString(R.string.settings_diagnostic_log_share_title),
                            )
                        )
                    }.onFailure {
                        Toast.makeText(
                            context,
                            context.getString(R.string.settings_diagnostic_log_share_failed),
                            Toast.LENGTH_SHORT,
                        ).show()
                    }
                }
            },
        )
        SettingsActionRow(
            title = stringResource(R.string.settings_diagnostic_log_clear),
            description = stringResource(R.string.settings_diagnostic_log_clear_hint),
            actionLabel = stringResource(R.string.action_clear),
            actionColor = me.whynbnb.dudu.ui.theme.DuduColors.current.error,
            onAction = {
                DiagnosticLog.clear(context)
                Toast.makeText(
                    context,
                    context.getString(R.string.settings_diagnostic_log_cleared),
                    Toast.LENGTH_SHORT,
                ).show()
            },
        )
    }
}
