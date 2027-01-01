package me.whynbnb.dudu.ui.screens.Terminal

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import me.whynbnb.dudu.R
import me.whynbnb.dudu.plugin.api.ProgramState
import me.whynbnb.dudu.service.terminal.AgentAttentionItem
import me.whynbnb.dudu.ui.components.DuduButton
import me.whynbnb.dudu.ui.components.DuduButtonVariant
import me.whynbnb.dudu.ui.components.DuduText
import me.whynbnb.dudu.ui.components.ProgramStatusMarker
import me.whynbnb.dudu.ui.components.programStatusDescription
import me.whynbnb.dudu.ui.theme.DuduColors
import me.whynbnb.dudu.ui.theme.DuduShapes
import me.whynbnb.dudu.ui.theme.DuduTypography

@Composable
internal fun AgentInboxOverlay(
    items: List<AgentAttentionItem>,
    onOpenTab: (String) -> Unit,
    onSendInput: (String, String) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = DuduColors.current
    val typography = DuduTypography.current
    Box(
        modifier =
            Modifier.fillMaxSize()
                .background(colors.background.copy(alpha = 0.86f))
                .clickable(onClick = onDismiss),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier =
                Modifier.padding(horizontal = 16.dp)
                    .widthIn(max = 520.dp)
                    .fillMaxWidth()
                    .clip(DuduShapes.dialog)
                    .background(colors.surface, DuduShapes.dialog)
                    .border(1.dp, colors.border, DuduShapes.dialog)
                    .clickable(enabled = false) {}
                    .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                DuduText(
                    text = stringResource(R.string.agent_inbox_title),
                    style = typography.title,
                    modifier = Modifier.weight(1f),
                )
                DuduButton(
                    onClick = onDismiss,
                    variant = DuduButtonVariant.Ghost,
                    bracketed = true,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 3.dp),
                ) {
                    DuduText(
                        stringResource(R.string.agent_inbox_close),
                        style = typography.labelSmall,
                        color = colors.textMuted,
                    )
                }
            }
            if (items.isEmpty()) {
                DuduText(
                    text = stringResource(R.string.agent_inbox_empty),
                    style = typography.bodySmall,
                    color = colors.textMuted,
                )
            } else {
                Column(
                    modifier =
                        Modifier.fillMaxWidth()
                            .heightIn(max = 420.dp)
                            .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    items.forEach { item ->
                        AgentInboxRow(
                            item = item,
                            onOpen = { onOpenTab(item.tabId) },
                            onEnter = { onSendInput(item.tabId, "\r") },
                            onEscape = { onSendInput(item.tabId, "\u001b") },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AgentInboxRow(
    item: AgentAttentionItem,
    onOpen: () -> Unit,
    onEnter: () -> Unit,
    onEscape: () -> Unit,
) {
    val colors = DuduColors.current
    val typography = DuduTypography.current
    val stateColor =
        when (item.status.state) {
            ProgramState.Blocked -> colors.warning
            ProgramState.Error -> colors.error
            ProgramState.Done -> colors.success
            else -> colors.accent
        }
    Column(
        modifier =
            Modifier.fillMaxWidth()
                .clip(DuduShapes.medium)
                .background(colors.surfaceVariant)
                .border(1.dp, colors.border, DuduShapes.medium)
                .clickable(onClick = onOpen)
                .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            ProgramStatusMarker(status = item.status)
            DuduText(
                text = item.label,
                style = typography.label,
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            programStatusDescription(item.status)?.let { description ->
                DuduText(
                    text = description,
                    style = typography.labelSmall,
                    color = stateColor,
                    maxLines = 1,
                )
            }
        }
        val detail =
            item.status.message?.takeIf { it.isNotBlank() }
                ?: item.status.title?.takeIf { it.isNotBlank() }
                ?: item.status.app
        if (!detail.isNullOrBlank()) {
            DuduText(
                text = detail,
                style = typography.bodySmall,
                color = colors.textSecondary,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (item.hostLabel.isNotBlank() && item.hostLabel != item.label) {
            DuduText(
                text = item.hostLabel,
                style = typography.labelSmall,
                color = colors.textMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            DuduButton(
                onClick = onOpen,
                variant = DuduButtonVariant.Ghost,
                bracketed = true,
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 3.dp),
            ) {
                DuduText(
                    stringResource(R.string.agent_inbox_open),
                    style = typography.labelSmall,
                    color = colors.accent,
                )
            }
            DuduButton(
                onClick = onEnter,
                variant = DuduButtonVariant.Ghost,
                bracketed = true,
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 3.dp),
            ) {
                DuduText(
                    stringResource(R.string.notification_action_send_enter),
                    style = typography.labelSmall,
                    color = colors.textSecondary,
                )
            }
            DuduButton(
                onClick = onEscape,
                variant = DuduButtonVariant.Ghost,
                bracketed = true,
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 3.dp),
            ) {
                DuduText(
                    stringResource(R.string.notification_action_send_escape),
                    style = typography.labelSmall,
                    color = colors.textSecondary,
                )
            }
        }
    }
}
