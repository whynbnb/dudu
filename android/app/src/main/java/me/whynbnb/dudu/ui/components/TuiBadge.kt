package me.whynbnb.dudu.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import me.whynbnb.dudu.ui.theme.DuduTypography
import me.whynbnb.dudu.ui.theme.DuduShapes

@Composable
fun TuiBadge(text: String, color: Color) {
    val typography = DuduTypography.current
    val shape = DuduShapes.pill
    Box(
        modifier = Modifier
            .clip(shape)
            .background(color.copy(alpha = 0.14f), shape)
            .border(1.dp, color.copy(alpha = 0.5f), shape)
            .padding(horizontal = 8.dp, vertical = 2.dp),
    ) {
        DuduText(
            text,
            style = typography.labelSmall,
            color = color,
        )
    }
}
