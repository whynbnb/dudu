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
import android.content.Context
import android.graphics.Typeface
import android.net.Uri
import java.io.File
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
    Custom("custom", "Custom", 0),
    ;

    companion object {
        val default: DuduFontOption = JetBrainsMono

        fun fromId(id: String?): DuduFontOption {
            if (id.isNullOrBlank()) return default
            return entries.firstOrNull { it.id == id } ?: default
        }
    }
}

object DuduFontStorage {
    private const val CUSTOM_FONT_FILE = "custom_terminal_font.ttf"

    fun file(context: Context): File = File(context.filesDir, CUSTOM_FONT_FILE)

    fun hasCustomFont(context: Context): Boolean {
        val file = file(context)
        return file.isFile && file.length() > 0L
    }

    fun loadTypeface(context: Context): Typeface? {
        val file = file(context)
        if (!file.isFile || file.length() == 0L) return null
        return runCatching { Typeface.createFromFile(file) }.getOrNull()
    }

    fun install(context: Context, uri: Uri): Boolean {
        val target = file(context)
        val tmp = File(context.cacheDir, "custom_terminal_font.tmp")
        val copied =
            runCatching {
                context.contentResolver.openInputStream(uri)?.use { input ->
                    tmp.outputStream().use { output -> input.copyTo(output) }
                    true
                } ?: false
            }.getOrDefault(false)
        if (!copied || tmp.length() == 0L) {
            tmp.delete()
            return false
        }
        val valid = runCatching { Typeface.createFromFile(tmp) }.isSuccess
        if (!valid) {
            tmp.delete()
            return false
        }
        target.delete()
        if (!tmp.renameTo(target)) {
            tmp.copyTo(target, overwrite = true)
            tmp.delete()
        }
        return target.isFile && target.length() > 0L
    }
}

val DuduSymbolsFontFamily: FontFamily = FontFamily(
    Font(R.font.symbols_nerd_font_mono_regular, FontWeight.Normal),
)

private fun monoFamily(option: DuduFontOption): FontFamily =
    if (option == DuduFontOption.Custom || option.regularFontResId == 0) {
        FontFamily.Monospace
    } else {
        FontFamily(
            Font(option.regularFontResId, FontWeight.Normal),
            Font(option.regularFontResId, FontWeight.Medium),
            Font(option.regularFontResId, FontWeight.SemiBold),
        )
    }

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
