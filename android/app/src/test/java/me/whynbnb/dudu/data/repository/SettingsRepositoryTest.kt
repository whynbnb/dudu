package me.whynbnb.dudu.data.repository

import android.app.Application
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import me.whynbnb.dudu.R
import me.whynbnb.dudu.model.MultiplexerOpenMode
import me.whynbnb.dudu.ui.screens.SessionBrowser.SessionPickerStyle
import me.whynbnb.dudu.ui.screens.Terminal.TerminalTabMode
import me.whynbnb.dudu.ui.screens.Terminal.TerminalToolboxMode
import me.whynbnb.dudu.ui.screens.Terminal.TerminalToolboxStore
import me.whynbnb.dudu.ui.theme.AppLocale
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Robolectric tests for [SettingsRepository].
 *
 * These exercise real [android.content.SharedPreferences] persistence on the JVM: setters
 * must update their flows immediately and survive a fresh repository instance reading the
 * same preference file, which is the behavior the app relies on across process restarts.
 *
 * Robolectric runs on the JVM with no device or emulator required.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class SettingsRepositoryTest {

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext<Application>().applicationContext
    }

    private fun newRepository() = SettingsRepository(context)

    private fun clearPrefs() {
        context.getSharedPreferences("dudu_settings", Context.MODE_PRIVATE).edit().clear().commit()
        context.getSharedPreferences("dudu_terminal", Context.MODE_PRIVATE).edit().clear().commit()
    }

    @Test
    fun `fresh install gets the documented defaults`() = runBlocking {
        clearPrefs()
        val repo = newRepository()

        assertEquals(SettingsRepository.DEFAULT_THEME, repo.themeName.first())
        assertEquals(SettingsRepository.DEFAULT_LANGUAGE, repo.language.first())
        assertEquals(SettingsRepository.DEFAULT_LIGHT_THEME, repo.lightThemeName.first())
        assertEquals(SettingsRepository.DEFAULT_THEME_MODE, repo.themeMode.first())
        assertEquals(SettingsRepository.DEFAULT_TERMINAL_FONT_SIZE, repo.terminalFontSize.first())
        assertEquals(TerminalTabMode.Strip, repo.terminalTabMode.first())
        assertEquals(SessionPickerStyle.Panel, repo.sessionPickerStyle.first())
        assertEquals(false, repo.appLockEnabled.first())
        assertEquals(true, repo.localShellEnabled.first())
        assertEquals(true, repo.showCustomActionsFab.first())
        assertEquals(true, repo.clipboardHistoryEnabled.first())
        assertEquals(true, repo.floatingToolboxEnabled.first())
        assertEquals(true, repo.floatingControlsMode.first())
        assertEquals(TerminalToolboxMode.Floating, repo.terminalToolboxMode.first())
        assertEquals(false, repo.autoReconnectEnabled.first())
        assertEquals(false, repo.tabStripHidden.first())
        assertEquals(false, repo.settingsAdvancedVisible.first())
        assertEquals(SettingsRepository.DEFAULT_FLOATING_TOOLBOX_X, repo.floatingToolboxX.first())
        assertEquals(SettingsRepository.DEFAULT_FLOATING_TOOLBOX_Y, repo.floatingToolboxY.first())
    }

    @Test
    fun `setters update flows and persist across repository instances`() = runBlocking {
        clearPrefs()
        val repo = newRepository()

        repo.setTheme("Dracula")
        repo.setLanguage("zh")
        repo.setLightTheme("Nord Light")
        repo.setTerminalTabMode(TerminalTabMode.Classic)
        repo.setSessionPickerStyle(SessionPickerStyle.Browser)
        repo.setAppLockEnabled(true)
        repo.setLocalShellEnabled(false)
        repo.setClipboardHistoryEnabled(false)
        repo.setFloatingToolboxEnabled(false)
        repo.setFloatingControlsMode(false)
        repo.setTerminalToolboxMode(TerminalToolboxMode.SidebarRight)
        repo.setAutoReconnectEnabled(true)
        repo.setTabStripHidden(true)
        repo.setFloatingToolboxPosition(0.25f, 0.75f)
        repo.setSettingsAdvancedVisible(true)

        // Simulate a process restart: a brand-new instance over the same pref files.
        val reloaded = newRepository()

        assertEquals("Dracula", reloaded.themeName.first())
        assertEquals("zh", reloaded.language.first())
        assertEquals("Nord Light", reloaded.lightThemeName.first())
        assertEquals(TerminalTabMode.Classic, reloaded.terminalTabMode.first())
        assertEquals(SessionPickerStyle.Browser, reloaded.sessionPickerStyle.first())
        assertEquals(true, reloaded.appLockEnabled.first())
        assertEquals(false, reloaded.localShellEnabled.first())
        assertEquals(false, reloaded.clipboardHistoryEnabled.first())
        assertEquals(false, reloaded.floatingToolboxEnabled.first())
        assertEquals(false, reloaded.floatingControlsMode.first())
        assertEquals(TerminalToolboxMode.SidebarRight, reloaded.terminalToolboxMode.first())
        assertEquals(true, reloaded.autoReconnectEnabled.first())
        assertEquals(true, reloaded.tabStripHidden.first())
        assertEquals(0.25f, reloaded.floatingToolboxX.first())
        assertEquals(0.75f, reloaded.floatingToolboxY.first())
        assertEquals(true, reloaded.settingsAdvancedVisible.first())
    }

    @Test
    fun `toolbox order and hidden items persist and reset`() = runBlocking {
        clearPrefs()
        val repo = newRepository()
        assertEquals(TerminalToolboxStore.defaultOrder, repo.toolboxOrder.first())
        assertEquals(emptySet<String>(), repo.toolboxHiddenIds.first())

        repo.setToolboxOrder(listOf("search", "tabs"))
        repo.setToolboxItemHidden("tabs", true)
        repo.setToolboxItemHidden("settings", true)

        val reloaded = newRepository()
        assertEquals("search", reloaded.toolboxOrder.first().first())
        assertEquals(setOf("tabs"), reloaded.toolboxHiddenIds.first())

        reloaded.resetToolboxCustomization()
        assertEquals(TerminalToolboxStore.defaultOrder, reloaded.toolboxOrder.first())
        assertEquals(emptySet<String>(), reloaded.toolboxHiddenIds.first())
    }

    @Test
    fun `multiplexer open mode is stored per host and defaults to reuse`() = runBlocking {
        clearPrefs()
        val repo = newRepository()

        assertEquals(MultiplexerOpenMode.Reuse, repo.multiplexerOpenModeForHost(7L))
        repo.setMultiplexerOpenModeForHost(7L, MultiplexerOpenMode.New)
        repo.setMultiplexerOpenModeForHost(8L, MultiplexerOpenMode.Reuse)

        val reloaded = newRepository()
        assertEquals(MultiplexerOpenMode.New, reloaded.multiplexerOpenModeForHost(7L))
        assertEquals(MultiplexerOpenMode.Reuse, reloaded.multiplexerOpenModeForHost(8L))
        assertEquals(MultiplexerOpenMode.Reuse, reloaded.multiplexerOpenModeForHost(null))
    }

    @Test
    fun `ssh keepalive interval defaults to 30 seconds and persists clamped values`() = runBlocking {
        clearPrefs()
        val repo = newRepository()
        assertEquals(SettingsRepository.DEFAULT_SSH_KEEPALIVE_SECONDS, repo.sshKeepaliveSeconds.first())

        repo.setSshKeepaliveSeconds(15)
        assertEquals(15, repo.sshKeepaliveSeconds.first())
        assertEquals(15, newRepository().sshKeepaliveSeconds.first())

        repo.setSshKeepaliveSeconds(-5)
        assertEquals(0, repo.sshKeepaliveSeconds.first())
        repo.setSshKeepaliveSeconds(9999)
        assertEquals(3600, repo.sshKeepaliveSeconds.first())
    }

    @Test
    fun `terminal font size is clamped to the supported range`() = runBlocking {
        clearPrefs()
        val repo = newRepository()

        repo.setTerminalFontSize(200f)
        assertEquals(SettingsRepository.MAX_TERMINAL_FONT_SIZE, repo.terminalFontSize.first())

        repo.setTerminalFontSize(1f)
        assertEquals(SettingsRepository.MIN_TERMINAL_FONT_SIZE, repo.terminalFontSize.first())

        val reloaded = newRepository()
        assertEquals(SettingsRepository.MIN_TERMINAL_FONT_SIZE, reloaded.terminalFontSize.first())
    }

    @Test
    fun `legacy font size is migrated from the old prefs file`() = runBlocking {
        clearPrefs()
        // The app once stored the font size in the "dudu_terminal" file; the repository
        // must still pick it up until the user customizes the size in the new store.
        context.getSharedPreferences("dudu_terminal", Context.MODE_PRIVATE)
            .edit()
            .putFloat("terminal_font_size_sp", 18f)
            .commit()

        val repo = newRepository()
        assertEquals(18f, repo.terminalFontSize.first())
    }

    @Test
    fun `unknown stored enum values fall back instead of crashing`() = runBlocking {
        clearPrefs()
        context.getSharedPreferences("dudu_settings", Context.MODE_PRIVATE)
            .edit()
            .putString("terminal_tab_mode", "NOT_A_REAL_MODE")
            .putString("theme_mode", "NOT_A_REAL_MODE")
            .putString("session_picker_style", "NOT_A_REAL_MODE")
            .putString("language", "NOT_A_REAL_LANGUAGE")
            .commit()

        val repo = newRepository()
        assertEquals(TerminalTabMode.Strip, repo.terminalTabMode.first())
        assertEquals(SettingsRepository.DEFAULT_THEME_MODE, repo.themeMode.first())
        assertEquals(SessionPickerStyle.Panel, repo.sessionPickerStyle.first())
        assertEquals(SettingsRepository.DEFAULT_LANGUAGE, repo.language.first())
    }

    @Test
    fun `reload picks up imported preferences`() = runBlocking {
        clearPrefs()
        val repo = newRepository()
        assertEquals(SettingsRepository.DEFAULT_THEME, repo.themeName.first())
        assertEquals(false, repo.autoReconnectEnabled.first())

        context.getSharedPreferences(SettingsRepository.PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString("theme_name", "Dracula")
            .putString("language", "en")
            .putBoolean("auto_reconnect_enabled", true)
            .putFloat("terminal_font_size_sp", 18f)
            .putBoolean("terminal_font_size_customized", true)
            .commit()
        repo.reload()

        assertEquals("Dracula", repo.themeName.first())
        assertEquals("en", repo.language.first())
        assertEquals(true, repo.autoReconnectEnabled.first())
        assertEquals(18f, repo.terminalFontSize.first())
    }

    @Test
    fun `app locale wrap resolves the chosen language resources`() {
        assertEquals("设置", AppLocale.wrap(context, "zh").getString(R.string.settings_title))
        assertEquals("Settings", AppLocale.wrap(context, "en").getString(R.string.settings_title))
    }

    @Test
    fun `floating toolbox position is clamped`() = runBlocking {
        clearPrefs()
        val repo = newRepository()

        repo.setFloatingToolboxPosition(2f, -1f)
        assertEquals(1f, repo.floatingToolboxX.first())
        assertEquals(0f, repo.floatingToolboxY.first())
    }
}
