package me.whynbnb.dudu.ui.screens.Terminal

/** Built-in tools that can appear in the floating terminal toolbox and docked sidebar. */
enum class TerminalToolboxItem(val id: String, val hideable: Boolean = true) {
    Tabs("tabs"),
    NewConnection("new"),
    Files("files"),
    Clipboard("clipboard"),
    Prompt("prompt"),
    Snippets("snippets"),
    AttachFile("attach"),
    PasteImage("paste_image"),
    Broadcast("broadcast"),
    Links("links"),
    Git("git"),
    Agent("agent"),
    Search("search"),
    Refresh("refresh"),
    Transcript("log"),
    TabStrip("tab_strip"),
    AccessoryBar("accessory"),
    OverlayLayout("float"),
    Settings("settings", hideable = false),
    ;

    companion object {
        fun fromId(id: String): TerminalToolboxItem? = entries.firstOrNull { it.id == id }
    }
}

/** Normalizes and resolves user ordering/visibility for the terminal toolbox. */
object TerminalToolboxStore {
    val defaultOrder: List<String> = TerminalToolboxItem.entries.map { it.id }

    fun normalizeOrder(ids: Collection<String>): List<String> {
        val known = TerminalToolboxItem.entries.map { it.id }.toSet()
        val result = LinkedHashSet<String>()
        ids.forEach { id ->
            if (id in known) result += id
        }
        defaultOrder.forEach { result += it }
        return result.toList()
    }

    fun normalizeHidden(ids: Collection<String>): Set<String> {
        val hideable = TerminalToolboxItem.entries.filter { it.hideable }.map { it.id }.toSet()
        return ids.filter { it in hideable }.toSet()
    }

    fun visibleItems(order: Collection<String>, hiddenIds: Collection<String>): List<TerminalToolboxItem> {
        val hidden = normalizeHidden(hiddenIds)
        return normalizeOrder(order).mapNotNull { id ->
            TerminalToolboxItem.fromId(id)?.takeIf { it.id !in hidden }
        }
    }

    fun parseOrder(raw: String?): List<String> =
        if (raw.isNullOrBlank()) defaultOrder
        else normalizeOrder(raw.split(',').map(String::trim).filter(String::isNotEmpty))

    fun parseHidden(raw: String?): Set<String> =
        if (raw.isNullOrBlank()) emptySet()
        else normalizeHidden(raw.split(',').map(String::trim).filter(String::isNotEmpty))

    fun serialize(ids: Collection<String>): String = ids.joinToString(separator = ",")
}
