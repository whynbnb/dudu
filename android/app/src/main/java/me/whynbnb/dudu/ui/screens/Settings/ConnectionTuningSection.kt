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
) {
    val options = remember { listOf(3, 5, 8, 12) }
    val labels = remember(options) { options.associateWith { it.toString() } }
    val selected =
        options.minByOrNull { kotlin.math.abs(it - reconnectAttempts) }
            ?: SettingsRepository.DEFAULT_RECONNECT_MAX_ATTEMPTS
    SettingsGroup(title = stringResource(R.string.settings_connection_header)) {
        SettingsSwitchRow(
            title = stringResource(R.string.settings_ipv4_only),
            description = stringResource(R.string.settings_ipv4_only_hint),
            checked = ipv4Only,
            onCheckedChange = onIpv4OnlyChanged,
        )
        SettingsCustomRow(
            title = stringResource(R.string.settings_reconnect_attempts),
            description = stringResource(R.string.settings_reconnect_attempts_hint),
        ) {
            DuduSegmentedControl(
                options = options,
                labels = labels,
                selected = selected,
                onSelect = onReconnectAttemptsChanged,
            )
        }
    }
}
