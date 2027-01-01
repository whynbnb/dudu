package me.whynbnb.dudu.data.repository

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject

/**
 * Local UI preferences for the server list: custom host order per section, group order, and
 * collapsed group state. Kept out of the host database so reordering never rewrites credentials.
 */
class ServerListPreferences(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _hostOrders = MutableStateFlow(loadHostOrders())
    val hostOrders: StateFlow<Map<String, List<Long>>> = _hostOrders.asStateFlow()

    private val _groupOrder = MutableStateFlow(loadStringList(KEY_GROUP_ORDER))
    val groupOrder: StateFlow<List<String>> = _groupOrder.asStateFlow()

    private val _collapsedGroups = MutableStateFlow(loadStringList(KEY_COLLAPSED_GROUPS).toSet())
    val collapsedGroups: StateFlow<Set<String>> = _collapsedGroups.asStateFlow()

    fun setHostOrder(sectionKey: String, orderedIds: List<Long>) {
        val updated = _hostOrders.value + (sectionKey to orderedIds)
        _hostOrders.value = updated
        val json = JSONObject()
        updated.forEach { (key, ids) ->
            val array = JSONArray()
            ids.forEach { array.put(it) }
            json.put(key, array)
        }
        prefs.edit().putString(KEY_HOST_ORDERS, json.toString()).apply()
    }

    fun setGroupOrder(groups: List<String>) {
        _groupOrder.value = groups
        prefs.edit().putString(KEY_GROUP_ORDER, encodeStringList(groups)).apply()
    }

    fun setGroupCollapsed(groupKey: String, collapsed: Boolean) {
        val updated =
            if (collapsed) _collapsedGroups.value + groupKey
            else _collapsedGroups.value - groupKey
        _collapsedGroups.value = updated
        prefs.edit().putString(KEY_COLLAPSED_GROUPS, encodeStringList(updated.toList())).apply()
    }

    private fun loadHostOrders(): Map<String, List<Long>> {
        val raw = prefs.getString(KEY_HOST_ORDERS, null) ?: return emptyMap()
        return runCatching {
            val json = JSONObject(raw)
            buildMap {
                json.keys().forEach { key ->
                    val array = json.optJSONArray(key) ?: return@forEach
                    val ids = buildList {
                        for (index in 0 until array.length()) {
                            val id = array.optLong(index, -1L)
                            if (id >= 0L) add(id)
                        }
                    }
                    put(key, ids)
                }
            }
        }.getOrDefault(emptyMap())
    }

    private fun loadStringList(key: String): List<String> {
        val raw = prefs.getString(key, null) ?: return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            buildList {
                for (index in 0 until array.length()) {
                    val value = array.optString(index, "")
                    if (value.isNotEmpty()) add(value)
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun encodeStringList(values: List<String>): String {
        val array = JSONArray()
        values.forEach { array.put(it) }
        return array.toString()
    }

    companion object {
        private const val PREFS_NAME = "dudu_server_list"
        private const val KEY_HOST_ORDERS = "host_orders"
        private const val KEY_GROUP_ORDER = "group_order"
        private const val KEY_COLLAPSED_GROUPS = "collapsed_groups"
    }
}
