package me.whynbnb.dudu.service.terminal

import android.content.Context
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** Non-secret metadata needed to rebuild an open tab after process death. */
@Serializable
data class SavedTabDescriptor(
    val id: String = "",
    val hostId: Long? = null,
    val displayName: String = "",
    val transport: String = "SSH",
    val multiplexer: String? = null,
    val multiplexerSessionName: String? = null,
    val multiplexerCreateIfMissing: Boolean = true,
    val multiplexerSessionAuto: Boolean? = null,
    val transportId: String? = null,
    val transportTarget: String? = null,
    val transportTargetCreates: Boolean = false,
    val customTitle: String? = null,
    val colorTag: String? = null,
    val pinned: Boolean = false,
)

@Serializable
data class SavedSessionSnapshot(
    val activeId: String? = null,
    val tabs: List<SavedTabDescriptor> = emptyList(),
)

object TabSessionPersistence {
    private const val PREFS_NAME = "dudu_session_tabs"
    private const val KEY_SNAPSHOT = "snapshot"

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun load(context: Context): SavedSessionSnapshot {
        val raw =
            context.applicationContext
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .getString(KEY_SNAPSHOT, null) ?: return SavedSessionSnapshot()
        return decode(raw)
    }

    fun save(context: Context, snapshot: SavedSessionSnapshot) {
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_SNAPSHOT, encode(snapshot))
            .apply()
    }

    fun clear(context: Context) {
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .remove(KEY_SNAPSHOT)
            .apply()
    }

    internal fun encode(snapshot: SavedSessionSnapshot): String =
        json.encodeToString(SavedSessionSnapshot.serializer(), snapshot)

    internal fun decode(raw: String): SavedSessionSnapshot =
        runCatching { json.decodeFromString(SavedSessionSnapshot.serializer(), raw) }
            .getOrDefault(SavedSessionSnapshot())

    private val autoHerdrSession = Regex("^dudu-[1-9][0-9]*$")

    /**
     * Older builds always created herdr's dudu-N session on first open, so persisted tabs
     * could point at an empty helper session instead of the user's existing herdr session.
     * Drop that auto-chosen name once so the next connect can adopt the running session.
     */
    internal fun migrateForRestore(descriptor: SavedTabDescriptor): SavedTabDescriptor {
        if (descriptor.multiplexerSessionAuto != null) return descriptor
        val legacyAutoHerdr =
            descriptor.multiplexer == "herdr" &&
                descriptor.multiplexerCreateIfMissing &&
                descriptor.multiplexerSessionName?.let { autoHerdrSession.matches(it) } == true
        return if (legacyAutoHerdr) {
            descriptor.copy(multiplexerSessionName = null, multiplexerSessionAuto = true)
        } else {
            descriptor.copy(multiplexerSessionAuto = false)
        }
    }

    internal fun descriptorOf(tab: TabSession): SavedTabDescriptor {
        val spec = tab.spec
        return SavedTabDescriptor(
            id = tab.id,
            hostId = spec.hostId,
            displayName = spec.displayName,
            transport = spec.transport.name,
            multiplexer = spec.multiplexer?.id,
            multiplexerSessionName = spec.multiplexerSessionName,
            multiplexerCreateIfMissing = spec.multiplexerCreateIfMissing,
            multiplexerSessionAuto = spec.multiplexerSessionAuto,
            transportId = spec.transportId,
            transportTarget = spec.transportTarget?.value,
            transportTargetCreates = spec.transportTarget?.creates ?: false,
            customTitle = tab.customTitle.value,
            colorTag = tab.colorTag.value?.name,
            pinned = tab.pinned.value,
        )
    }
}
