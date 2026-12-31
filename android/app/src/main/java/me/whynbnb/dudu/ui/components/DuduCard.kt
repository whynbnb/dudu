package me.whynbnb.dudu.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import me.whynbnb.dudu.ui.theme.DuduColors
import me.whynbnb.dudu.ui.theme.DuduShapes

@Composable
fun DuduCard(
    modifier: Modifier = Modifier,
    background: Color = DuduColors.current.surface,
    border: Color = DuduColors.current.border,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = DuduShapes.card
    Column(
        modifier = modifier
            .clip(shape)
            .background(background, shape)
            .border(BorderStroke(1.dp, border), shape),
        content = content,
    )
}
