package me.whynbnb.dudu.service.ssh

/** Helpers for OpenSSH user certificate public key lines (id_ed25519-cert.pub). */
object OpenSshCertificate {
    private const val CERT_SUFFIX = "-cert-v01@openssh.com"

    /** Returns a compact `type base64` line, or null when [raw] is not a certificate. */
    fun normalize(raw: String): String? {
        val line =
            raw.lineSequence()
                .map { it.trim() }
                .firstOrNull { it.isNotEmpty() && !it.startsWith("#") }
                ?: return null
        val tokens = line.split(Regex("\\s+"))
        if (tokens.size < 2) return null
        val type = tokens[0]
        if (!type.endsWith(CERT_SUFFIX)) return null
        val keyData = tokens[1]
        if (keyData.isEmpty()) return null
        return "$type $keyData"
    }
}
