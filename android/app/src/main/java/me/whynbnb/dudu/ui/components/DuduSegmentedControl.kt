package me.whynbnb.dudu.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import me.whynbnb.dudu.ui.theme.DuduColors
import me.whynbnb.dudu.ui.theme.DuduShapes
import me.whynbnb.dudu.ui.theme.DuduTypography

@Composable
fun <T> DuduSegmentedControl(
    options: List<T>,
    labels: Map<T, String>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    disabledOptions: Set<T> = emptySet(),
) {
    val colors = DuduColors.current
    val typography = DuduTypography.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(DuduShapes.button)
            .background(colors.surfaceVariant)
            .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        options.forEach { option ->
            val isSelected = option == selected
            val isDisabled = option in disabledOptions
            val label = labels[option] ?: option.toString()
            DuduButton(
                onClick = { onSelect(option) },
                enabled = !isDisabled,
                variant = DuduButtonVariant.Ghost,
                backgroundColor = if (isSelected) colors.surface else null,
                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp),
                selected = isSelected,
                modifier = Modifier.weight(1f),
            ) {
                DuduText(
                    text = label,
                    style = typography.label,
                    color = when {
                        isDisabled -> colors.textMuted
                        isSelected -> colors.accent
                        else -> colors.textSecondary
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
