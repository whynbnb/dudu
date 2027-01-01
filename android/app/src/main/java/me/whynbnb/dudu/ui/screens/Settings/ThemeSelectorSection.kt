package me.whynbnb.dudu.ui.screens.Settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import me.whynbnb.dudu.R
import me.whynbnb.dudu.data.repository.SettingsRepository
import me.whynbnb.dudu.ui.components.DuduButton
import me.whynbnb.dudu.ui.components.DuduButtonVariant
import me.whynbnb.dudu.ui.components.DuduSegmentedControl
import me.whynbnb.dudu.ui.components.DuduSectionHeader
import me.whynbnb.dudu.ui.components.DuduSwitch
import me.whynbnb.dudu.ui.components.DuduText
import me.whynbnb.dudu.ui.components.DuduTextField
import me.whynbnb.dudu.ui.theme.DuduColors
import me.whynbnb.dudu.ui.theme.DuduShapes
import me.whynbnb.dudu.ui.theme.DuduTypography
import me.whynbnb.dudu.ui.theme.GhosttyTheme
import me.whynbnb.dudu.ui.theme.GhosttyThemeRegistry
import me.whynbnb.dudu.ui.theme.ThemeMode

@Composable
internal fun AppearanceThemeModeSection(
    themeMode: ThemeMode,
    onThemeModeChanged: (ThemeMode) -> Unit,
) {
    val modeOptions = listOf(ThemeMode.System, ThemeMode.Dark, ThemeMode.Light)
    val modeLabels = modeOptions.associateWith { stringResource(it.labelRes) }
    val resetMode =
        if (themeMode != SettingsRepository.DEFAULT_THEME_MODE) {
            { onThemeModeChanged(SettingsRepository.DEFAULT_THEME_MODE) }
        } else {
            null
        }

    SettingsGroup(
        title = stringResource(R.string.settings_app_theme_header),
    ) {
        SettingsCustomRow(
            title = stringResource(R.string.settings_theme_mode),
            onReset = resetMode,
        ) {
            DuduSegmentedControl(
                options = modeOptions,
                labels = modeLabels,
                selected = themeMode,
                onSelect = onThemeModeChanged,
            )
        }
    }
}

@Composable
internal fun TerminalThemeSection(
    darkThemeName: String,
    onDarkThemeSelected: (String) -> Unit,
    lightThemeName: String,
    onLightThemeSelected: (String) -> Unit,
    themeMode: ThemeMode,
) {
    val colors = DuduColors.current
    val typography = DuduTypography.current
    val context = LocalContext.current
    val availableThemes = remember { GhosttyThemeRegistry.availableThemeNames }
    val themeByName = remember(context, availableThemes) {
        availableThemes.associateWith { themeName -> GhosttyThemeRegistry.getTheme(context, themeName) }
    }
    val resetThemes =
        if (darkThemeName != SettingsRepository.DEFAULT_THEME ||
            lightThemeName != SettingsRepository.DEFAULT_LIGHT_THEME
        ) {
            {
                onDarkThemeSelected(SettingsRepository.DEFAULT_THEME)
                onLightThemeSelected(SettingsRepository.DEFAULT_LIGHT_THEME)
            }
        } else {
            null
        }

    SettingsGroup(
        title = stringResource(R.string.settings_terminal_theme_header),
        onReset = resetThemes,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 9.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            when (themeMode) {
                ThemeMode.Dark -> SingleThemePicker(
                    currentTheme = darkThemeName,
                    onThemeSelected = onDarkThemeSelected,
                    themeByName = themeByName,
                    onReset =
                        if (darkThemeName != SettingsRepository.DEFAULT_THEME) {
                            { onDarkThemeSelected(SettingsRepository.DEFAULT_THEME) }
                        } else {
                            null
                        },
                )
                ThemeMode.Light -> SingleThemePicker(
                    currentTheme = lightThemeName,
                    onThemeSelected = onLightThemeSelected,
                    themeByName = themeByName,
                    onReset =
                        if (lightThemeName != SettingsRepository.DEFAULT_LIGHT_THEME) {
                            { onLightThemeSelected(SettingsRepository.DEFAULT_LIGHT_THEME) }
                        } else {
                            null
                        },
                )
                ThemeMode.System -> Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    DuduText(
                        stringResource(R.string.settings_theme_dark_default),
                        style = typography.labelSmall,
                        color = colors.textMuted,
                    )
                    SingleThemePicker(
                        currentTheme = darkThemeName,
                        onThemeSelected = onDarkThemeSelected,
                        themeByName = themeByName,
                        onReset =
                            if (darkThemeName != SettingsRepository.DEFAULT_THEME) {
                                { onDarkThemeSelected(SettingsRepository.DEFAULT_THEME) }
                            } else {
                                null
                            },
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    DuduText(
                        stringResource(R.string.settings_theme_light_default),
                        style = typography.labelSmall,
                        color = colors.textMuted,
                    )
                    SingleThemePicker(
                        currentTheme = lightThemeName,
                        onThemeSelected = onLightThemeSelected,
                        themeByName = themeByName,
                        onReset =
                            if (lightThemeName != SettingsRepository.DEFAULT_LIGHT_THEME) {
                                { onLightThemeSelected(SettingsRepository.DEFAULT_LIGHT_THEME) }
                            } else {
                                null
                            },
                    )
                }
            }
        }
    }
}

@Composable
private fun SingleThemePicker(
    currentTheme: String,
    onThemeSelected: (String) -> Unit,
    themeByName: Map<String, GhosttyTheme?>,
    onReset: (() -> Unit)? = null,
) {
    val colors = DuduColors.current
    val typography = DuduTypography.current
    var themeQuery by rememberSaveable { mutableStateOf("") }
    var expanded by rememberSaveable { mutableStateOf(false) }
    val filteredThemes = remember(themeByName.keys, themeQuery) {
        val query = themeQuery.trim()
        if (query.isEmpty()) themeByName.keys.toList() else themeByName.keys.filter { it.contains(query, ignoreCase = true) }
    }
    val listState = rememberLazyListState()

    LaunchedEffect(expanded) {
        if (expanded && themeQuery.isBlank()) {
            val index = filteredThemes.indexOf(currentTheme)
            if (index >= 0) {
                listState.scrollToItem(index)
            }
        }
    }

    LaunchedEffect(themeQuery) {
        if (themeQuery.isNotBlank()) {
            listState.scrollToItem(0)
        }
    }

    val previewTheme = remember(currentTheme, themeByName) { themeByName[currentTheme] }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (previewTheme != null) ThemePreview(theme = previewTheme, name = currentTheme)

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(modifier = Modifier.weight(1f)) {
                ThemePickerButton(
                    currentTheme = currentTheme,
                    expanded = expanded,
                    onToggle = { expanded = !expanded },
                )
            }
            if (onReset != null) {
                SettingsResetButton(onClick = onReset)
            }
        }

        AnimatedVisibility(visible = expanded, enter = expandVertically(), exit = shrinkVertically()) {
            ThemePickerDropdown(
                query = themeQuery,
                onQueryChange = { themeQuery = it },
                filteredThemes = filteredThemes,
                currentTheme = currentTheme,
                onThemeSelected = onThemeSelected,
                themeByName = themeByName,
                listState = listState,
            )
        }
    }
}

// ─── Shared widgets ─────────────────────────────────────────────────────────

@Composable
private fun ThemePickerButton(
    currentTheme: String,
    expanded: Boolean,
    onToggle: () -> Unit,
) {
    val colors = DuduColors.current
    val typography = DuduTypography.current
    DuduButton(
        onClick = onToggle,
        variant = DuduButtonVariant.Outlined,
        bracketed = true,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            DuduText(currentTheme, style = typography.label)
            me.whynbnb.dudu.ui.components.DuduIcon(
                me.whynbnb.dudu.ui.components.DuduIcon.ChevronDown,
                color = colors.textMuted,
                size = 18.dp,
            )
        }
    }
}

@Composable
private fun ThemePickerDropdown(
    query: String,
    onQueryChange: (String) -> Unit,
    filteredThemes: List<String>,
    currentTheme: String,
    onThemeSelected: (String) -> Unit,
    themeByName: Map<String, GhosttyTheme?>,
    listState: LazyListState = rememberLazyListState(),
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        DuduTextField(
            value = query,
            onValueChange = onQueryChange,
            label = stringResource(R.string.settings_theme_search_label),
            placeholder = stringResource(R.string.settings_theme_search_placeholder),
            singleLine = true,
            autoFocus = false,
        )

        LazyColumn(
            state = listState,
            verticalArrangement = Arrangement.spacedBy(2.dp),
            modifier = Modifier.fillMaxWidth().heightIn(max = 360.dp),
        ) {
            items(filteredThemes, key = { it }) { themeName ->
                ThemePickerRow(
                    themeName = themeName,
                    currentTheme = currentTheme,
                    rowTheme = themeByName[themeName],
                    onThemeSelected = { onThemeSelected(themeName) },
                )
            }
        }
    }
}

@Composable
private fun ThemePickerRow(
    themeName: String,
    currentTheme: String,
    rowTheme: GhosttyTheme?,
    onThemeSelected: () -> Unit,
) {
    val colors = DuduColors.current
    val typography = DuduTypography.current
    val isSelected = themeName == currentTheme

    Box(
        modifier =
            Modifier.fillMaxWidth()
                .clip(DuduShapes.small)
                .background(if (isSelected) colors.accent.copy(alpha = 0.12f) else colors.surfaceVariant.copy(alpha = 0.55f))
                .clickable(onClick = onThemeSelected)
                .padding(horizontal = 10.dp, vertical = 7.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f),
            ) {
                if (rowTheme != null) PaletteSwatchStrip(theme = rowTheme)
                DuduText(
                    themeName,
                    style = typography.label,
                    color = if (isSelected) colors.accent else colors.textPrimary,
                )
            }
            if (isSelected) {
                me.whynbnb.dudu.ui.components.DuduIcon(
                    me.whynbnb.dudu.ui.components.DuduIcon.Check,
                    color = colors.accent,
                    size = 18.dp,
                )
            }
        }
    }
}

@Composable
private fun ThemePreview(theme: GhosttyTheme, name: String) {
    val colors = DuduColors.current
    val typography = DuduTypography.current

    Column(
        modifier = Modifier.fillMaxWidth().background(colors.surface).padding(1.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().background(colors.surface).padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier.width(6.dp).height(6.dp).background(colors.accent),
                )
                DuduText(
                    stringResource(R.string.settings_theme_preview),
                    style = typography.labelSmall,
                    color = colors.textSecondary,
                )
            }
            DuduText(name, style = typography.labelSmall, color = colors.textMuted)
        }

        ThemePreviewBody(theme = theme)
    }
}

@Composable
private fun ThemePreviewBody(theme: GhosttyTheme) {
    val typography = DuduTypography.current
    val mono = typography.body.copy(fontFamily = FontFamily.Monospace, fontSize = 9.sp, lineHeight = 12.sp)

    Column(
        modifier = Modifier.fillMaxWidth().background(theme.background).padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            DuduText("user", style = mono, color = theme.palette[2])
            DuduText("@", style = mono, color = theme.foreground)
            DuduText("host", style = mono, color = theme.palette[3])
            DuduText(" ", style = mono, color = theme.foreground)
            DuduText("~/code", style = mono, color = theme.palette[4])
            DuduText(" $ ", style = mono, color = theme.foreground)
            DuduText("ls -la", style = mono, color = theme.foreground)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            DuduText("README.md", style = mono, color = theme.foreground)
            DuduText("src/", style = mono, color = theme.palette[4])
            DuduText("build.zig", style = mono, color = theme.palette[2])
        }
        DuduText("error: undefined symbol", style = mono, color = theme.palette[1])
        DuduText("warning: implicit conversion", style = mono, color = theme.palette[3])

        Row(verticalAlignment = Alignment.CenterVertically) {
            DuduText("→ ", style = mono, color = theme.palette[2])
            DuduText("bat ", style = mono, color = theme.palette[4])
            DuduText("main.zig", style = mono.copy(textDecoration = TextDecoration.Underline), color = theme.palette[6])
        }
        BatPreview(theme = theme, style = mono)

        Row(verticalAlignment = Alignment.CenterVertically) {
            DuduText("$ ", style = mono, color = theme.foreground)
            Box(modifier = Modifier.height(10.dp).width(5.dp).background(theme.cursorColor))
        }
        Row(modifier = Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            theme.palette.forEach { paletteColor ->
                Box(modifier = Modifier.weight(1f).height(10.dp).background(paletteColor))
            }
        }
    }
}

@Composable
private fun BatPreview(theme: GhosttyTheme, style: TextStyle) {
    val chromeColor = theme.palette[8]
    val rule = "─".repeat(40)

    Column(modifier = Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 4.dp), verticalArrangement = Arrangement.spacedBy(0.dp)) {
        BasicText(text = "───────┬$rule", style = style.copy(color = chromeColor))
        BasicText(
            text = buildAnnotatedString {
                withStyle(SpanStyle(color = chromeColor)) { append("       │ ") }
                withStyle(SpanStyle(color = theme.foreground)) { append("File: ") }
                withStyle(SpanStyle(color = theme.foreground, fontWeight = FontWeight.Bold)) { append("main.zig") }
            },
            style = style,
        )
        BasicText(text = "───────┼$rule", style = style.copy(color = chromeColor))
        ZigPreviewLines.forEach { (lineNo, segments) ->
            BasicText(
                text = buildAnnotatedString {
                    withStyle(SpanStyle(color = chromeColor)) { append(String.format("%4d   │ ", lineNo)) }
                    segments.forEach { seg -> withStyle(SpanStyle(color = seg.role.color(theme))) { append(seg.text) } }
                },
                style = style,
            )
        }
        BasicText(text = "───────┴$rule", style = style.copy(color = chromeColor))
    }
}

private enum class TokenRole { Standard, Keyword, Type, String, Number, Function;
    fun color(theme: GhosttyTheme): Color = when (this) {
        Standard -> theme.foreground
        Keyword -> theme.palette[5]
        Type -> theme.palette[12]
        String -> theme.palette[10]
        Number -> theme.palette[4]
        Function -> theme.palette[2]
    }
}

private data class Seg(val text: String, val role: TokenRole)

private fun s(text: String) = Seg(text, TokenRole.Standard)
private fun k(text: String) = Seg(text, TokenRole.Keyword)
private fun t(text: String) = Seg(text, TokenRole.Type)
private fun str(text: String) = Seg(text, TokenRole.String)
private fun n(text: String) = Seg(text, TokenRole.Number)
private fun fn(text: String) = Seg(text, TokenRole.Function)

private val ZigPreviewLines: List<Pair<Int, List<Seg>>> = listOf(
    1 to listOf(k("const"), s(" std "), k("= @import"), s("("), str("\"std\""), s(");")),
    2 to emptyList(),
    3 to listOf(k("pub "), t("fn "), fn("main"), s("(n: "), t("u32"), s(") "), t("void"), s(" {")),
    4 to listOf(k("    var "), s("i: "), t("u32"), s(" = "), n("0"), s(";")),
    5 to listOf(k("    while "), s("(i < n) : (i "), k("+= "), n("1"), s(") {")),
    6 to listOf(s("        std.debug.print("), str("\"zig"), t("\\n"), str("\""), s(", .{});")),
    7 to listOf(s("    }")),
    8 to listOf(s("}")),
)

private val SwatchIndices = intArrayOf(1, 2, 3, 4, 5, 6)

@Composable
private fun PaletteSwatchStrip(theme: GhosttyTheme) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.background(theme.background).padding(horizontal = 3.dp, vertical = 3.dp),
    ) {
        SwatchIndices.forEach { idx ->
            val color: Color = theme.palette.getOrNull(idx) ?: theme.foreground
            Box(modifier = Modifier.width(8.dp).height(12.dp).background(color))
        }
    }
}
