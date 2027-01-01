package me.whynbnb.dudu.service.ssh

enum class PublicKeyInstallResult {
    Added,
    AlreadyPresent,
}

object SshPublicKeyInstaller {
    private const val ADDED_MARKER = "DUDU_KEY:ADDED"
    private const val ALREADY_MARKER = "DUDU_KEY:ALREADY"

    fun installCommand(publicKey: String): String? {
        val line = publicKey.trim()
        if (line.isEmpty() || line.contains('\n') || line.contains('\r')) return null
        val parts = line.split(Regex("\\s+"))
        if (parts.size < 2) return null
        val type = parts[0]
        if (!type.startsWith("ssh-") && !type.startsWith("ecdsa-") && !type.startsWith("sk-")) {
            return null
        }
        val blob = parts[1]
        if (blob.length < 16 || !blob.all { it.isLetterOrDigit() || it in "+/=-_" }) return null
        val quoted = singleQuote(line)
        return "umask 077 && mkdir -p \"\$HOME/.ssh\" && touch \"\$HOME/.ssh/authorized_keys\" && " +
            "(chmod 600 \"\$HOME/.ssh/authorized_keys\" || true) && " +
            "if grep -qxF $quoted \"\$HOME/.ssh/authorized_keys\"; then echo $ALREADY_MARKER; " +
            "else printf '%s\\n' $quoted >> \"\$HOME/.ssh/authorized_keys\" && echo $ADDED_MARKER; fi"
    }

    fun parseResult(output: String): PublicKeyInstallResult? =
        when {
            output.contains(ADDED_MARKER) -> PublicKeyInstallResult.Added
            output.contains(ALREADY_MARKER) -> PublicKeyInstallResult.AlreadyPresent
            else -> null
        }

    private fun singleQuote(value: String): String = "'" + value.replace("'", "'\\''") + "'"
}
