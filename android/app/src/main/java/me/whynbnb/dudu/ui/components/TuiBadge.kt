package me.whynbnb.dudu.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import me.whynbnb.dudu.ui.theme.DuduTypography

@Composable
fun TuiBadge(text: String, color: Color) {
    val typography = DuduTypography.current
    Box(
        modifier = Modifier
            .background(color.copy(alpha = 0.12f))
            .border(1.dp, color.copy(alpha = 0.6f))
            .padding(horizontal = 6.dp, vertical = 1.dp),
    ) {
        DuduText(
            text,
            style = typography.labelSmall,
            color = color,
        )
    }
}
