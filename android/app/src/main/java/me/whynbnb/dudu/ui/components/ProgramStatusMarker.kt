package me.whynbnb.dudu.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import me.whynbnb.dudu.R
import me.whynbnb.dudu.plugin.api.ProgramState
import me.whynbnb.dudu.plugin.api.ProgramStatus
import me.whynbnb.dudu.service.terminal.ProgramIcons
import me.whynbnb.dudu.ui.theme.DuduColors
import me.whynbnb.dudu.ui.theme.DuduTypography

@Composable
fun ProgramStatusMarker(status: ProgramStatus?, showIcon: Boolean = true) {
    if (status == null) return
    val colors = DuduColors.current
    val (marker, color) =
        when (status.state) {
            ProgramState.Working -> (status.progress?.let { "$it%" } ?: "●") to colors.accent
            ProgramState.Blocked -> "!" to colors.warning
            ProgramState.Error -> "✗" to colors.error
            ProgramState.Done -> "✓" to colors.success
            ProgramState.Idle -> return
        }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
        ProgramIcons.forName(status.app)?.takeIf { showIcon }?.let { icon ->
            Image(
                painter = painterResource(icon.drawable),
                contentDescription = null,
                colorFilter = ColorFilter.tint(color),
                modifier = Modifier.size(12.dp),
            )
        }
        DuduText(marker, style = DuduTypography.current.labelSmall, color = color, maxLines = 1)
    }
}

@Composable
fun programStatusDescription(status: ProgramStatus?): String? =
    when (status?.state) {
        ProgramState.Working -> stringResource(R.string.program_status_a11y_working)
        ProgramState.Blocked -> stringResource(R.string.program_status_a11y_blocked)
        ProgramState.Error -> stringResource(R.string.program_status_a11y_error)
        ProgramState.Done -> stringResource(R.string.program_status_a11y_done)
        ProgramState.Idle, null -> null
    }
