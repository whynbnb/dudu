package me.whynbnb.dudu.data.repository

import android.app.Application
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.json.JSONArray
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ClipboardHistoryRepositoryTest {
    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext<Application>().applicationContext
        context.getSharedPreferences("dudu_clipboard_history", Context.MODE_PRIVATE)
            .edit().clear().commit()
        SettingsRepository.getInstance(context).setClipboardHistoryEnabled(true)
    }

    @Test
    fun `records most recent first and deduplicates`() = runBlocking {
        val repo = ClipboardHistoryRepository(context)
        repo.record("alpha")
        repo.record("beta")
        repo.record("alpha")

        assertEquals(listOf("alpha", "beta"), repo.entries.first())
    }

    @Test
    fun `respects limit and ignores blank entries`() = runBlocking {
        val repo = ClipboardHistoryRepository(context)
        repo.record("  ")
        repeat(ClipboardHistoryRepository.MAX_ENTRIES + 5) { index ->
            repo.record("entry-$index")
        }

        val entries = repo.entries.first()
        assertEquals(ClipboardHistoryRepository.MAX_ENTRIES, entries.size)
        assertEquals("entry-34", entries.first())
        assertTrue(entries.none { it.isBlank() })
    }

    @Test
    fun `disabled history does not record and clear removes entries`() = runBlocking {
        val repo = ClipboardHistoryRepository(context)
        repo.record("kept")
        SettingsRepository.getInstance(context).setClipboardHistoryEnabled(false)
        repo.record("ignored")
        assertEquals(listOf("kept"), repo.entries.first())

        repo.clear()
        assertEquals(emptyList<String>(), repo.entries.first())
    }

    @Test
    fun `reload picks up imported clipboard history`() = runBlocking {
        val repo = ClipboardHistoryRepository(context)
        repo.record("old")

        context.getSharedPreferences(ClipboardHistoryRepository.PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString("entries", JSONArray(listOf("imported")).toString())
            .commit()
        repo.reload()

        assertEquals(listOf("imported"), repo.entries.first())
    }

    @Test
    fun `entries persist across repository instances`() = runBlocking {
        ClipboardHistoryRepository(context).record("persisted")

        val reloaded = ClipboardHistoryRepository(context)
        assertEquals(listOf("persisted"), reloaded.entries.first())
    }
}
