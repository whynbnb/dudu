package me.whynbnb.dudu.ui.screens.Terminal

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import me.whynbnb.dudu.ui.components.DuduText
import me.whynbnb.dudu.ui.theme.DuduColors
import me.whynbnb.dudu.ui.theme.DuduShapes
import me.whynbnb.dudu.ui.theme.DuduTypography

/**
 * Hint chip showing a key binding and its action, used in overlay bottom bars.
 */
@Composable
fun PaletteHint(key: String, label: String) {
    val colors = DuduColors.current
    val typography = DuduTypography.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Box(
            modifier = Modifier
                .clip(DuduShapes.small)
                .border(1.dp, colors.border, DuduShapes.small)
                .padding(horizontal = 6.dp, vertical = 2.dp),
        ) {
            DuduText(key, style = typography.labelSmall, color = colors.textSecondary)
        }
        DuduText(label, style = typography.labelSmall, color = colors.textMuted)
    }
}
