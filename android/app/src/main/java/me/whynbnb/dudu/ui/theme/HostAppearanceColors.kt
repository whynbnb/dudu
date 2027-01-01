package me.whynbnb.dudu.ui.theme

import androidx.compose.ui.graphics.Color
import me.whynbnb.dudu.data.repository.HostColorTag

fun hostColorTagColor(tag: HostColorTag, colors: DuduColorPalette): Color =
    when (tag) {
        HostColorTag.None -> colors.accent
        HostColorTag.Red -> colors.error
        HostColorTag.Orange -> colors.warning
        HostColorTag.Yellow -> Color(0xFFF9E2AF)
        HostColorTag.Green -> colors.success
        HostColorTag.Blue -> Color(0xFF89B4FA)
        HostColorTag.Purple -> Color(0xFFCBA6F7)
    }
