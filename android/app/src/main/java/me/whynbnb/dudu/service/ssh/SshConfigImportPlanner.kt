package me.whynbnb.dudu.service.ssh

import me.whynbnb.dudu.data.repository.HostRepository
import me.whynbnb.dudu.model.HostProfile
import me.whynbnb.dudu.model.Transport

/** Upserts parsed OpenSSH hosts, resolving ProxyJump aliases and linking port forwards. */
class SshConfigImportPlanner(
    private val hostRepository: HostRepository,
    private val parsed: List<ImportedSshHost>,
    existing: List<HostProfile>,
) {
    private val byName = existing.associateByTo(mutableMapOf()) { it.name.lowercase() }
    private val parsedByName = parsed.associateBy { it.name.lowercase() }
    private var imported = 0
    private var skipped = 0

    suspend fun run(): Pair<Int, Int> {
        for (item in parsed) {
            if (byName.containsKey(item.name.lowercase())) {
                skipped++
                continue
            }
            if (createHost(item, asJump = false, chain = emptySet()) == null) {
                skipped++
            }
        }
        return imported to skipped
    }

    private suspend fun resolveJump(spec: String, chain: Set<String>): Long? {
        val clean = spec.trim()
        if (clean.isEmpty()) return null
        val alias = clean.lowercase()
        byName[alias]?.let { return it.id }
        parsedByName[alias]?.let { return createHost(it, asJump = true, chain = chain) }
        var rest = clean
        var username = ""
        if (rest.contains('@')) {
            username = rest.substringBefore('@')
            rest = rest.substringAfter('@')
        }
        var port = 22
        val colon = rest.lastIndexOf(':')
        if (colon > 0) {
            port = rest.substring(colon + 1).toIntOrNull() ?: 22
            rest = rest.substring(0, colon)
        }
        val hostPart = rest.trim().trim('[', ']')
        if (hostPart.isEmpty()) return null
        val hostKey = hostPart.lowercase()
        byName[hostKey]?.let { return it.id }
        val profile =
            HostProfile(
                name = hostPart,
                host = hostPart,
                port = port.coerceIn(1, 65535),
                username = username.ifBlank { "root" },
                transport = Transport.SSH,
            )
        val id = hostRepository.upsert(profile)
        byName[hostKey] = profile.copy(id = id)
        imported++
        return id
    }

    private suspend fun createHost(
        item: ImportedSshHost,
        asJump: Boolean,
        chain: Set<String>,
    ): Long? {
        val key = item.name.lowercase()
        byName[key]?.let { return it.id }
        if (key in chain) return null
        val nextChain = chain + key
        var jumpId: Long? = null
        val jumpSpecs =
            item.proxyJump.split(',').map { it.trim() }.filter { it.isNotEmpty() }
        if (jumpSpecs.isNotEmpty()) {
            var previousJumpId: Long? = null
            for (spec in jumpSpecs) {
                val targetId = resolveJump(spec, nextChain) ?: continue
                if (previousJumpId != null && targetId != previousJumpId) {
                    val jumpProfile = hostRepository.getById(targetId)
                    if (jumpProfile != null && jumpProfile.jumpHostId == null) {
                        hostRepository.upsert(jumpProfile.copy(jumpHostId = previousJumpId))
                    }
                }
                previousJumpId = targetId
            }
            jumpId = previousJumpId
        }
        val profile =
            HostProfile(
                name = item.name,
                host = item.host,
                port = item.port,
                username = item.username.ifBlank { "root" },
                transport = Transport.SSH,
                jumpHostId = jumpId,
                portForwards = item.portForwards,
                groupName = item.groupName.trim(),
            )
        val id = hostRepository.upsert(profile)
        byName[key] = profile.copy(id = id)
        if (!asJump) imported++
        return id
    }
}
