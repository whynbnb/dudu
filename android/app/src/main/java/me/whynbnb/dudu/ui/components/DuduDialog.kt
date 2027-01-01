package me.whynbnb.dudu.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.unit.dp
import me.whynbnb.dudu.R
import me.whynbnb.dudu.ui.theme.DuduColors
import me.whynbnb.dudu.ui.theme.DuduLayout
import me.whynbnb.dudu.ui.theme.DuduShapes
import me.whynbnb.dudu.ui.theme.DuduTypography

@Composable
fun DuduDialog(
    title: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    dismissLabel: String? = null,
    showDismiss: Boolean = true,
    properties: DialogProperties = DialogProperties(),
    content: @Composable () -> Unit,
) {
    val colors = DuduColors.current
    val typography = DuduTypography.current
    val shape = DuduShapes.dialog

    Dialog(
        onDismissRequest = onDismiss,
        properties = properties,
    ) {
        Column(
            modifier = modifier
                .widthIn(max = DuduLayout.DialogMaxWidth)
                .fillMaxWidth()
                .clip(shape)
                .background(colors.surface, shape)
                .border(BorderStroke(1.dp, colors.border), shape)
                .verticalScroll(rememberScrollState())
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            DuduText(text = title, style = typography.title)
            content()
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
            ) {
                if (showDismiss) {
                    DuduButton(
                        onClick = onDismiss,
                        variant = DuduButtonVariant.Ghost,
                        bracketed = true,
                        borderColor = colors.textMuted,
                    ) {
                        DuduText(
                            dismissLabel ?: stringResource(R.string.dialog_dismiss),
                            style = typography.label,
                            color = colors.textMuted,
                        )
                    }
                }
                DuduButton(
                    onClick = onConfirm,
                    bracketed = true,
                ) {
                    DuduText(confirmLabel, style = typography.label, color = colors.onAccent)
                }
            }
        }
    }
}
