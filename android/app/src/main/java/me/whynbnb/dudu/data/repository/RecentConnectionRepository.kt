package me.whynbnb.dudu.data.repository

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Most-recently-used host ids persisted in private preferences. Kept small and
 * separate from host records so deleting a host simply leaves a stale id that is
 * filtered out when read.
 */
class RecentConnectionRepository private constructor(context: Context) {
    private val prefs =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _hostIds = MutableStateFlow(loadIds())
    val hostIds: StateFlow<List<Long>> = _hostIds.asStateFlow()

    @Synchronized
    fun record(hostId: Long) {
        val updated = listOf(hostId) + _hostIds.value.filterNot { it == hostId }
        save(updated.take(MAX_ENTRIES))
    }

    @Synchronized
    fun remove(hostId: Long) {
        val current = _hostIds.value
        if (hostId !in current) return
        save(current.filterNot { it == hostId })
    }

    @Synchronized
    fun clear() {
        save(emptyList())
    }

    private fun loadIds(): List<Long> =
        parse(prefs.getString(KEY_HOST_IDS, null))

    private fun save(ids: List<Long>) {
        _hostIds.value = ids
        prefs.edit().putString(KEY_HOST_IDS, serialize(ids)).apply()
    }

    companion object {
        private const val PREFS_NAME = "dudu_recent_connections"
        private const val KEY_HOST_IDS = "host_ids"
        private const val MAX_ENTRIES = 8

        @Volatile
        private var instance: RecentConnectionRepository? = null

        fun getInstance(context: Context): RecentConnectionRepository =
            instance ?: synchronized(this) {
                instance
                    ?: RecentConnectionRepository(context.applicationContext).also { instance = it }
            }

        internal fun parse(raw: String?): List<Long> =
            raw.orEmpty()
                .split(',')
                .mapNotNull { it.trim().toLongOrNull() }
                .filter { it > 0L }
                .distinct()
                .take(MAX_ENTRIES)

        internal fun serialize(ids: List<Long>): String =
            ids.filter { it > 0L }.distinct().take(MAX_ENTRIES).joinToString(",")
    }
}
