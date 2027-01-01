package me.whynbnb.dudu.ui.theme

import android.app.Application
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.github.takahirom.roborazzi.captureRoboImage
import me.whynbnb.dudu.model.HostProfile
import me.whynbnb.dudu.model.Transport
import me.whynbnb.dudu.ui.screens.AddServer.AddServerScreen
import me.whynbnb.dudu.ui.screens.AddServer.AddServerViewModel
import me.whynbnb.dudu.ui.screens.Keys.KeysViewModel
import me.whynbnb.dudu.ui.screens.ServerList.ServerListScreen
import me.whynbnb.dudu.ui.screens.Settings.SettingsScreen
import me.whynbnb.dudu.ui.screens.SessionBrowser.SessionPickerStyle
import me.whynbnb.dudu.ui.screens.Terminal.TerminalTabMode
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Renders tablet screenshots for the Markdown docs in docs/images. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w1024dp-h768dp-240dpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class DocsTabletScreenshotTest {
    @get:Rule
    val composeRule = createComposeRule()

    private fun initTheme() {
        val context = ApplicationProvider.getApplicationContext<Application>().applicationContext
        GhosttyThemeRegistry.init(context)
    }

    private val sampleHosts =
        listOf(
            HostProfile(
                id = 1,
                name = "prod",
                host = "prod.example.com",
                port = 22,
                username = "deploy",
                transport = Transport.SSH,
            ),
            HostProfile(
                id = 2,
                name = "home-lab",
                host = "192.168.1.20",
                port = 22,
                username = "arch",
                transport = Transport.Mosh,
            ),
            HostProfile(
                id = 3,
                name = "tailnet",
                host = "media.tailnet.ts.net",
                port = 22,
                username = "media",
                transport = Transport.TailscaleSSH,
            ),
        )

    @Test
    fun `server list dark tablet screenshot`() {
        initTheme()
        composeRule.setContent {
            DuduTheme(themeName = "Catppuccin Mocha") {
                Box(modifier = Modifier.fillMaxSize().background(DuduColors.current.background)) {
                    ServerListScreen(
                        hosts = sampleHosts,
                        searchQuery = "",
                        onSearchChange = {},
                        onAddServer = {},
                        localShellEnabled = false,
                        onOpenLocalShell = {},
                        onEditServer = {},
                        onCopyServer = {},
                        onConnectServer = {},
                        onDeleteServer = {},
                        onOpenSettings = {},
                    )
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onRoot().captureRoboImage("../../docs/images/server-list-tablet.png")
    }

    @Test
    fun `server list light tablet screenshot`() {
        initTheme()
        composeRule.setContent {
            DuduTheme(themeName = "Catppuccin Latte") {
                Box(modifier = Modifier.fillMaxSize().background(DuduColors.current.background)) {
                    ServerListScreen(
                        hosts = sampleHosts,
                        searchQuery = "",
                        onSearchChange = {},
                        onAddServer = {},
                        localShellEnabled = false,
                        onOpenLocalShell = {},
                        onEditServer = {},
                        onCopyServer = {},
                        onConnectServer = {},
                        onDeleteServer = {},
                        onOpenSettings = {},
                    )
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onRoot().captureRoboImage("../../docs/images/server-list-light-tablet.png")
    }

    @Test
    fun `add server dark tablet screenshot`() {
        initTheme()
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = AddServerViewModel(app, hostId = null)
        composeRule.setContent {
            DuduTheme(themeName = "Catppuccin Mocha") {
                Box(modifier = Modifier.fillMaxSize().background(DuduColors.current.background)) {
                    AddServerScreen(vm = vm, onBack = {})
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onRoot().captureRoboImage("../../docs/images/add-server-tablet.png")
    }

    @Test
    fun `settings dark tablet screenshot`() {
        initTheme()
        val app = ApplicationProvider.getApplicationContext<Application>()
        val keysVm = KeysViewModel(app)
        composeRule.setContent {
            DuduTheme(themeName = "Catppuccin Mocha") {
                Box(modifier = Modifier.fillMaxSize().background(DuduColors.current.background)) {
                    SettingsScreen(
                        currentTheme = "Catppuccin Mocha",
                        currentFont = "jetbrains_mono",
                        appLockEnabled = true,
                        requireAuthOnConnect = false,
                        localShellEnabled = true,
                        keepScreenAwake = true,
                        hideStatusBar = false,
                        hideNavigationBar = false,
                        hideScreenContents = false,
                        disableAutocorrect = true,
                        remoteClipboardWriteEnabled = true,
                        currentAccessoryLayoutIds = emptyList(),
                        accessoryBarSingleRow = false,
                        accessoryBarOnlyWithKeyboard = false,
                        hideAccessoryBar = false,
                        accessoryOneShotModifiers = false,
                        currentTerminalCustomKeyGroups = emptyList(),
                        showCustomActionsFab = true,
                        onShowCustomActionsFabChanged = {},
                        onBuiltinShortcutsChanged = {},
                        onTabModeChanged = {},
                        onSessionPickerStyleChanged = {},
                        themeMode = ThemeMode.Dark,
                        lightThemeName = "Catppuccin Latte",
                        currentLanguage = "system",
                        onLanguageSelected = {},
                        onThemeSelected = {},
                        onThemeModeChanged = {},
                        onLightThemeSelected = {},
                        onFontSelected = {},
                        onAppLockEnabledChanged = {},
                        onRequireAuthOnConnectChanged = {},
                        onLocalShellEnabledChanged = {},
                        onKeepScreenAwakeChanged = {},
                        onHideStatusBarChanged = {},
                        onHideNavigationBarChanged = {},
                        onHideScreenContentsChanged = {},
                        onDisableAutocorrectChanged = {},
                        onRemoteClipboardWriteEnabledChanged = {},
                        onAccessoryLayoutChanged = {},
                        onAccessoryBarSingleRowChanged = {},
                        onAccessoryBarOnlyWithKeyboardChanged = {},
                        onHideAccessoryBarChanged = {},
                        onAccessoryOneShotModifiersChanged = {},
                        onTerminalCustomActionsChanged = {},
                        keysViewModel = keysVm,
                        onBack = {},
                    )
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Terminal").performClick()
        composeRule.waitForIdle()
        composeRule.onRoot().captureRoboImage("../../docs/images/settings-tablet.png")
    }
}
