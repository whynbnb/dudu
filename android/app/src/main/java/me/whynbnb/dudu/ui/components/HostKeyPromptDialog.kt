package me.whynbnb.dudu.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import me.whynbnb.dudu.R
import me.whynbnb.dudu.service.terminal.HostKeyPrompt
import me.whynbnb.dudu.ui.theme.DuduColors
import me.whynbnb.dudu.ui.theme.DuduShapes
import me.whynbnb.dudu.ui.theme.DuduTypography

@Composable
fun HostKeyPromptDialog(prompt: HostKeyPrompt, onDecision: (Boolean) -> Unit) {
    val context = LocalContext.current
    val colors = DuduColors.current
    val typography = DuduTypography.current
    val previous = prompt.previousFingerprint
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
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            DuduText(
                context.getString(R.string.terminal_hostkey_host, prompt.host, prompt.port.toString()),
                style = typography.body,
            )
            DuduText(
                context.getString(R.string.terminal_hostkey_algorithm, prompt.algorithm),
                style = typography.bodySmall,
                color = colors.textMuted,
            )
            if (previous != null) {
                DuduText(
                    context.getString(R.string.terminal_hostkey_changed_warning),
                    style = typography.label,
                    color = colors.error,
                )
                FingerprintBox(
                    label = stringResource(R.string.terminal_hostkey_old_label),
                    fingerprint = previous,
                    accentColor = colors.error,
                )
            }
            FingerprintBox(
                label = stringResource(R.string.terminal_hostkey_new_label),
                fingerprint = prompt.fingerprint,
                accentColor = if (previous != null) colors.warning else colors.accent,
            )
            if (previous != null) {
                DuduText(
                    context.getString(R.string.terminal_hostkey_changed_hint),
                    style = typography.bodySmall,
                    color = colors.textMuted,
                )
            }
        }
    }
}

@Composable
private fun FingerprintBox(
    label: String,
    fingerprint: String,
    accentColor: androidx.compose.ui.graphics.Color,
) {
    val colors = DuduColors.current
    val typography = DuduTypography.current
    Column(
        modifier =
            Modifier.fillMaxWidth()
                .clip(DuduShapes.medium)
                .background(colors.surfaceVariant)
                .border(1.dp, accentColor.copy(alpha = 0.55f), DuduShapes.medium)
                .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        DuduText(
            text = label,
            style = typography.labelSmall,
            color = accentColor,
        )
        DuduText(
            text = fingerprint,
            style = typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
            color = colors.textPrimary,
        )
    }
}
