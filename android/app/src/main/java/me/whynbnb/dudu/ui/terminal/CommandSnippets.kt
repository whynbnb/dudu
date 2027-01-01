package me.whynbnb.dudu.ui.terminal

import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.UUID

@Serializable
data class CommandSnippet(
    val id: String = "",
    val name: String = "",
    val command: String = "",
)

object CommandSnippetStore {
    private val json = Json { ignoreUnknownKeys = true }

    fun normalize(snippets: List<CommandSnippet>): List<CommandSnippet> {
        val seenIds = mutableSetOf<String>()
        return snippets.mapNotNull { snippet ->
            val command = snippet.command.trim()
            if (command.isEmpty()) return@mapNotNull null
            val name = snippet.name.trim().ifBlank { command.lineSequence().first().take(32) }
            val id =
                snippet.id.trim().takeIf { it.isNotEmpty() && seenIds.add(it) }
                    ?: UUID.randomUUID().toString().also { seenIds.add(it) }
            CommandSnippet(id = id, name = name, command = command)
        }
    }

    fun parse(raw: String?): List<CommandSnippet> {
        if (raw.isNullOrBlank()) return emptyList()
        return try {
            normalize(json.decodeFromString<List<CommandSnippet>>(raw))
        } catch (_: SerializationException) {
            emptyList()
        }
    }

    fun serialize(snippets: List<CommandSnippet>): String =
        json.encodeToString(normalize(snippets))
}
