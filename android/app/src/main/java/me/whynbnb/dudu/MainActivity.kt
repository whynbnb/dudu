package me.whynbnb.dudu

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.OpenableColumns
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.lifecycleScope
import me.whynbnb.dudu.data.db.AppDatabase
import me.whynbnb.dudu.data.repository.SettingsRepository
import me.whynbnb.dudu.data.security.encryptSecrets
import me.whynbnb.dudu.service.HostShortcutManager
import me.whynbnb.dudu.service.terminal.ProgramStatusNotifier
import me.whynbnb.dudu.ui.AppQuickAction
import me.whynbnb.dudu.ui.AppQuickActionStore
import me.whynbnb.dudu.service.terminal.TerminalSessionRepository
import me.whynbnb.dudu.ui.ApplicationNavController
import me.whynbnb.dudu.ui.theme.AppLocale
import me.whynbnb.dudu.ui.theme.DuduColors
import me.whynbnb.dudu.ui.theme.DuduTheme
import me.whynbnb.dudu.ui.theme.GhosttyThemeRegistry
import me.whynbnb.dudu.ui.theme.resolveActiveThemeName
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

class MainActivity : FragmentActivity() {
    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(
            AppLocale.wrap(newBase, SettingsRepository.readLanguage(newBase)),
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val settings = SettingsRepository.getInstance(this)
        var appliedLanguage = SettingsRepository.readLanguage(this)
        lifecycleScope.launch {
            settings.language.collect { language ->
                if (language != appliedLanguage) {
                    appliedLanguage = language
                    recreate()
                }
            }
        }
        lifecycleScope.launch {
            settings.hideScreenContents.collect { hideScreenContents ->
                if (hideScreenContents) {
                    window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
                } else {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                }
            }
        }
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(0x00000000),
            navigationBarStyle = SystemBarStyle.dark(0x00000000),
        )
        setContent {
            AppRoot()
        }
        if (savedInstanceState == null) showRequestedTab(intent)
        lifecycleScope.launch {
            withContext(Dispatchers.IO) {
                runCatching {
                    val db = AppDatabase.getInstance(application)
                    db.hostProfileDao().getAll().forEach { host ->
                        val encrypted = host.encryptSecrets()
                        if (encrypted.password != host.password ||
                            encrypted.keyPassphrase != host.keyPassphrase
                        ) {
                            db.hostProfileDao().update(encrypted)
                        }
                    }
                    db.sshKeyDao().getAll().forEach { key ->
                        val encrypted = key.encryptSecrets()
                        if (encrypted.privateKeyPem != key.privateKeyPem ||
                            encrypted.passphrase != key.passphrase
                        ) {
                            db.sshKeyDao().update(encrypted)
                        }
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        showRequestedTab(intent)
    }

    override fun onStart() {
        super.onStart()
        TerminalSessionRepository.getInstance(application).setVisible(true)
    }

    override fun onStop() {
        super.onStop()
        TerminalSessionRepository.getInstance(application).setVisible(false)
    }

    private fun showRequestedTab(intent: Intent?) {
        intent ?: return
        if (intent.action == Intent.ACTION_SEND || intent.action == Intent.ACTION_SEND_MULTIPLE) {
            handleShareIntent(intent)
            return
        }
        if (intent.action == Intent.ACTION_VIEW) {
            val link = me.whynbnb.dudu.service.ssh.SshLink.parse(intent.dataString)
            if (link != null) {
                intent.data = null
                AppQuickActionStore.request(
                    AppQuickAction.OpenSshLink(link.host, link.port, link.username)
                )
                return
            }
        }
        val hostId = intent.getLongExtra(HostShortcutManager.EXTRA_HOST_ID, -1L)
        if (hostId >= 0L) {
            intent.removeExtra(HostShortcutManager.EXTRA_HOST_ID)
            AppQuickActionStore.request(AppQuickAction.OpenHost(hostId))
            return
        }
        val quickAction = intent.getStringExtra(EXTRA_QUICK_ACTION)
        if (quickAction != null) {
            intent.removeExtra(EXTRA_QUICK_ACTION)
            val repo = TerminalSessionRepository.getInstance(application)
            if (quickAction == QUICK_ACTION_FILES) {
                AppQuickActionStore.request(AppQuickAction.OpenFiles(repo.activeTabId.value))
                repo.activeTabId.value?.let(repo::showTab)
            }
            return
        }
        val tabId = intent.getStringExtra(ProgramStatusNotifier.EXTRA_TAB_ID) ?: return
        intent.removeExtra(ProgramStatusNotifier.EXTRA_TAB_ID)
        TerminalSessionRepository.getInstance(application).showTab(tabId)
    }

    private fun handleShareIntent(intent: Intent) {
        val uris = linkedSetOf<Uri>()
        val clip = intent.clipData
        if (clip != null) {
            for (index in 0 until clip.itemCount) {
                clip.getItemAt(index).uri?.let(uris::add)
            }
        }
        if (intent.action == Intent.ACTION_SEND_MULTIPLE) {
            @Suppress("DEPRECATION")
            intent.getParcelableArrayListExtra<Uri>(Intent.EXTRA_STREAM)?.let(uris::addAll)
        } else {
            @Suppress("DEPRECATION")
            intent.getParcelableExtra<Uri>(Intent.EXTRA_STREAM)?.let(uris::add)
        }
        if (uris.isEmpty()) intent.data?.let(uris::add)
        val sharedText = intent.getCharSequenceExtra(Intent.EXTRA_TEXT)?.toString()
        intent.action = Intent.ACTION_MAIN
        intent.removeExtra(Intent.EXTRA_STREAM)
        if (uris.isEmpty() && sharedText.isNullOrEmpty()) return
        val repository = TerminalSessionRepository.getInstance(application)
        lifecycleScope.launch {
            val tabId =
                repository.activeTabId.value
                    ?: withTimeoutOrNull(2_500L) {
                        repository.activeTabId.filterNotNull().first()
                    }
            if (tabId == null) {
                Toast.makeText(this@MainActivity, R.string.share_no_session, Toast.LENGTH_SHORT)
                    .show()
                return@launch
            }
            if (uris.isNotEmpty()) {
                val paths =
                    withContext(Dispatchers.IO) {
                        uris.toList().mapIndexedNotNull { index, uri ->
                            val bytes =
                                runCatching {
                                        contentResolver.openInputStream(uri)?.use { it.readBytes() }
                                    }
                                    .getOrNull()
                            if (bytes == null) return@mapIndexedNotNull null
                            val name = shareFileName(uri, index)
                            runCatching {
                                    repository.uploadAttachmentToTab(tabId, bytes, name)
                                }
                                .getOrNull()
                        }
                    }
                if (paths.isEmpty()) {
                    Toast.makeText(
                            this@MainActivity,
                            R.string.share_upload_failed,
                            Toast.LENGTH_SHORT,
                        )
                        .show()
                    return@launch
                }
                val quoted = paths.joinToString(" ") { quoteSharePath(it) } + " "
                repository.writeTextToTab(tabId, quoted)
                Toast.makeText(
                        this@MainActivity,
                        resources.getQuantityString(
                            R.plurals.share_upload_complete,
                            paths.size,
                            paths.size,
                        ),
                        Toast.LENGTH_SHORT,
                    )
                    .show()
            } else if (!sharedText.isNullOrBlank()) {
                repository.writeTextToTab(tabId, sharedText)
                Toast.makeText(
                        this@MainActivity,
                        R.string.share_text_inserted,
                        Toast.LENGTH_SHORT,
                    )
                    .show()
            }
        }
    }

    private fun shareFileName(uri: Uri, index: Int): String {
        val queried =
            runCatching {
                    contentResolver
                        .query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                        ?.use { cursor ->
                            if (cursor.moveToFirst()) cursor.getString(0) else null
                        }
                }
                .getOrNull()
        return queried?.takeIf { it.isNotBlank() }
            ?: uri.lastPathSegment?.substringAfterLast('/')?.takeIf { it.isNotBlank() }
            ?: "shared_${System.currentTimeMillis()}_$index"
    }

    private fun quoteSharePath(path: String): String =
        "'" + path.replace("'", "'\\''") + "'"

    companion object {
        const val EXTRA_QUICK_ACTION = "me.whynbnb.dudu.extra.QUICK_ACTION"
        const val QUICK_ACTION_FILES = "files"
    }
}

@Composable
fun AppRoot() {
    val context = LocalContext.current
    GhosttyThemeRegistry.init(context)
    val settings = SettingsRepository.getInstance(context)
    val fontName by settings.fontName.collectAsStateWithLifecycle()
    val themeName by settings.themeName.collectAsStateWithLifecycle()
    val themeMode by settings.themeMode.collectAsStateWithLifecycle()
    val lightThemeName by settings.lightThemeName.collectAsStateWithLifecycle()
    val resolvedThemeName = resolveActiveThemeName(
        themeMode = themeMode,
        darkThemeName = themeName,
        lightThemeName = lightThemeName,
    )

    DuduTheme(themeName = resolvedThemeName, fontName = fontName) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(DuduColors.current.background),
        ) {
            ApplicationNavController()
        }
    }
}
