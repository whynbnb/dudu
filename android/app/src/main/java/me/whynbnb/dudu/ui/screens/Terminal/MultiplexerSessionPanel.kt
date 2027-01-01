package me.whynbnb.dudu.ui.screens.Terminal

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import me.whynbnb.dudu.R
import me.whynbnb.dudu.plugin.api.RemoteMultiplexerSession
import me.whynbnb.dudu.ui.components.DuduButton
import me.whynbnb.dudu.ui.components.DuduButtonVariant
import me.whynbnb.dudu.ui.components.DuduText
import me.whynbnb.dudu.ui.theme.DuduColors
import me.whynbnb.dudu.ui.theme.DuduShapes
import me.whynbnb.dudu.ui.theme.DuduTypography

@Composable
fun MultiplexerSessionPanel(
    sessions: List<RemoteMultiplexerSession>,
    loading: Boolean,
    error: String?,
    onRefresh: () -> Unit,
    onNew: () -> Unit,
    onAttach: (String) -> Unit,
    onDismiss: () -> Unit,
    activeSessionName: String? = null,
    modifier: Modifier = Modifier,
) {
    val colors = DuduColors.current
    val typography = DuduTypography.current
    val visibleSessions = if (loading) emptyList() else sessions

    Column(modifier = modifier.fillMaxWidth()) {
        Box(modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                DuduText(
                    stringResource(R.string.mux_sessions),
                    style = typography.body,
                    color = colors.textSecondary,
                )
                Spacer(modifier = Modifier.weight(1f))
                if (loading) {
                    DuduText("…", style = typography.labelSmall, color = colors.textMuted)
                } else {
                    DuduText("${visibleSessions.size}", style = typography.labelSmall, color = colors.textMuted)
                }
            }
        }
        if (error != null) {
            DuduText(
                error,
                style = typography.labelSmall,
                color = colors.error,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
            )
        }
        if (visibleSessions.isNotEmpty()) {
            LazyColumn(modifier = Modifier.fillMaxWidth().weight(1f, fill = false)) {
                items(visibleSessions) { session ->
                    MultiplexerSessionRow(
                        session = session,
                        active = session.name == activeSessionName,
                        onAttach = {
                            onAttach(session.name)
                            onDismiss()
                        },
                    )
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            DuduButton(
                onClick = onRefresh,
                variant = DuduButtonVariant.Ghost,
                bracketed = true,
                borderColor = colors.textMuted,
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
            ) {
                DuduText(stringResource(R.string.mux_refresh), style = typography.labelSmall, color = colors.textMuted)
            }
            DuduButton(
                onClick = {
                    onNew()
                    onDismiss()
                },
                variant = DuduButtonVariant.Ghost,
                bracketed = true,
                borderColor = colors.textMuted,
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
            ) {
                DuduText(stringResource(R.string.mux_new), style = typography.labelSmall, color = colors.textMuted)
            }
        }
    }
}

@Composable
private fun MultiplexerSessionRow(
    session: RemoteMultiplexerSession,
    active: Boolean,
    onAttach: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = DuduColors.current
    val typography = DuduTypography.current

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 2.dp)
            .clip(DuduShapes.small)
            .border(
                1.dp,
                if (active) colors.accent.copy(alpha = 0.75f)
                else colors.border.copy(alpha = if (session.attached) 0.65f else 0.35f),
                DuduShapes.small,
            )
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .background(if (session.attached) colors.success else Color.Transparent),
        )
        DuduText(
            session.name,
            style = typography.body,
            color = colors.textPrimary,
            modifier = Modifier.weight(1f),
        )
        if (active) {
            DuduText(stringResource(R.string.mux_current), style = typography.labelSmall, color = colors.accent)
        } else if (session.attached) {
            DuduText(stringResource(R.string.mux_attached), style = typography.labelSmall, color = colors.textMuted)
        }
        if (!active) {
            DuduButton(
                onClick = onAttach,
                modifier = Modifier.defaultMinSize(minHeight = 48.dp, minWidth = 48.dp),
                variant = DuduButtonVariant.Ghost,
                bracketed = true,
                borderColor = colors.textMuted,
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
            ) {
                DuduText(stringResource(R.string.mux_attach), style = typography.labelSmall, color = colors.accent)
            }
        }
    }
}
