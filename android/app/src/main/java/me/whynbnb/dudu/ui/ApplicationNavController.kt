package me.whynbnb.dudu.ui

import android.app.Application
import android.net.Uri
import android.os.SystemClock
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import me.whynbnb.dudu.R
import me.whynbnb.dudu.data.db.AppDatabase
import me.whynbnb.dudu.data.repository.ClipboardHistoryRepository
import me.whynbnb.dudu.data.repository.HostRepository
import me.whynbnb.dudu.data.repository.SettingsRepository
import me.whynbnb.dudu.plugin.PluginManager
import me.whynbnb.dudu.service.terminal.TerminalSessionRepository
import me.whynbnb.dudu.ui.screens.AddServer.AddServerScreen
import me.whynbnb.dudu.ui.screens.AddServer.AddServerViewModel
import me.whynbnb.dudu.ui.screens.Guide.GuideScreen
import me.whynbnb.dudu.ui.screens.Keys.KeysViewModel
import me.whynbnb.dudu.ui.screens.ServerList.ServerListScreen
import me.whynbnb.dudu.ui.screens.ServerList.ServerListViewModel
import me.whynbnb.dudu.ui.screens.SessionBrowser.SessionBrowserScreen
import me.whynbnb.dudu.ui.screens.SessionBrowser.SessionBrowserViewModel
import me.whynbnb.dudu.ui.screens.SessionBrowser.SessionPickerStyle
import me.whynbnb.dudu.ui.screens.SessionBrowser.opensSessionBrowser
import me.whynbnb.dudu.ui.screens.Settings.SettingsBackupViewModel
import me.whynbnb.dudu.ui.screens.Settings.SettingsScreen
import me.whynbnb.dudu.ui.screens.Terminal.TerminalScreen
import me.whynbnb.dudu.ui.screens.Terminal.TerminalViewModel
import me.whynbnb.dudu.ui.security.VerificationResult
import me.whynbnb.dudu.ui.security.requireUserVerification
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun ApplicationNavController() {
    val navController = rememberNavController()
    val context = LocalContext.current
    val application = context.applicationContext as Application
    val lifecycleOwner = LocalLifecycleOwner.current
    var appUnlocked by rememberSaveable { mutableStateOf(false) }
    var unlockPromptRequested by rememberSaveable { mutableStateOf(false) }
    var appLockBlockedUntilToggle by rememberSaveable { mutableStateOf(false) }
    var backgroundedAtElapsed by remember { mutableStateOf(0L) }
    val lockPrefs = remember(application) { SettingsRepository.getInstance(application) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { source, event ->
            val isConfigChange =
                (source as? android.app.Activity)?.isChangingConfigurations == true
            if (isConfigChange) return@LifecycleEventObserver
            when (event) {
                Lifecycle.Event.ON_STOP -> {
                    backgroundedAtElapsed = SystemClock.elapsedRealtime()
                    if (
                        lockPrefs.appLockEnabled.value &&
                            lockPrefs.appLockDelaySeconds.value <= 0
                    ) {
                        appUnlocked = false
                        unlockPromptRequested = false
                        appLockBlockedUntilToggle = false
                    }
                }
                Lifecycle.Event.ON_START -> {
                    val since = backgroundedAtElapsed
                    if (
                        since > 0L &&
                            appUnlocked &&
                            lockPrefs.appLockEnabled.value
                    ) {
                        val delayMs = lockPrefs.appLockDelaySeconds.value * 1000L
                        if (SystemClock.elapsedRealtime() - since >= delayMs) {
                            appUnlocked = false
                            unlockPromptRequested = false
                            appLockBlockedUntilToggle = false
                        }
                    }
                    backgroundedAtElapsed = 0L
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val sessionRepository = remember(application) { TerminalSessionRepository.getInstance(application) }
    val tabToShow by sessionRepository.tabToShow.collectAsStateWithLifecycle()
    LaunchedEffect(tabToShow) {
        val tab = tabToShow ?: return@LaunchedEffect
        sessionRepository.tabShown()
        val hostId = tab.spec.hostId
        val current = navController.currentBackStackEntry
        val showing =
            if (hostId == null) {
                current?.destination?.route == "terminal/local"
            } else {
                current?.destination?.route?.startsWith("terminal/{id}") == true && current.arguments?.getLong("id") == hostId
            }
        if (!showing) {
            navController.navigate(if (hostId == null) "terminal/local" else "terminal/$hostId") {
                popUpTo("servers")
            }
        }
    }
    val pendingQuickAction by AppQuickActionStore.pending.collectAsStateWithLifecycle()
    LaunchedEffect(pendingQuickAction) {
        val action = pendingQuickAction ?: return@LaunchedEffect
        suspend fun openHost(hostId: Long) {
            val host =
                withContext(Dispatchers.IO) {
                    HostRepository(AppDatabase.getInstance(application).hostProfileDao())
                        .getById(hostId)
                } ?: return
            val settings = SettingsRepository.getInstance(application)
            val mustVerify = settings.requireAuthOnConnect.value || host.requireAuthOnConnect
            val route =
                if (host.opensSessionBrowser(settings.sessionPickerStyle.value, PluginManager.getInstance(application))) {
                    "sessions/${host.id}"
                } else {
                    "terminal/${host.id}"
                }
            if (!mustVerify) {
                navController.navigate(route)
            } else {
                requireUserVerification(
                    context = context,
                    title = context.getString(R.string.verification_connect_title),
                    subtitle = context.getString(R.string.verification_connect_subtitle),
                ) { result ->
                    if (result == VerificationResult.Success) {
                        navController.navigate(route)
                    }
                }
            }
        }
        when (action) {
            is AppQuickAction.OpenHost -> {
                AppQuickActionStore.consume(action)
                openHost(action.hostId)
            }
            is AppQuickAction.OpenSshLink -> {
                AppQuickActionStore.consume(action)
                val hosts =
                    withContext(Dispatchers.IO) {
                        HostRepository(AppDatabase.getInstance(application).hostProfileDao()).getAll()
                    }
                val match =
                    hosts.firstOrNull { host ->
                        host.transport != me.whynbnb.dudu.model.Transport.LocalShell &&
                            host.transport != me.whynbnb.dudu.model.Transport.Plugin &&
                            host.host.equals(action.host, ignoreCase = true) &&
                            host.port == action.port &&
                            (action.username.isBlank() ||
                                host.username.equals(action.username, ignoreCase = true))
                    }
                if (match != null) {
                    openHost(match.id)
                } else {
                    val route =
                        "servers/add?host=${Uri.encode(action.host)}" +
                            "&user=${Uri.encode(action.username)}" +
                            "&port=${action.port}"
                    navController.navigate(route) { launchSingleTop = true }
                }
            }
            else -> Unit
        }
    }

    NavHost(navController = navController, startDestination = "servers") {
        composable("servers") {
            val vm: ServerListViewModel =
                viewModel(factory = ServerListViewModel.factory(application))
            val settingsRepo = SettingsRepository.getInstance(application)
            val requireAuthOnConnect by
                settingsRepo.requireAuthOnConnect.collectAsStateWithLifecycle()
            val localShellEnabled by settingsRepo.localShellEnabled.collectAsStateWithLifecycle()
            val sessionPickerStyle by settingsRepo.sessionPickerStyle.collectAsStateWithLifecycle()
            val hosts by vm.hosts.collectAsStateWithLifecycle()
            val recentHosts by vm.recentHosts.collectAsStateWithLifecycle()
            val keys by vm.keys.collectAsStateWithLifecycle()
            val hostOrders by vm.hostOrders.collectAsStateWithLifecycle()
            val groupOrder by vm.groupOrder.collectAsStateWithLifecycle()
            val collapsedGroups by vm.collapsedGroups.collectAsStateWithLifecycle()
            val commandSnippets by settingsRepo.commandSnippets.collectAsStateWithLifecycle()
            val batchRun by vm.batchRun.collectAsStateWithLifecycle()
            val searchQuery by vm.search.collectAsStateWithLifecycle()
            ServerListScreen(
                hosts = hosts,
                recentHosts = recentHosts,
                keys = keys,
                hostOrders = hostOrders,
                groupOrder = groupOrder,
                collapsedGroups = collapsedGroups,
                searchQuery = searchQuery,
                onSearchChange = vm::updateSearchQuery,
                onAddServer = { navController.navigate("servers/add") },
                localShellEnabled = localShellEnabled,
                onOpenLocalShell = localShell@{
                        if (!localShellEnabled) return@localShell
                        if (!requireAuthOnConnect) {
                            navController.navigate("terminal/local")
                        } else {
                            requireUserVerification(
                                context = context,
                                title = context.getString(R.string.verification_local_shell_title),
                                subtitle = context.getString(R.string.verification_local_shell_subtitle),
                            ) { result ->
                                if (result == VerificationResult.Success) {
                                    navController.navigate("terminal/local")
                                }
                            }
                        }
                    },
                onEditServer = { id -> navController.navigate("servers/edit/$id") },
                onCopyServer = { id -> navController.navigate("servers/copy/$id") },
                onConnectServer = { id ->
                    val host = hosts.firstOrNull { it.id == id }
                    val hostRequiresAuth = host?.requireAuthOnConnect == true
                    val mustVerify = requireAuthOnConnect || hostRequiresAuth
                    val route =
                        if (host != null && host.opensSessionBrowser(sessionPickerStyle, PluginManager.getInstance(context))) "sessions/$id" else "terminal/$id"
                    if (!mustVerify) {
                        navController.navigate(route)
                    } else {
                        requireUserVerification(
                            context = context,
                            title = context.getString(R.string.verification_connect_title),
                            subtitle = context.getString(R.string.verification_connect_subtitle),
                        ) { result ->
                            if (result == VerificationResult.Success) {
                                navController.navigate(route)
                            }
                        }
                    }
                },
                onNewConnection = { id ->
                    val host = hosts.firstOrNull { it.id == id }
                    val hostRequiresAuth = host?.requireAuthOnConnect == true
                    val mustVerify = requireAuthOnConnect || hostRequiresAuth
                    val route = "terminal/$id?new=true"
                    if (!mustVerify) {
                        navController.navigate(route)
                    } else {
                        requireUserVerification(
                            context = context,
                            title = context.getString(R.string.verification_connect_title),
                            subtitle = context.getString(R.string.verification_connect_subtitle),
                        ) { result ->
                            if (result == VerificationResult.Success) {
                                navController.navigate(route)
                            }
                        }
                    }
                },
                onQuickConnect = vm::quickConnect,
                onDeleteServer = vm::deleteServer,
                onDeleteServers = vm::deleteServers,
                onTogglePin = vm::setPinned,
                onSetPinnedHosts = vm::setPinnedForHosts,
                onSetGroup = vm::setGroupForHosts,
                onReorderHosts = vm::reorderHosts,
                onSetGroupOrder = vm::setGroupOrder,
                onSetGroupCollapsed = vm::setGroupCollapsed,
                commandSnippets = commandSnippets,
                batchRun = batchRun,
                onRunBatchCommand = vm::startBatchCommand,
                onClearBatchCommand = vm::clearBatchCommand,
                onOpenSettings = { navController.navigate("settings") },
                onOpenGuide = { navController.navigate("guide") },
            )
        }
        composable(
            route = "guide?topic={topic}",
            arguments =
                listOf(
                    navArgument("topic") {
                        type = NavType.StringType
                        defaultValue = ""
                    },
                ),
        ) { backStackEntry ->
            GuideScreen(
                initialTopicId = backStackEntry.arguments?.getString("topic")?.takeIf { it.isNotBlank() },
                onBack = { navController.popBackStack() },
            )
        }
        composable("settings") {
            val settingsRepo = SettingsRepository.getInstance(application)
            val backupViewModel: SettingsBackupViewModel =
                viewModel(factory = SettingsBackupViewModel.factory(application))
            val keysViewModel: KeysViewModel =
                viewModel(factory = KeysViewModel.factory(application))
            val themeName by settingsRepo.themeName.collectAsStateWithLifecycle()
            val language by settingsRepo.language.collectAsStateWithLifecycle()
            val fontName by settingsRepo.fontName.collectAsStateWithLifecycle()
            val appLockEnabled by settingsRepo.appLockEnabled.collectAsStateWithLifecycle()
            val appLockDelaySeconds by
                settingsRepo.appLockDelaySeconds.collectAsStateWithLifecycle()
            val clipboardAutoClearSeconds by
                settingsRepo.clipboardAutoClearSeconds.collectAsStateWithLifecycle()
            val requireAuthOnConnect by
                settingsRepo.requireAuthOnConnect.collectAsStateWithLifecycle()
            val accessoryLayoutIds by settingsRepo.accessoryLayoutIds.collectAsStateWithLifecycle()
            val accessoryBarSingleRow by
                settingsRepo.accessoryBarSingleRow.collectAsStateWithLifecycle()
            val accessoryBarOnlyWithKeyboard by
                settingsRepo.accessoryBarOnlyWithKeyboard.collectAsStateWithLifecycle()
            val hideAccessoryBar by settingsRepo.hideAccessoryBar.collectAsStateWithLifecycle()
            val floatingToolboxEnabled by
                settingsRepo.floatingToolboxEnabled.collectAsStateWithLifecycle()
            val floatingControlsMode by
                settingsRepo.floatingControlsMode.collectAsStateWithLifecycle()
            val terminalToolboxMode by
                settingsRepo.terminalToolboxMode.collectAsStateWithLifecycle()
            val toolboxOrder by settingsRepo.toolboxOrder.collectAsStateWithLifecycle()
            val toolboxHiddenIds by settingsRepo.toolboxHiddenIds.collectAsStateWithLifecycle()
            val tabStripHidden by settingsRepo.tabStripHidden.collectAsStateWithLifecycle()
            val accessoryOneShotModifiers by
                settingsRepo.accessoryOneShotModifiers.collectAsStateWithLifecycle()
            val customKeyGroups by
                settingsRepo.terminalCustomKeyGroups.collectAsStateWithLifecycle()
            val showCustomActionsFab by
                settingsRepo.showCustomActionsFab.collectAsStateWithLifecycle()
            val builtinShortcuts by settingsRepo.builtinShortcuts.collectAsStateWithLifecycle()
            val commandSnippets by settingsRepo.commandSnippets.collectAsStateWithLifecycle()
            val tabMode by settingsRepo.terminalTabMode.collectAsStateWithLifecycle()
            val tabPlacement by settingsRepo.terminalTabPlacement.collectAsStateWithLifecycle()
            val sessionPickerStyle by settingsRepo.sessionPickerStyle.collectAsStateWithLifecycle()
            val localShellEnabled by settingsRepo.localShellEnabled.collectAsStateWithLifecycle()
            val keepScreenAwake by settingsRepo.keepScreenAwake.collectAsStateWithLifecycle()
            val hideStatusBar by settingsRepo.hideStatusBar.collectAsStateWithLifecycle()
            val hideNavigationBar by settingsRepo.hideNavigationBar.collectAsStateWithLifecycle()
            val hideScreenContents by settingsRepo.hideScreenContents.collectAsStateWithLifecycle()
            val disableAutocorrect by settingsRepo.disableAutocorrect.collectAsStateWithLifecycle()
            val remoteClipboardWriteEnabled by
                settingsRepo.remoteClipboardWriteEnabled.collectAsStateWithLifecycle()
            val clipboardHistoryEnabled by
                settingsRepo.clipboardHistoryEnabled.collectAsStateWithLifecycle()
            val autoReconnect by settingsRepo.autoReconnectEnabled.collectAsStateWithLifecycle()
            val restoreTabsEnabled by settingsRepo.restoreTabsEnabled.collectAsStateWithLifecycle()
            val diagnosticLoggingEnabled by
                settingsRepo.diagnosticLoggingEnabled.collectAsStateWithLifecycle()
            val settingsAdvancedVisible by
                settingsRepo.settingsAdvancedVisible.collectAsStateWithLifecycle()
            val ipv4Only by settingsRepo.ipv4Only.collectAsStateWithLifecycle()
            val reconnectMaxAttempts by
                settingsRepo.reconnectMaxAttempts.collectAsStateWithLifecycle()
            val sshKeepaliveSeconds by
                settingsRepo.sshKeepaliveSeconds.collectAsStateWithLifecycle()
            val themeMode by settingsRepo.themeMode.collectAsStateWithLifecycle()
            val terminalFontSize by settingsRepo.terminalFontSize.collectAsStateWithLifecycle()
            val terminalScrollbackLines by
                settingsRepo.terminalScrollbackLines.collectAsStateWithLifecycle()
            val bellVibrateEnabled by settingsRepo.bellVibrateEnabled.collectAsStateWithLifecycle()
            val bellSoundEnabled by settingsRepo.bellSoundEnabled.collectAsStateWithLifecycle()
            val lightThemeName by settingsRepo.lightThemeName.collectAsStateWithLifecycle()
            SettingsScreen(
                currentTheme = themeName,
                currentFont = fontName,
                appLockEnabled = appLockEnabled,
                appLockDelaySeconds = appLockDelaySeconds,
                onAppLockDelaySecondsChanged = settingsRepo::setAppLockDelaySeconds,
                requireAuthOnConnect = requireAuthOnConnect,
                localShellEnabled = localShellEnabled,
                keepScreenAwake = keepScreenAwake,
                hideStatusBar = hideStatusBar,
                hideNavigationBar = hideNavigationBar,
                hideScreenContents = hideScreenContents,
                disableAutocorrect = disableAutocorrect,
                remoteClipboardWriteEnabled = remoteClipboardWriteEnabled,
                clipboardHistoryEnabled = clipboardHistoryEnabled,
                clipboardAutoClearSeconds = clipboardAutoClearSeconds,
                onClipboardAutoClearSecondsChanged = settingsRepo::setClipboardAutoClearSeconds,
                autoReconnect = autoReconnect,
                restoreTabsEnabled = restoreTabsEnabled,
                onRestoreTabsEnabledChanged = settingsRepo::setRestoreTabsEnabled,
                diagnosticLoggingEnabled = diagnosticLoggingEnabled,
                onDiagnosticLoggingEnabledChanged = settingsRepo::setDiagnosticLoggingEnabled,
                settingsAdvancedVisible = settingsAdvancedVisible,
                onSettingsAdvancedVisibleChanged = settingsRepo::setSettingsAdvancedVisible,
                ipv4Only = ipv4Only,
                onIpv4OnlyChanged = settingsRepo::setIpv4Only,
                reconnectMaxAttempts = reconnectMaxAttempts,
                onReconnectMaxAttemptsChanged = settingsRepo::setReconnectMaxAttempts,
                sshKeepaliveSeconds = sshKeepaliveSeconds,
                onSshKeepaliveSecondsChanged = settingsRepo::setSshKeepaliveSeconds,
                currentAccessoryLayoutIds = accessoryLayoutIds,
                accessoryBarSingleRow = accessoryBarSingleRow,
                accessoryBarOnlyWithKeyboard = accessoryBarOnlyWithKeyboard,
                hideAccessoryBar = hideAccessoryBar,
                floatingToolboxEnabled = floatingToolboxEnabled,
                floatingControlsMode = floatingControlsMode,
                toolboxMode = terminalToolboxMode,
                toolboxOrder = toolboxOrder,
                toolboxHiddenIds = toolboxHiddenIds,
                tabStripHidden = tabStripHidden,
                accessoryOneShotModifiers = accessoryOneShotModifiers,
                currentTerminalCustomKeyGroups = customKeyGroups,
                showCustomActionsFab = showCustomActionsFab,
                onShowCustomActionsFabChanged = settingsRepo::setShowCustomActionsFab,
                builtinShortcuts = builtinShortcuts,
                onBuiltinShortcutsChanged = settingsRepo::setBuiltinShortcuts,
                commandSnippets = commandSnippets,
                onCommandSnippetsChanged = settingsRepo::setCommandSnippets,
                currentTabMode = tabMode,
                onTabModeChanged = settingsRepo::setTerminalTabMode,
                currentTabPlacement = tabPlacement,
                onTabPlacementChanged = settingsRepo::setTerminalTabPlacement,
                currentSessionPickerStyle = sessionPickerStyle,
                onSessionPickerStyleChanged = settingsRepo::setSessionPickerStyle,
                themeMode = themeMode,
                lightThemeName = lightThemeName,
                onThemeSelected = settingsRepo::setTheme,
                onThemeModeChanged = settingsRepo::setThemeMode,
                onLightThemeSelected = settingsRepo::setLightTheme,
                currentLanguage = language,
                onLanguageSelected = settingsRepo::setLanguage,
                onFontSelected = settingsRepo::setFont,
                onAppLockEnabledChanged = settingsRepo::setAppLockEnabled,
                onRequireAuthOnConnectChanged = settingsRepo::setRequireAuthOnConnect,
                onLocalShellEnabledChanged = settingsRepo::setLocalShellEnabled,
                onKeepScreenAwakeChanged = settingsRepo::setKeepScreenAwake,
                onHideStatusBarChanged = settingsRepo::setHideStatusBar,
                onHideNavigationBarChanged = settingsRepo::setHideNavigationBar,
                onHideScreenContentsChanged = settingsRepo::setHideScreenContents,
                onDisableAutocorrectChanged = settingsRepo::setDisableAutocorrect,
                onRemoteClipboardWriteEnabledChanged = settingsRepo::setRemoteClipboardWriteEnabled,
                onClipboardHistoryEnabledChanged = { enabled ->
                    settingsRepo.setClipboardHistoryEnabled(enabled)
                    if (!enabled) {
                        ClipboardHistoryRepository.getInstance(application).clear()
                    }
                },
                onAutoReconnectChanged = settingsRepo::setAutoReconnectEnabled,
                onAccessoryLayoutChanged = settingsRepo::setAccessoryLayoutIds,
                onAccessoryBarSingleRowChanged = settingsRepo::setAccessoryBarSingleRow,
                onAccessoryBarOnlyWithKeyboardChanged = settingsRepo::setAccessoryBarOnlyWithKeyboard,
                onHideAccessoryBarChanged = settingsRepo::setHideAccessoryBar,
                onFloatingToolboxEnabledChanged = settingsRepo::setFloatingToolboxEnabled,
                onFloatingControlsModeChanged = settingsRepo::setFloatingControlsMode,
                onToolboxModeChanged = settingsRepo::setTerminalToolboxMode,
                onToolboxOrderChanged = settingsRepo::setToolboxOrder,
                onToolboxItemHiddenChanged = settingsRepo::setToolboxItemHidden,
                onResetToolboxCustomization = settingsRepo::resetToolboxCustomization,
                onTabStripHiddenChanged = settingsRepo::setTabStripHidden,
                onAccessoryOneShotModifiersChanged = settingsRepo::setAccessoryOneShotModifiers,
                currentTerminalFontSize = terminalFontSize,
                onTerminalFontSizeChanged = settingsRepo::setTerminalFontSize,
                currentTerminalScrollbackLines = terminalScrollbackLines,
                onTerminalScrollbackLinesChanged = settingsRepo::setTerminalScrollbackLines,
                bellVibrateEnabled = bellVibrateEnabled,
                onBellVibrateEnabledChanged = settingsRepo::setBellVibrateEnabled,
                bellSoundEnabled = bellSoundEnabled,
                onBellSoundEnabledChanged = settingsRepo::setBellSoundEnabled,
                onTerminalCustomActionsChanged = settingsRepo::setTerminalCustomKeyGroups,
                backupViewModel = backupViewModel,
                keysViewModel = keysViewModel,
                onOpenGuide = { topic ->
                    navController.navigate(
                        if (topic.isNullOrBlank()) "guide" else "guide?topic=${Uri.encode(topic)}"
                    )
                },
                onBack = {
                    val currentRoute = navController.currentBackStackEntry?.destination?.route
                    if (currentRoute == "settings") {
                        navController.popBackStack()
                    }
                },
            )
        }
        composable(
            route = "servers/add?host={host}&user={user}&port={port}",
            arguments =
                listOf(
                    navArgument("host") {
                        type = NavType.StringType
                        defaultValue = ""
                    },
                    navArgument("user") {
                        type = NavType.StringType
                        defaultValue = ""
                    },
                    navArgument("port") {
                        type = NavType.IntType
                        defaultValue = 22
                    },
                ),
        ) { backStackEntry ->
            val linkHost = backStackEntry.arguments?.getString("host").orEmpty().takeIf { it.isNotBlank() }
            val linkUser = backStackEntry.arguments?.getString("user").orEmpty().takeIf { it.isNotBlank() }
            val linkPort = backStackEntry.arguments?.getInt("port") ?: 22
            val vm: AddServerViewModel =
                viewModel(
                    factory =
                        AddServerViewModel.factory(
                            application,
                            null,
                            initialHost = linkHost,
                            initialUsername = linkUser,
                            initialPort = if (linkHost != null) linkPort else null,
                        )
                )
            ServerFormRoute(vm, backStackEntry, navController)
        }
        composable(
            route = "servers/copy/{id}",
            arguments = listOf(navArgument("id") { type = NavType.LongType }),
        ) { backStackEntry ->
            val id = backStackEntry.arguments?.getLong("id")
            val vm: AddServerViewModel =
                viewModel(factory = AddServerViewModel.factory(application, null, copyFromHostId = id))
            AddServerScreen(vm = vm, onBack = { navController.popBackStack() })
        }
        composable(
            route = "servers/edit/{id}",
            arguments = listOf(navArgument("id") { type = NavType.LongType }),
        ) { backStackEntry ->
            val id = backStackEntry.arguments?.getLong("id")
            val vm: AddServerViewModel =
                viewModel(factory = AddServerViewModel.factory(application, id))
            ServerFormRoute(vm, backStackEntry, navController)
        }
        composable("servers/add-jump") {
            val vm: AddServerViewModel =
                viewModel(factory = AddServerViewModel.factory(application, null))
            AddServerScreen(
                vm = vm,
                onBack = { navController.popBackStack() },
                isJumpServer = true,
                onSaved = { savedId ->
                    navController.previousBackStackEntry
                        ?.savedStateHandle
                        ?.set(NEW_JUMP_HOST_ID, savedId)
                    navController.popBackStack()
                },
            )
        }
        composable("terminal/local") {
            val settingsRepo = SettingsRepository.getInstance(application)
            val localShellEnabled by settingsRepo.localShellEnabled.collectAsStateWithLifecycle()
            if (localShellEnabled) {
                val vm: TerminalViewModel =
                    viewModel(factory = TerminalViewModel.factory(application))
                TerminalScreen(
                    vm = vm,
                    hostId = null,
                    openLocalShell = true,
                    onOpenSettings = { navController.navigate("settings") },
                    onOpenHome = {
                        navController.popBackStack("servers", inclusive = false)
                    },
                    onBack = { navController.popBackStack() },
                )
            } else {
                LaunchedEffect(Unit) {
                    val popped = navController.popBackStack("servers", inclusive = false)
                    if (!popped) {
                        navController.navigate("servers") { launchSingleTop = true }
                    }
                }
            }
        }
        composable(
            route = "sessions/{id}",
            arguments = listOf(navArgument("id") { type = NavType.LongType }),
        ) { backStackEntry ->
            val id = backStackEntry.arguments?.getLong("id") ?: return@composable
            val vm: SessionBrowserViewModel = viewModel(factory = SessionBrowserViewModel.factory(application, id))
            SessionBrowserScreen(
                vm = vm,
                onOpen = { target, create ->
                    navController.navigate("terminal/$id?target=${Uri.encode(target)}&create=$create")
                },
                onBack = { navController.popBackStack() },
            )
        }
        composable(
            route = "terminal/{id}?target={target}&create={create}&new={new}",
            arguments =
                listOf(
                    navArgument("id") { type = NavType.LongType },
                    navArgument("target") { type = NavType.StringType; nullable = true; defaultValue = null },
                    navArgument("create") { type = NavType.BoolType; defaultValue = false },
                    navArgument("new") { type = NavType.BoolType; defaultValue = false },
                ),
        ) { backStackEntry ->
            val id = backStackEntry.arguments?.getLong("id")
            val vm: TerminalViewModel = viewModel(factory = TerminalViewModel.factory(application))
            val openTarget = backStackEntry.arguments?.getString("target")
            val back: () -> Unit = {
                if (navController.currentBackStackEntry?.id == backStackEntry.id) {
                    navController.popBackStack()
                    id?.let(TerminalSessionRepository.getInstance(application)::leaveHost)
                }
            }
            BackHandler(enabled = openTarget != null, onBack = back)
            TerminalScreen(
                vm = vm,
                hostId = id,
                openTarget = openTarget,
                createTarget = backStackEntry.arguments?.getBoolean("create") == true,
                newConnection = backStackEntry.arguments?.getBoolean("new") == true,
                onOpenSettings = { navController.navigate("settings") },
                onOpenHome = {
                    navController.popBackStack("servers", inclusive = false)
                },
                onBack = back,
            )
        }
    }

    val settingsRepo = SettingsRepository.getInstance(application)
    val appLockEnabled by settingsRepo.appLockEnabled.collectAsStateWithLifecycle()
    if (!appLockEnabled) {
        appUnlocked = false
        unlockPromptRequested = false
        appLockBlockedUntilToggle = false
    }
    LaunchedEffect(appLockEnabled, appUnlocked, unlockPromptRequested, appLockBlockedUntilToggle) {
        if (
            appLockEnabled && !appUnlocked && !unlockPromptRequested && !appLockBlockedUntilToggle
        ) {
            unlockPromptRequested = true
            requireUserVerification(
                context = context,
                title = context.getString(R.string.verification_unlock_title),
                subtitle = context.getString(R.string.verification_unlock_subtitle),
            ) { result ->
                appUnlocked = result == VerificationResult.Success
                if (result != VerificationResult.Success) {
                    appLockBlockedUntilToggle = true
                }
                unlockPromptRequested = false
            }
        }
    }
}

private const val NEW_JUMP_HOST_ID = "newJumpHostId"

@Composable
private fun ServerFormRoute(
    vm: AddServerViewModel,
    backStackEntry: NavBackStackEntry,
    navController: NavHostController,
) {
    val newJumpHostId by
        backStackEntry.savedStateHandle
            .getStateFlow<Long?>(NEW_JUMP_HOST_ID, null)
            .collectAsStateWithLifecycle()
    LaunchedEffect(newJumpHostId) {
        val id = newJumpHostId ?: return@LaunchedEffect
        vm.updateJumpHost(id)
        backStackEntry.savedStateHandle[NEW_JUMP_HOST_ID] = null
    }
    AddServerScreen(
        vm = vm,
        onBack = { navController.popBackStack() },
        onAddJumpServer = { navController.navigate("servers/add-jump") },
    )
}
