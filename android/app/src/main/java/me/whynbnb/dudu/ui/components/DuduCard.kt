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
    border: Color = Color.Transparent,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = DuduShapes.card
    Column(
        modifier = modifier
            .clip(shape)
            .background(background, shape)
            .then(
                if (border != Color.Transparent) {
                    Modifier.border(BorderStroke(1.dp, border), shape)
                } else {
                    Modifier
                },
            ),
        content = content,
    )
}
