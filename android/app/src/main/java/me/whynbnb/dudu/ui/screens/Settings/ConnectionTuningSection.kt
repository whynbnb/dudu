package me.whynbnb.dudu.ui.screens.Settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.res.stringResource
import me.whynbnb.dudu.R
import me.whynbnb.dudu.data.repository.SettingsRepository
import me.whynbnb.dudu.ui.components.DuduSegmentedControl

@Composable
internal fun ConnectionTuningSection(
    ipv4Only: Boolean,
    onIpv4OnlyChanged: (Boolean) -> Unit,
    reconnectAttempts: Int,
    onReconnectAttemptsChanged: (Int) -> Unit,
    keepaliveSeconds: Int = SettingsRepository.DEFAULT_SSH_KEEPALIVE_SECONDS,
    onKeepaliveSecondsChanged: (Int) -> Unit = {},
) {
    val options = remember { listOf(3, 5, 8, 12) }
    val labels = remember(options) { options.associateWith { it.toString() } }
    val selected =
        options.minByOrNull { kotlin.math.abs(it - reconnectAttempts) }
            ?: SettingsRepository.DEFAULT_RECONNECT_MAX_ATTEMPTS
    val keepaliveOptions = remember { listOf(0, 15, 30, 60) }
    val offLabel = stringResource(R.string.settings_ssh_keepalive_off)
    val keepaliveLabels =
        keepaliveOptions.associateWith { seconds ->
            if (seconds == 0) offLabel
            else stringResource(R.string.settings_ssh_keepalive_seconds, seconds)
        }
    val keepaliveSelected =
        keepaliveOptions.minByOrNull { kotlin.math.abs(it - keepaliveSeconds) }
            ?: SettingsRepository.DEFAULT_SSH_KEEPALIVE_SECONDS
    SettingsGroup(title = stringResource(R.string.settings_connection_header)) {
        SettingsSwitchRow(
            title = stringResource(R.string.settings_ipv4_only),
            description = stringResource(R.string.settings_ipv4_only_hint),
            checked = ipv4Only,
            onCheckedChange = onIpv4OnlyChanged,
            onReset = if (ipv4Only) {
                { onIpv4OnlyChanged(false) }
            } else {
                null
            },
        )
        SettingsCustomRow(
            title = stringResource(R.string.settings_reconnect_attempts),
            description = stringResource(R.string.settings_reconnect_attempts_hint),
            onReset =
                if (reconnectAttempts != SettingsRepository.DEFAULT_RECONNECT_MAX_ATTEMPTS) {
                    {
                        onReconnectAttemptsChanged(
                            SettingsRepository.DEFAULT_RECONNECT_MAX_ATTEMPTS,
                        )
                    }
                } else {
                    null
                },
        ) {
            DuduSegmentedControl(
                options = options,
                labels = labels,
                selected = selected,
                onSelect = onReconnectAttemptsChanged,
            )
        }
        SettingsCustomRow(
            title = stringResource(R.string.settings_ssh_keepalive),
            description = stringResource(R.string.settings_ssh_keepalive_hint),
            onReset =
                if (keepaliveSeconds != SettingsRepository.DEFAULT_SSH_KEEPALIVE_SECONDS) {
                    {
                        onKeepaliveSecondsChanged(
                            SettingsRepository.DEFAULT_SSH_KEEPALIVE_SECONDS,
                        )
                    }
                } else {
                    null
                },
        ) {
            DuduSegmentedControl(
                options = keepaliveOptions,
                labels = keepaliveLabels,
                selected = keepaliveSelected,
                onSelect = onKeepaliveSecondsChanged,
            )
        }
    }
}
