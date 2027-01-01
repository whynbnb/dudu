package me.whynbnb.dudu.ui.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import me.whynbnb.dudu.ui.theme.DuduColors
import me.whynbnb.dudu.ui.theme.DuduTypography

/**
 * Quiet section label without rules or divider lines. Sections are separated by
 * spacing and hierarchy instead of hard horizontal strokes.
 */
@Composable
fun DuduSectionHeader(
    label: String,
    modifier: Modifier = Modifier,
) {
    val colors = DuduColors.current
    val typography = DuduTypography.current
    DuduText(
        text = label,
        modifier = modifier.fillMaxWidth().padding(top = 2.dp, bottom = 2.dp),
        style = typography.labelSmall.copy(fontSize = 13.sp, letterSpacing = 0.sp),
        color = colors.textSecondary,
    )
}
