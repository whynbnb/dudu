package me.whynbnb.dudu.ui.screens.Settings

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import me.whynbnb.dudu.R
import me.whynbnb.dudu.ui.components.DuduDialog
import me.whynbnb.dudu.ui.components.DuduText
import me.whynbnb.dudu.ui.theme.DuduColors
import me.whynbnb.dudu.ui.theme.DuduShapes
import me.whynbnb.dudu.ui.theme.DuduTypography

private const val GITHUB_REPOSITORY_URL = "https://github.com/whynbnb/dudu"
private const val GITHUB_RELEASES_URL = "https://github.com/whynbnb/dudu/releases"
private const val GITHUB_ISSUES_URL = "https://github.com/whynbnb/dudu/issues"

@Composable
internal fun AboutSettingsPage() {
    val context = LocalContext.current
    val colors = DuduColors.current
    val typography = DuduTypography.current
    val versionName = remember(context) { appVersionName(context) }
    val isChinese = context.resources.configuration.locales[0].language.startsWith("zh")
    val privacyUrl =
        if (isChinese) {
            "https://github.com/whynbnb/dudu/blob/main/docs/zh/privacy.md"
        } else {
            "https://github.com/whynbnb/dudu/blob/main/docs/en/privacy.md"
        }
    val licenseText =
        remember(context) {
            runCatching {
                context.resources.openRawResource(R.raw.license).bufferedReader().use {
                    it.readText()
                }
            }.getOrElse { "" }
        }
    var showLicense by remember { mutableStateOf(false) }

    SettingsGroup(title = stringResource(R.string.about_app_header)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier.size(56.dp).clip(DuduShapes.medium),
            ) {
                Image(
                    painter = painterResource(R.drawable.ic_launcher_background),
                    contentDescription = null,
                    modifier = Modifier.matchParentSize(),
                )
                Image(
                    painter = painterResource(R.drawable.ic_launcher_foreground),
                    contentDescription = stringResource(R.string.app_name),
                    modifier = Modifier.matchParentSize(),
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                DuduText(
                    text = stringResource(R.string.app_name),
                    style = typography.title,
                    color = colors.textPrimary,
                )
                DuduText(
                    text = stringResource(R.string.about_version, versionName),
                    style = typography.bodySmall,
                    color = colors.textMuted,
                )
                DuduText(
                    text = stringResource(R.string.about_description),
                    style = typography.bodySmall,
                    color = colors.textSecondary,
                )
            }
        }
    }

    SettingsGroup(title = stringResource(R.string.about_links_header)) {
        SettingsActionRow(
            title = stringResource(R.string.about_github_title),
            description = stringResource(R.string.about_github_hint),
            actionLabel = stringResource(R.string.action_open),
            onAction = { openUrl(context, GITHUB_REPOSITORY_URL) },
        )
        SettingsActionRow(
            title = stringResource(R.string.about_releases_title),
            description = stringResource(R.string.about_releases_hint),
            actionLabel = stringResource(R.string.action_open),
            onAction = { openUrl(context, GITHUB_RELEASES_URL) },
        )
        SettingsActionRow(
            title = stringResource(R.string.about_issues_title),
            description = stringResource(R.string.about_issues_hint),
            actionLabel = stringResource(R.string.action_open),
            onAction = { openUrl(context, GITHUB_ISSUES_URL) },
        )
        SettingsActionRow(
            title = stringResource(R.string.about_privacy_title),
            description = stringResource(R.string.about_privacy_hint),
            actionLabel = stringResource(R.string.action_open),
            onAction = { openUrl(context, privacyUrl) },
        )
    }

    SettingsGroup(title = stringResource(R.string.about_open_source_header)) {
        SettingsActionRow(
            title = stringResource(R.string.about_license_title),
            description = stringResource(R.string.about_license_hint),
            actionLabel = stringResource(R.string.action_open),
            onAction = { showLicense = true },
        )
        SettingsNote(stringResource(R.string.about_open_source_note))
    }

    if (showLicense) {
        DuduDialog(
            title = stringResource(R.string.about_license_title),
            confirmLabel = stringResource(R.string.action_close),
            onConfirm = { showLicense = false },
            onDismiss = { showLicense = false },
            showDismiss = false,
        ) {
            DuduText(
                text = licenseText,
                style = typography.bodySmall,
                color = colors.textSecondary,
            )
        }
    }
}

private fun appVersionName(context: Context): String =
    runCatching {
        val info = context.packageManager.getPackageInfo(context.packageName, 0)
        info.versionName?.takeIf { it.isNotBlank() } ?: "1.0"
    }.getOrDefault("1.0")

private fun openUrl(context: Context, url: String) {
    runCatching {
        context.startActivity(
            Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    }
}
