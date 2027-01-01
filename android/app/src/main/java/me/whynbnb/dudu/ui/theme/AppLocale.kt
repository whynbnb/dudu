package me.whynbnb.dudu.ui.theme

import android.content.Context
import android.content.res.Configuration
import androidx.annotation.StringRes
import java.util.Locale
import me.whynbnb.dudu.R

enum class AppLanguage(
    val code: String,
    @StringRes val labelRes: Int,
) {
    System("system", R.string.settings_language_system),
    English("en", R.string.settings_language_english),
    Chinese("zh", R.string.settings_language_chinese),
    ;

    companion object {
        val default: AppLanguage = System

        fun fromCode(code: String?): AppLanguage =
            entries.firstOrNull { it.code == code } ?: default
    }
}

object AppLocale {
    fun wrap(base: Context, languageCode: String?): Context {
        val language = AppLanguage.fromCode(languageCode)
        if (language == AppLanguage.System) return base
        val locale =
            when (language) {
                AppLanguage.English -> Locale.ENGLISH
                AppLanguage.Chinese -> Locale.SIMPLIFIED_CHINESE
                AppLanguage.System -> return base
            }
        val configuration = Configuration(base.resources.configuration)
        configuration.setLocale(locale)
        configuration.setLayoutDirection(locale)
        return base.createConfigurationContext(configuration)
    }
}
