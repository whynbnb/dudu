package me.whynbnb.dudu.ui.screens.AddServer

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import me.whynbnb.dudu.R
import me.whynbnb.dudu.model.PortForward
import me.whynbnb.dudu.model.PortForwardProblem
import me.whynbnb.dudu.model.PortForwardType
import me.whynbnb.dudu.model.label
import me.whynbnb.dudu.model.problem
import me.whynbnb.dudu.ui.components.DuduButton
import me.whynbnb.dudu.ui.components.DuduButtonVariant
import me.whynbnb.dudu.ui.components.DuduSegmentedControl
import me.whynbnb.dudu.ui.components.DuduText
import me.whynbnb.dudu.ui.components.DuduTextField
import me.whynbnb.dudu.ui.theme.DuduColors
import me.whynbnb.dudu.ui.theme.DuduTypography

private const val NEW_FORWARD = -1

@Composable
internal fun PortForwardSection(
    forwards: List<PortForward>,
    onSave: (Int?, PortForward) -> Unit,
    onRemove: (Int) -> Unit,
) {
    val colors = DuduColors.current
    val typography = DuduTypography.current
    var editingIndex by rememberSaveable { mutableStateOf<Int?>(null) }

    SectionHeader(stringResource(R.string.section_port_forwarding))
    forwards.forEachIndexed { index, forward ->
        if (editingIndex == index) {
            key(index) {
                PortForwardEditor(
                    initial = forward,
                    others = forwards.filterIndexed { i, _ -> i != index },
                    onSave = {
                        onSave(index, it)
                        editingIndex = null
                    },
                    onCancel = { editingIndex = null },
                    onRemove = {
                        onRemove(index)
                        editingIndex = null
                    },
                )
            }
        } else {
            DuduText(
                forward.label,
                style = typography.body,
                color = colors.textPrimary,
                modifier =
                    Modifier.fillMaxWidth()
                        .clickable { editingIndex = index }
                        .padding(vertical = 6.dp),
            )
        }
    }
    if (editingIndex == NEW_FORWARD) {
        key(NEW_FORWARD) {
            PortForwardEditor(
                initial = null,
                others = forwards,
                onSave = {
                    onSave(null, it)
                    editingIndex = null
                },
                onCancel = { editingIndex = null },
                onRemove = null,
            )
        }
    } else if (editingIndex == null) {
        DuduButton(
            onClick = { editingIndex = NEW_FORWARD },
            variant = DuduButtonVariant.Ghost,
            bracketed = true,
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
        ) {
            DuduText(stringResource(R.string.port_forward_add), style = typography.labelSmall, color = colors.accent)
        }
    }
    DuduText(
        stringResource(R.string.port_forward_lifecycle_hint),
        style = typography.bodySmall,
        color = colors.textMuted,
    )
}

@Composable
private fun PortForwardEditor(
    initial: PortForward?,
    others: List<PortForward>,
    onSave: (PortForward) -> Unit,
    onCancel: () -> Unit,
    onRemove: (() -> Unit)?,
) {
    val colors = DuduColors.current
    val typography = DuduTypography.current
    var type by rememberSaveable { mutableStateOf(initial?.type ?: PortForwardType.Local) }
    var localPort by rememberSaveable { mutableStateOf(initial?.localPort?.toString().orEmpty()) }
    var remotePort by rememberSaveable { mutableStateOf(initial?.remotePort?.toString().orEmpty()) }
    var host by rememberSaveable {
        mutableStateOf(initial?.destinationHost ?: PortForward.DEFAULT_DESTINATION_HOST)
    }
    var showProblem by rememberSaveable { mutableStateOf(false) }
    val draft =
        PortForward(
            type = type,
            localPort = localPort.toIntOrNull() ?: 0,
            destinationHost = if (type == PortForwardType.Dynamic) "" else host.trim(),
            remotePort = if (type == PortForwardType.Dynamic) 0 else remotePort.toIntOrNull() ?: 0,
        )
    val problem = draft.problem(others)

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        DuduSegmentedControl(
            options = listOf(PortForwardType.Local, PortForwardType.Remote, PortForwardType.Dynamic),
            labels =
                mapOf(
                    PortForwardType.Local to stringResource(R.string.port_forward_type_local),
                    PortForwardType.Remote to stringResource(R.string.port_forward_type_remote),
                    PortForwardType.Dynamic to stringResource(R.string.port_forward_type_dynamic),
                ),
            selected = type,
            onSelect = { type = it },
            modifier = Modifier.fillMaxWidth(),
        )
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            PortField(
                value = localPort,
                onValueChange = { localPort = it },
                label = stringResource(R.string.port_forward_local_port),
                modifier = Modifier.weight(1f),
            )
            if (type != PortForwardType.Dynamic) {
                PortField(
                    value = remotePort,
                    onValueChange = { remotePort = it },
                    label = stringResource(R.string.port_forward_remote_port),
                    modifier = Modifier.weight(1f),
                )
            }
        }
        if (type != PortForwardType.Dynamic) {
            DuduTextField(
                value = host,
                onValueChange = { host = it },
                label = stringResource(R.string.port_forward_destination_host),
                singleLine = true,
                keyboardOptions =
                    KeyboardOptions(
                        keyboardType = KeyboardType.Uri,
                        capitalization = KeyboardCapitalization.None,
                        autoCorrectEnabled = false,
                    ),
                autoFocus = false,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        DuduText(
            forwardHint(type, localPort, host, remotePort),
            style = typography.bodySmall,
            color = colors.textMuted,
        )
        if (showProblem && problem != null) {
            DuduText(problemMessage(problem), style = typography.bodySmall, color = colors.error)
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.End),
        ) {
            if (onRemove != null) {
                EditorButton(stringResource(R.string.port_forward_remove), colors.error, onRemove)
            }
            EditorButton(stringResource(R.string.port_forward_cancel), colors.textMuted, onCancel)
            EditorButton(stringResource(R.string.port_forward_save), colors.accent) {
                if (problem == null) onSave(draft) else showProblem = true
            }
        }
    }
}

@Composable
private fun PortField(value: String, onValueChange: (String) -> Unit, label: String, modifier: Modifier) {
    DuduTextField(
        value = value,
        onValueChange = { next -> onValueChange(next.filter(Char::isDigit).take(5)) },
        label = label,
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        autoFocus = false,
        modifier = modifier,
    )
}

@Composable
private fun EditorButton(text: String, color: androidx.compose.ui.graphics.Color, onClick: () -> Unit) {
    DuduButton(
        onClick = onClick,
        variant = DuduButtonVariant.Ghost,
        bracketed = true,
        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
    ) {
        DuduText(text, style = DuduTypography.current.labelSmall, color = color)
    }
}

@Composable
private fun forwardHint(type: PortForwardType, localPort: String, host: String, remotePort: String): String {
    val local = localPort.ifBlank { "…" }
    val remote = remotePort.ifBlank { "…" }
    val destination = host.trim().ifBlank { "…" }
    return when (type) {
        PortForwardType.Local -> stringResource(R.string.port_forward_local_hint, local, destination, remote)
        PortForwardType.Remote -> stringResource(R.string.port_forward_remote_hint, remote, destination, local)
        PortForwardType.Dynamic -> stringResource(R.string.port_forward_dynamic_hint, local)
    }
}

@Composable
private fun problemMessage(problem: PortForwardProblem): String =
    stringResource(
        when (problem) {
            PortForwardProblem.InvalidLocalPort -> R.string.port_forward_problem_local_port
            PortForwardProblem.PrivilegedLocalPort -> R.string.port_forward_problem_privileged
            PortForwardProblem.InvalidRemotePort -> R.string.port_forward_problem_remote_port
            PortForwardProblem.MissingHost -> R.string.port_forward_problem_host
            PortForwardProblem.DuplicateListenPort -> R.string.port_forward_problem_duplicate
        }
    )
