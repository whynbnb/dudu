package me.whynbnb.dudu.ui.theme

import androidx.compose.ui.unit.dp

/**
 * Shared responsive layout metrics for phone, tablet, and desktop-window layouts.
 * Keeping the breakpoints and content caps in one place keeps headings, lists, and
 * forms aligned across screens as the window width changes.
 */
object DuduLayout {
    /** Window width at which list screens switch to a centered, comfortable column. */
    val ListMaxWidth = 900.dp

    /** Window width used by two-pane secondary screens such as sessions and guide. */
    val SecondaryMaxWidth = 860.dp

    /** Maximum width for form and settings content on large screens. */
    val ContentMaxWidth = 760.dp

    /** Maximum width for modal dialogs on tablets and desktop windows. */
    val DialogMaxWidth = 560.dp

    /** Width threshold for tablet-style split layouts. */
    val WideBreakpoint = 840.dp

    /** Width threshold for the settings sidebar layout. */
    val SettingsWideBreakpoint = 640.dp
}
