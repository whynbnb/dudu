package me.whynbnb.dudu.service.multiplexer

import me.whynbnb.dudu.plugin.api.RemoteMultiplexerSession

object MultiplexerSessionAllocator {
    private val duduSessionRegex = Regex("^dudu-([1-9][0-9]*)$")

    fun reusableDetachedDuduSessionName(
        remoteSessions: Collection<RemoteMultiplexerSession>,
        localSessionNames: Collection<String>,
    ): String? {
        val localNames = localSessionNames.toSet()
        return remoteSessions
            .asSequence()
            .filter { session -> !session.attached && session.name !in localNames }
            .mapNotNull { session ->
                duduSessionRegex
                    .matchEntire(session.name)
                    ?.groupValues
                    ?.getOrNull(1)
                    ?.toIntOrNull()
                    ?.let { index -> session.name to index }
            }
            .maxByOrNull { (_, index) -> index }
            ?.first
    }

    fun nextDuduSessionName(
        remoteSessions: Collection<RemoteMultiplexerSession>,
        localSessionNames: Collection<String>,
    ): String {
        val used = remoteSessions.mapTo(HashSet()) { it.name } + localSessionNames
        var index = 1
        while ("dudu-$index" in used) index += 1
        return "dudu-$index"
    }
}
