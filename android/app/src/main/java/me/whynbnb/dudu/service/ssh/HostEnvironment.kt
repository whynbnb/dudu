package me.whynbnb.dudu.service.ssh

import android.content.Context
import android.content.SharedPreferences
import me.whynbnb.dudu.data.security.SecretCipher

data class HostEnvironmentVariable(
    val key: String,
    val value: String,
)

object HostEnvironment {
    private val keyRegex = Regex("[A-Za-z_][A-Za-z0-9_]*")

    fun parse(text: String): List<HostEnvironmentVariable> {
        val variables = LinkedHashMap<String, String>()
        text.replace("\r\n", "\n").replace('\r', '\n').split('\n').forEach { rawLine ->
            var line = rawLine.trim()
            if (line.isEmpty() || line.startsWith("#")) return@forEach
            if (line.startsWith("export ")) line = line.removePrefix("export ").trim()
            val separator = line.indexOf('=')
            if (separator <= 0) return@forEach
            val key = line.substring(0, separator).trim()
            if (!keyRegex.matches(key)) return@forEach
            val rawValue = line.substring(separator + 1).trim()
            val value =
                if (
                    rawValue.length >= 2 &&
                        ((rawValue.startsWith("\"") && rawValue.endsWith("\"")) ||
                            (rawValue.startsWith("'") && rawValue.endsWith("'")))
                ) {
                    rawValue.substring(1, rawValue.length - 1)
                } else {
                    rawValue
                }
            variables[key] = value
        }
        return variables.map { (key, value) -> HostEnvironmentVariable(key, value) }
    }

    fun encode(variables: List<HostEnvironmentVariable>): String =
        variables.joinToString("\n") { "${it.key}=${it.value}" }

    fun normalizeText(text: String): String = encode(parse(text))

    fun mergeIntoPostConnect(environmentText: String, postConnectCommand: String?): String? {
        val variables = parse(environmentText)
        val post = postConnectCommand?.trim().orEmpty()
        if (variables.isEmpty()) return post.ifEmpty { null }
        val exports =
            variables.joinToString("; ") { "export ${it.key}=${shellQuote(it.value)}" }
        return if (post.isEmpty()) exports else "$exports; $post"
    }

    private fun shellQuote(value: String): String = "'" + value.replace("'", "'\\''") + "'"
}

class HostEnvironmentPreferences(context: Context) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun text(hostId: Long): String {
        val stored = prefs.getString(key(hostId), null) ?: return ""
        return SecretCipher.decrypt(stored)
    }

    fun setText(hostId: Long, text: String) {
        val normalized = HostEnvironment.normalizeText(text)
        if (normalized.isBlank()) {
            prefs.edit().remove(key(hostId)).apply()
            return
        }
        prefs.edit().putString(key(hostId), SecretCipher.encrypt(normalized)).apply()
    }

    fun commandFor(hostId: Long, postConnectCommand: String?): String? =
        HostEnvironment.mergeIntoPostConnect(text(hostId), postConnectCommand)

    private fun key(hostId: Long): String = "host_$hostId"

    companion object {
        private const val PREFS_NAME = "dudu_host_environment"
    }
}
