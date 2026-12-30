package me.whynbnb.dudu.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.window.DialogProperties
import me.whynbnb.dudu.R
import me.whynbnb.dudu.service.terminal.HostKeyPrompt
import me.whynbnb.dudu.ui.theme.DuduTypography

@Composable
fun HostKeyPromptDialog(prompt: HostKeyPrompt, onDecision: (Boolean) -> Unit) {
    val context = LocalContext.current
    DuduDialog(
        onDismiss = { onDecision(false) },
        title = stringResource(R.string.terminal_hostkey_title),
        confirmLabel = stringResource(R.string.action_accept),
        dismissLabel = stringResource(R.string.action_reject),
        onConfirm = { onDecision(true) },
        properties = DialogProperties(
            dismissOnBackPress = false,
            dismissOnClickOutside = false,
        ),
    ) {
        val previous = prompt.previousFingerprint
        val message = buildString {
            append(context.getString(R.string.terminal_hostkey_host, prompt.host, prompt.port.toString()))
            append('\n')
            append(context.getString(R.string.terminal_hostkey_algorithm, prompt.algorithm))
            append('\n')
            if (previous != null) {
                append(context.getString(R.string.terminal_hostkey_changed_warning))
                append('\n')
                append(context.getString(R.string.terminal_hostkey_old, previous))
                append('\n')
            }
            append(context.getString(R.string.terminal_hostkey_new, prompt.fingerprint))
        }
        DuduText(message, style = DuduTypography.current.body)
    }
}
