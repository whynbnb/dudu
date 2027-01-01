package me.whynbnb.dudu.ui.screens.Terminal

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import me.whynbnb.dudu.R
import me.whynbnb.dudu.ui.components.DuduButton
import me.whynbnb.dudu.ui.components.DuduButtonVariant
import me.whynbnb.dudu.ui.components.DuduText
import me.whynbnb.dudu.ui.theme.DuduColors
import me.whynbnb.dudu.ui.theme.DuduTypography

@Composable
internal fun TerminalEmptyTabsMessage(onNewConnection: () -> Unit) {
    val colors = DuduColors.current
    val typography = DuduTypography.current
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        DuduText(
            stringResource(R.string.tabs_empty),
            style = typography.body,
            color = colors.textMuted,
        )
        Spacer(modifier = Modifier.height(12.dp))
        DuduButton(
            onClick = onNewConnection,
            modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp),
            variant = DuduButtonVariant.Outlined,
            bracketed = true,
        ) {
            DuduText(
                stringResource(R.string.tabs_new_connection_row),
                style = typography.label,
                color = colors.accent,
            )
        }
    }
}

@Composable
internal fun TerminalDisconnectedContent(
    isStrip: Boolean,
    tabPlacement: TerminalTabPlacement,
    tabStrip: @Composable () -> Unit,
    verticalTabStrip: @Composable () -> Unit,
    errorMessage: String?,
    isMultiplexerPreflight: Boolean,
    dismissMultiplexerLabel: String,
    showEmptyTabs: Boolean,
    onNewConnection: () -> Unit,
    onRetryMultiplexer: () -> Unit,
    onConnectWithoutMultiplexer: () -> Unit,
    onBack: () -> Unit,
    onReconnect: () -> Unit,
    onShareDiagnostics: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val body: @Composable () -> Unit = {
        when {
            errorMessage != null ->
                TerminalRecoveryActions(
                    message = errorMessage,
                    isError = true,
                    isMultiplexerPreflight = isMultiplexerPreflight,
                    dismissMultiplexerLabel = dismissMultiplexerLabel,
                    onRetryMultiplexer = onRetryMultiplexer,
                    onConnectWithoutMultiplexer = onConnectWithoutMultiplexer,
                    onBack = onBack,
                    onReconnect = onReconnect,
                    onShareDiagnostics = onShareDiagnostics,
                )
            showEmptyTabs -> TerminalEmptyTabsMessage(onNewConnection)
            else ->
                TerminalRecoveryActions(
                    message = stringResource(R.string.terminal_session_ended),
                    isError = false,
                    isMultiplexerPreflight = false,
                    dismissMultiplexerLabel = dismissMultiplexerLabel,
                    onRetryMultiplexer = onRetryMultiplexer,
                    onConnectWithoutMultiplexer = onConnectWithoutMultiplexer,
                    onBack = onBack,
                    onReconnect = onReconnect,
                )
        }
    }
    if (isStrip) {
        TerminalStripScaffold(
            placement = tabPlacement,
            tabStrip = tabStrip,
            verticalTabStrip = verticalTabStrip,
            modifier = modifier,
        ) { contentModifier ->
            Box(modifier = contentModifier, contentAlignment = Alignment.Center) { body() }
        }
    } else {
        Column(
            modifier = modifier.fillMaxSize().padding(16.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            body()
        }
    }
}

@Composable
internal fun TerminalConnectingContent(
    isStrip: Boolean,
    tabPlacement: TerminalTabPlacement,
    tabStrip: @Composable () -> Unit,
    verticalTabStrip: @Composable () -> Unit,
    hostLabel: String,
    modifier: Modifier = Modifier,
) {
    val typography = DuduTypography.current
    val message = @Composable {
        DuduText(
            stringResource(R.string.terminal_connecting_to, hostLabel),
            style = typography.body,
        )
    }
    if (isStrip) {
        TerminalStripScaffold(
            placement = tabPlacement,
            tabStrip = tabStrip,
            verticalTabStrip = verticalTabStrip,
            modifier = modifier,
        ) { contentModifier ->
            Box(modifier = contentModifier, contentAlignment = Alignment.Center) { message() }
        }
    } else {
        Column(
            modifier = modifier.fillMaxSize().padding(16.dp),
            verticalArrangement = Arrangement.Center,
        ) {
            message()
        }
    }
}

@Composable
internal fun TerminalPreparingContent(
    isStrip: Boolean,
    tabPlacement: TerminalTabPlacement,
    tabStrip: @Composable () -> Unit,
    verticalTabStrip: @Composable () -> Unit,
    isReconnecting: Boolean,
    hostForMessage: String,
    modifier: Modifier = Modifier,
) {
    val typography = DuduTypography.current
    val message = @Composable {
        val text =
            if (isReconnecting) {
                stringResource(R.string.terminal_reconnecting_to, hostForMessage)
            } else {
                stringResource(R.string.terminal_preparing)
            }
        DuduText(text, style = typography.body)
    }
    if (isStrip) {
        TerminalStripScaffold(
            placement = tabPlacement,
            tabStrip = tabStrip,
            verticalTabStrip = verticalTabStrip,
            modifier = modifier,
        ) { contentModifier ->
            Box(modifier = contentModifier, contentAlignment = Alignment.Center) { message() }
        }
    } else {
        Column(
            modifier = modifier.fillMaxSize().padding(16.dp),
            verticalArrangement = Arrangement.Center,
        ) {
            message()
        }
    }
}

@Composable
private fun TerminalStripScaffold(
    placement: TerminalTabPlacement,
    tabStrip: @Composable () -> Unit,
    verticalTabStrip: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable (Modifier) -> Unit,
) {
    when (placement) {
        TerminalTabPlacement.Top ->
            Column(modifier = modifier.fillMaxSize()) {
                tabStrip()
                content(Modifier.weight(1f).fillMaxWidth())
            }
        TerminalTabPlacement.Bottom ->
            Column(modifier = modifier.fillMaxSize()) {
                content(Modifier.weight(1f).fillMaxWidth())
                tabStrip()
            }
        TerminalTabPlacement.Sidebar ->
            Row(modifier = modifier.fillMaxSize()) {
                verticalTabStrip()
                content(Modifier.weight(1f).fillMaxHeight())
            }
    }
}

@Composable
private fun TerminalRecoveryActions(
    message: String,
    isError: Boolean,
    isMultiplexerPreflight: Boolean,
    dismissMultiplexerLabel: String? = null,
    onRetryMultiplexer: () -> Unit,
    onConnectWithoutMultiplexer: () -> Unit,
    onBack: () -> Unit,
    onReconnect: () -> Unit,
    onShareDiagnostics: (() -> Unit)? = null,
) {
    val colors = DuduColors.current
    val typography = DuduTypography.current
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        DuduText(
            message,
            color = if (isError) colors.error else colors.textSecondary,
            style = typography.body,
        )
        Spacer(modifier = Modifier.height(16.dp))
        if (isMultiplexerPreflight) {
            DuduButton(
                onClick = onRetryMultiplexer,
                modifier = Modifier.fillMaxWidth(),
                variant = DuduButtonVariant.Filled,
            ) {
                DuduText(
                    stringResource(R.string.terminal_retry_multiplexer),
                    style = typography.label,
                    color = colors.onAccent,
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            DuduButton(
                onClick = onConnectWithoutMultiplexer,
                modifier = Modifier.fillMaxWidth(),
                variant = DuduButtonVariant.Outlined,
                bracketed = true,
            ) {
                DuduText(
                    stringResource(R.string.terminal_connect_without_mux),
                    style = typography.label,
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            DuduButton(
                onClick = onBack,
                modifier = Modifier.fillMaxWidth(),
                variant = DuduButtonVariant.Ghost,
                bracketed = true,
                borderColor = colors.textMuted,
            ) {
                DuduText(
                    dismissMultiplexerLabel ?: stringResource(R.string.action_back),
                    style = typography.label,
                    color = colors.textMuted,
                )
            }
        } else {
            DuduButton(
                onClick = onReconnect,
                modifier = Modifier.fillMaxWidth(),
                variant = DuduButtonVariant.Filled,
            ) {
                DuduText(
                    stringResource(R.string.action_reconnect),
                    style = typography.label,
                    color = colors.onAccent,
                )
            }
            if (isError && onShareDiagnostics != null) {
                Spacer(modifier = Modifier.height(8.dp))
                DuduButton(
                    onClick = onShareDiagnostics,
                    modifier = Modifier.fillMaxWidth(),
                    variant = DuduButtonVariant.Outlined,
                    bracketed = true,
                ) {
                    DuduText(
                        stringResource(R.string.terminal_share_diagnostics),
                        style = typography.label,
                    )
                }
            }
        }
    }
}
