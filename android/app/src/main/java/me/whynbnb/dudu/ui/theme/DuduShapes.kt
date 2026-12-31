package me.whynbnb.dudu.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp

/**
 * Shared corner radii for the app chrome.
 *
 * Terminal content itself stays square; surrounding controls use soft, consistent
 * rounding so buttons, inputs, cards and overlays read as one modern surface.
 */
object DuduShapes {
    val small: RoundedCornerShape = RoundedCornerShape(8.dp)
    val button: RoundedCornerShape = RoundedCornerShape(10.dp)
    val field: RoundedCornerShape = RoundedCornerShape(10.dp)
    val medium: RoundedCornerShape = RoundedCornerShape(12.dp)
    val large: RoundedCornerShape = RoundedCornerShape(16.dp)
    val card: RoundedCornerShape = large
    val dialog: RoundedCornerShape = RoundedCornerShape(20.dp)
    val sheet: RoundedCornerShape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
    val pill: RoundedCornerShape = RoundedCornerShape(percent = 50)
}
