package me.whynbnb.dudu.service.ssh

import android.content.Context
import me.whynbnb.dudu.R
import me.whynbnb.dudu.model.AuthMethod
import me.whynbnb.dudu.model.HostProfile
import me.whynbnb.dudu.model.SshKey
import me.whynbnb.dudu.model.authPublicKeyOpenSsh
import me.whynbnb.dudu.service.tailnet.TailnetManager

data class BatchCommandOutcome(
    val exitCode: Int?,
    val output: String,
    val error: String?,
)

object BatchCommandRunner {
    fun run(
        context: Context,
        host: HostProfile,
        key: SshKey?,
        jumpHost: SshJumpHost?,
        command: String,
        ipv4Only: Boolean,
        timeoutMs: Long = 30_000L,
    ): BatchCommandOutcome {
        val appContext = context.applicationContext
        val hostKeyStore =
            HostKeyStore(
                appContext.getSharedPreferences(HostKeyStore.PREFS_NAME, Context.MODE_PRIVATE)
            )
        var hostKeyError: String? = null
        val policy =
            HostKeyPolicy { hostName, port, algorithm, keyBytes ->
                when (hostKeyStore.check(hostName, port, algorithm, keyBytes)) {
                    HostKeyCheck.Match -> true
                    is HostKeyCheck.Unknown -> {
                        hostKeyError =
                            appContext.getString(R.string.batch_command_hostkey_unknown)
                        false
                    }
                    is HostKeyCheck.Changed -> {
                        hostKeyError =
                            appContext.getString(R.string.batch_command_hostkey_changed)
                        false
                    }
                }
            }
        val service =
            NativeSshService(
                hostKeyPolicy = policy,
                dialer = TailnetManager.getInstance(appContext).network,
            )
        return try {
            service.use { ssh ->
                ssh.connect(
                    host = host.host,
                    port = host.port,
                    username = host.username,
                    authMethod = host.authMethod,
                    password = if (host.authMethod == AuthMethod.Password) host.password else "",
                    publicKeyOpenSsh = key?.authPublicKeyOpenSsh().orEmpty(),
                    privateKeyPem = key?.privateKeyPem.orEmpty(),
                    keyPassphrase = host.keyPassphrase,
                    ipv4Only = ipv4Only,
                    jumpHost = jumpHost,
                )
                if (!ssh.openExec(withExitEnvelope(command))) {
                    return BatchCommandOutcome(
                        exitCode = null,
                        output = "",
                        error = appContext.getString(R.string.batch_command_exec_failed),
                    )
                }
                readExecOutput(ssh, timeoutMs)
            }
        } catch (err: Throwable) {
            BatchCommandOutcome(
                exitCode = null,
                output = "",
                error = hostKeyError
                    ?: err.message?.takeIf { it.isNotBlank() }
                    ?: err.javaClass.simpleName,
            )
        }
    }

    private fun withExitEnvelope(command: String): String =
        "$command; printf '\nDUDU_EXIT:%s\n' \"\$?\""

    private fun readExecOutput(service: NativeSshService, timeoutMs: Long): BatchCommandOutcome {
        val output = StringBuilder()
        val deadline = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < deadline) {
            val chunk = service.read(4096)
            if (chunk != null && chunk.isNotEmpty()) {
                output.append(String(chunk, Charsets.UTF_8))
            } else if (service.isChannelEof()) {
                val text = output.toString()
                val marker = Regex("(?:^|\\n)DUDU_EXIT:(\\d+)\\s*$").find(text)
                return if (marker == null) {
                    BatchCommandOutcome(exitCode = null, output = text.trimEnd(), error = null)
                } else {
                    val exitCode = marker.groupValues.getOrNull(1)?.toIntOrNull()
                    val cleanOutput = text.substring(0, marker.range.first).trimEnd()
                    BatchCommandOutcome(exitCode = exitCode, output = cleanOutput, error = null)
                }
            } else {
                Thread.sleep(25)
            }
        }
        return BatchCommandOutcome(
            exitCode = null,
            output = output.toString().trimEnd(),
            error = "Command timed out",
        )
    }
}
