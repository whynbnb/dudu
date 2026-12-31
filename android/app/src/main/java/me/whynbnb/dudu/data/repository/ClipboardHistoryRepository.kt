package me.whynbnb.dudu.data.repository

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray

/**
 * Bounded, most-recent-first clipboard history persisted in private preferences.
 *
 * Recording is a no-op while the clipboard history setting is disabled. Entries are
 * capped by both count and per-entry length so large terminal selections cannot bloat
 * the preference file.
 */
class ClipboardHistoryRepository(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val settingsRepository = SettingsRepository.getInstance(context)

    private val _entries = MutableStateFlow(loadEntries())
    val entries: StateFlow<List<String>> = _entries.asStateFlow()

    fun record(text: String?) {
        if (!settingsRepository.clipboardHistoryEnabled.value) return
        if (text.isNullOrBlank()) return
        val stored = text.take(MAX_ENTRY_CHARS).takeIf { it.isNotBlank() } ?: return
        val updated = (listOf(stored) + _entries.value.filterNot { it == stored }).take(MAX_ENTRIES)
        persist(updated)
        _entries.value = updated
    }

    fun remove(text: String) {
        val updated = _entries.value.filterNot { it == text }
        persist(updated)
        _entries.value = updated
    }

    fun clear() {
        persist(emptyList())
        _entries.value = emptyList()
    }

    fun reload() {
        _entries.value = loadEntries()
    }

    private fun loadEntries(): List<String> {
        val raw = prefs.getString(KEY_ENTRIES, null) ?: return emptyList()
        return try {
            val array = JSONArray(raw)
            buildList {
                for (index in 0 until array.length()) {
                    val value = array.optString(index, "")
                    if (value.isNotBlank() && value.length <= MAX_ENTRY_CHARS) {
                        add(value)
                    }
                }
            }.take(MAX_ENTRIES)
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun persist(entries: List<String>) {
        val array = JSONArray()
        entries.forEach(array::put)
        prefs.edit().putString(KEY_ENTRIES, array.toString()).apply()
    }

    companion object {
        const val PREFS_NAME = "dudu_clipboard_history"
        private const val KEY_ENTRIES = "entries"
        const val MAX_ENTRIES = 30
        const val MAX_ENTRY_CHARS = 16_384

        @Volatile
        private var instance: ClipboardHistoryRepository? = null

        fun getInstance(context: Context): ClipboardHistoryRepository =
            instance ?: synchronized(this) {
                instance
                    ?: ClipboardHistoryRepository(context.applicationContext).also { instance = it }
            }
    }
}
