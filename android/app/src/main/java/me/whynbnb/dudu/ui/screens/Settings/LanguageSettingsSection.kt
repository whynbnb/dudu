package me.whynbnb.dudu.ui.screens.Settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import me.whynbnb.dudu.R
import me.whynbnb.dudu.data.repository.SettingsRepository
import me.whynbnb.dudu.ui.components.DuduSegmentedControl
import me.whynbnb.dudu.ui.theme.AppLanguage

@Composable
internal fun LanguageSettingsSection(
    language: String,
    onLanguageSelected: (String) -> Unit,
) {
    val selected = AppLanguage.fromCode(language)
    val labels =
        AppLanguage.entries.associateWith { stringResource(it.labelRes) }
    SettingsGroup(
        title = stringResource(R.string.settings_language_header),
        onReset =
            if (language != SettingsRepository.DEFAULT_LANGUAGE) {
                { onLanguageSelected(SettingsRepository.DEFAULT_LANGUAGE) }
            } else {
                null
            },
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            DuduSegmentedControl(
                options = AppLanguage.entries,
                labels = labels,
                selected = selected,
                onSelect = { onLanguageSelected(it.code) },
            )
        }
    }
}
