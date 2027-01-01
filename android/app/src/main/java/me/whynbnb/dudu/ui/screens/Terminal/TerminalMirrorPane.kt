package me.whynbnb.dudu.ui.screens.Terminal

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import me.whynbnb.dudu.R
import me.whynbnb.dudu.service.terminal.TabSession
import me.whynbnb.dudu.ui.components.DuduButton
import me.whynbnb.dudu.ui.components.DuduButtonVariant
import me.whynbnb.dudu.ui.components.DuduIcon
import me.whynbnb.dudu.ui.components.DuduText
import me.whynbnb.dudu.ui.terminal.TerminalCanvas
import me.whynbnb.dudu.ui.theme.DuduColors
import me.whynbnb.dudu.ui.theme.DuduTypography
import me.whynbnb.dudu.ui.theme.GhosttyTheme

/**
 * Read-only companion pane for tablet split view. Tapping switches the active tab and swaps the
 * panes, so keyboard input always goes to the focused terminal.
 */
@Composable
internal fun TerminalMirrorPane(
    tab: TabSession,
    label: String,
    ghosttyTheme: GhosttyTheme?,
    fontSizeSp: Float,
    onTap: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = DuduColors.current
    val typography = DuduTypography.current
    val liveState by tab.sessionState.collectAsStateWithLifecycle()
    val colorTag by tab.colorTag.collectAsStateWithLifecycle()
    val pinned by tab.pinned.collectAsStateWithLifecycle()
    val snapshot = liveState.snapshot
    Box(modifier = modifier.background(colors.background)) {
        if (snapshot != null) {
            TerminalCanvas(
                snapshot = snapshot,
                modifier = Modifier.fillMaxSize().clickable(onClick = onTap),
                fontSizeSp = fontSizeSp,
                fitSnapshotToCanvas = true,
                enableGestures = false,
                cursorColor = ghosttyTheme?.cursorColor ?: Color.White.copy(alpha = 0.28f),
                cursorTextColor = ghosttyTheme?.cursorText,
                terminalHandle = liveState.handle,
                onTap = onTap,
            )
        } else {
            Box(
                modifier = Modifier.fillMaxSize().clickable(onClick = onTap),
                contentAlignment = Alignment.Center,
            ) {
                DuduText(
                    text = stringResource(R.string.terminal_split_waiting),
                    style = typography.bodySmall,
                    color = colors.textMuted,
                )
            }
        }
        Row(
            modifier =
                Modifier.fillMaxWidth()
                    .background(colors.surface.copy(alpha = 0.86f))
                    .border(1.dp, colors.border.copy(alpha = 0.5f))
                    .clickable(onClick = onTap)
                    .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            colorTag?.let { tag ->
                Box(
                    modifier =
                        Modifier.size(7.dp)
                            .clip(CircleShape)
                            .background(tabColorTagColor(tag, colors))
                )
            }
            if (pinned) {
                DuduIcon(icon = DuduIcon.Pin, color = colors.accent, size = 12.dp)
            }
            DuduText(
                text = label,
                style = typography.labelSmall,
                color = colors.accent,
                maxLines = 1,
                modifier = Modifier.weight(1f),
            )
            DuduText(
                text = stringResource(R.string.terminal_split_tap_to_switch),
                style = typography.labelSmall,
                color = colors.textMuted,
                maxLines = 1,
            )
            DuduButton(
                onClick = onClose,
                variant = DuduButtonVariant.Ghost,
                bracketed = true,
                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 1.dp),
                contentDescription = stringResource(R.string.terminal_split_close),
            ) {
                DuduText(
                    text = "\u00D7",
                    style = typography.labelSmall,
                    color = colors.textMuted,
                )
            }
        }
    }
}
