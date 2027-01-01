package me.whynbnb.dudu.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import me.whynbnb.dudu.R

@Immutable
data class DuduTypeScale(
    val headline: TextStyle,
    val title: TextStyle,
    val body: TextStyle,
    val bodySmall: TextStyle,
    val label: TextStyle,
    val labelSmall: TextStyle,
)

enum class DuduFontOption(
    val id: String,
    val label: String,
    val regularFontResId: Int,
) {
    JetBrainsMono("jetbrains_mono", "JetBrains Mono", R.font.jetbrains_mono_regular),
    FiraCode("fira_code", "Fira Code", R.font.fira_code_regular),
    Hack("hack", "Hack", R.font.hack_regular),
    GeistMono("geist_mono", "Geist Mono", R.font.geist_mono_regular),
    ;

    companion object {
        val default: DuduFontOption = JetBrainsMono

        fun fromId(id: String?): DuduFontOption {
            if (id.isNullOrBlank()) return default
            return entries.firstOrNull { it.id == id } ?: default
        }
    }
}

val DuduSymbolsFontFamily: FontFamily = FontFamily(
    Font(R.font.symbols_nerd_font_mono_regular, FontWeight.Normal),
)

private fun monoFamily(option: DuduFontOption): FontFamily = FontFamily(
    Font(option.regularFontResId, FontWeight.Normal),
    Font(option.regularFontResId, FontWeight.Medium),
    Font(option.regularFontResId, FontWeight.SemiBold),
)

fun duduTypographyFor(option: DuduFontOption): DuduTypeScale {
    // App chrome uses the platform sans-serif (Roboto) for a familiar Android
    // look; the selected terminal font is still applied to the terminal canvas.
    val ui = FontFamily.SansSerif
    return DuduTypeScale(
        headline = TextStyle(
            fontFamily = ui,
            fontWeight = FontWeight.SemiBold,
            fontSize = 22.sp,
            lineHeight = 28.sp,
        ),
        title = TextStyle(
            fontFamily = ui,
            fontWeight = FontWeight.SemiBold,
            fontSize = 16.sp,
            lineHeight = 22.sp,
        ),
        body = TextStyle(
            fontFamily = ui,
            fontWeight = FontWeight.Normal,
            fontSize = 14.sp,
            lineHeight = 20.sp,
        ),
        bodySmall = TextStyle(
            fontFamily = ui,
            fontWeight = FontWeight.Normal,
            fontSize = 12.sp,
            lineHeight = 16.sp,
        ),
        label = TextStyle(
            fontFamily = ui,
            fontWeight = FontWeight.Medium,
            fontSize = 14.sp,
            lineHeight = 20.sp,
        ),
        labelSmall = TextStyle(
            fontFamily = ui,
            fontWeight = FontWeight.Medium,
            fontSize = 12.sp,
            lineHeight = 16.sp,
        ),
    )
}

val DuduDefaultTypography: DuduTypeScale = duduTypographyFor(DuduFontOption.default)

val LocalDuduTypography = staticCompositionLocalOf { DuduDefaultTypography }
val LocalDuduFont = staticCompositionLocalOf { DuduFontOption.default }

object DuduTypography {
    val current: DuduTypeScale
        @Composable
        @ReadOnlyComposable
        get() = LocalDuduTypography.current
}
