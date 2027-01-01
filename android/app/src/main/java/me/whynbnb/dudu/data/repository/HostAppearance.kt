package me.whynbnb.dudu.data.repository

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
enum class HostColorTag {
    None,
    Red,
    Orange,
    Yellow,
    Green,
    Blue,
    Purple,
}

@Serializable
data class HostDisplayStyle(
    val colorTag: HostColorTag = HostColorTag.None,
    val production: Boolean = false,
) {
    val isDefault: Boolean
        get() = colorTag == HostColorTag.None && !production
}

@Serializable
private data class HostAppearanceState(
    val hosts: Map<String, HostDisplayStyle> = emptyMap(),
)

object HostAppearanceStore {
    private val json = Json { ignoreUnknownKeys = true }

    fun parse(raw: String?): Map<Long, HostDisplayStyle> {
        if (raw.isNullOrBlank()) return emptyMap()
        return try {
            val state = json.decodeFromString<HostAppearanceState>(raw)
            buildMap {
                state.hosts.forEach { (key, style) ->
                    val hostId = key.toLongOrNull() ?: return@forEach
                    if (hostId >= 0L && !style.isDefault) put(hostId, style)
                }
            }
        } catch (_: SerializationException) {
            emptyMap()
        } catch (_: IllegalArgumentException) {
            emptyMap()
        }
    }

    fun encode(styles: Map<Long, HostDisplayStyle>): String {
        val state =
            HostAppearanceState(
                hosts =
                    styles.entries
                        .filterNot { it.value.isDefault }
                        .associate { (hostId, style) -> hostId.toString() to style }
            )
        return json.encodeToString(state)
    }
}

class HostAppearancePreferences(context: Context) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _styles = MutableStateFlow(HostAppearanceStore.parse(prefs.getString(KEY_STYLES, null)))
    val styles: StateFlow<Map<Long, HostDisplayStyle>> = _styles.asStateFlow()

    fun styleFor(hostId: Long): HostDisplayStyle = _styles.value[hostId] ?: HostDisplayStyle()

    fun setStyle(hostId: Long, style: HostDisplayStyle) {
        val updated = _styles.value.toMutableMap()
        if (style.isDefault) updated.remove(hostId) else updated[hostId] = style
        _styles.value = updated
        prefs
            .edit()
            .putString(KEY_STYLES, HostAppearanceStore.encode(updated))
            .apply()
    }

    companion object {
        private const val PREFS_NAME = "dudu_host_appearance"
        private const val KEY_STYLES = "styles"
    }
}
