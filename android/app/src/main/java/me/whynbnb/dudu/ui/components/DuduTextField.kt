package me.whynbnb.dudu.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import me.whynbnb.dudu.ui.theme.DuduColors
import me.whynbnb.dudu.ui.theme.DuduShapes
import me.whynbnb.dudu.ui.theme.DuduTypography

@Composable
fun DuduTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String = "",
    singleLine: Boolean = false,
    showLabel: Boolean = true,
    modifier: Modifier = Modifier,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    keyboardOptions: KeyboardOptions = KeyboardOptions(
        capitalization = KeyboardCapitalization.None,
        autoCorrectEnabled = false,
    ),
    autoFocus: Boolean = true,
    textAlign: TextAlign = TextAlign.Start,
) {
    val colors = DuduColors.current
    val typography = DuduTypography.current
    val interactionSource = remember { MutableInteractionSource() }
    val focused by interactionSource.collectIsFocusedAsState()
    val shape = DuduShapes.field
    val focusRequester = remember { FocusRequester() }
    val fieldBackground = colors.surfaceVariant

    // Only request focus if autoFocus is true
    if (autoFocus) {
        LaunchedEffect(Unit) {
            focusRequester.requestFocus()
        }
    }

    Column(modifier = modifier) {
        if (showLabel) {
            DuduText(
                text = label,
                style = typography.labelSmall,
                color = if (focused) colors.accent else colors.textSecondary,
                modifier = Modifier.padding(bottom = 4.dp),
            )
        }
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier
                .fillMaxWidth()
                .focusRequester(focusRequester)
                .clip(shape)
                .background(fieldBackground, shape)
                .then(
                    if (focused) {
                        Modifier.border(BorderStroke(1.dp, colors.accent), shape)
                    } else {
                        Modifier.border(BorderStroke(1.dp, colors.border.copy(alpha = 0.55f)), shape)
                    },
                )
                .defaultMinSize(minHeight = 44.dp)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            singleLine = singleLine,
            textStyle = typography.body.copy(color = colors.textPrimary, textAlign = textAlign),
            keyboardOptions = keyboardOptions,
            visualTransformation = visualTransformation,
            interactionSource = interactionSource,
            cursorBrush = SolidColor(colors.accent),
            decorationBox = { innerTextField ->
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    if (value.isEmpty() && placeholder.isNotBlank()) {
                        BasicText(
                            text = placeholder,
                            style = typography.body.copy(
                                color = colors.textMuted,
                                textAlign = textAlign,
                            ),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    innerTextField()
                }
            },
        )
    }
}
