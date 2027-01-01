package me.whynbnb.dudu.ui.terminal

import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

object CommandSnippetTemplate {
    private val variableRegex = Regex("\\{\\{\\s*([A-Za-z_][A-Za-z0-9_]*)\\s*\\}\\}")
    val builtinVariables: Set<String> = setOf("host", "user", "port", "tab", "pwd")

    fun variables(command: String): List<String> {
        val seen = linkedSetOf<String>()
        variableRegex.findAll(command).forEach { match ->
            seen += match.groupValues[1]
        }
        return seen.toList()
    }

    fun customVariables(command: String): List<String> =
        variables(command).filterNot { it in builtinVariables }

    fun render(command: String, values: Map<String, String>): String =
        variableRegex.replace(command) { match ->
            val name = match.groupValues[1]
            values[name] ?: match.value
        }
}

@Serializable
data class CommandSnippetPack(
    val version: Int = 1,
    val snippets: List<CommandSnippet> = emptyList(),
)

object CommandSnippetPackCodec {
    private val json = Json { ignoreUnknownKeys = true; prettyPrint = true }

    fun encode(snippets: List<CommandSnippet>): String =
        json.encodeToString(CommandSnippetPack(snippets = CommandSnippetStore.normalize(snippets)))

    fun decode(raw: String): List<CommandSnippet>? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return null
        return try {
            val pack = json.decodeFromString<CommandSnippetPack>(trimmed)
            CommandSnippetStore.normalize(pack.snippets)
        } catch (_: SerializationException) {
            try {
                CommandSnippetStore.normalize(json.decodeFromString<List<CommandSnippet>>(trimmed))
            } catch (_: SerializationException) {
                null
            }
        } catch (_: IllegalArgumentException) {
            null
        }
    }

    fun merge(existing: List<CommandSnippet>, incoming: List<CommandSnippet>): List<CommandSnippet> {
        val existingKeys = existing.mapTo(HashSet()) { it.name.trim() to it.command.trim() }
        val additions =
            incoming.filter { snippet ->
                val key = snippet.name.trim() to snippet.command.trim()
                key !in existingKeys
            }
        return CommandSnippetStore.normalize(existing + additions)
    }
}
