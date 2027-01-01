package me.whynbnb.dudu.model

import kotlinx.serialization.Serializable

@Serializable
enum class PortForwardType { Local, Remote, Dynamic }

@Serializable
data class PortForward(
    val type: PortForwardType = PortForwardType.Local,
    val localPort: Int,
    val destinationHost: String = DEFAULT_DESTINATION_HOST,
    val remotePort: Int,
) {
    val listenPort: Int
        get() =
            when (type) {
                PortForwardType.Local, PortForwardType.Dynamic -> localPort
                PortForwardType.Remote -> remotePort
            }

    val targetPort: Int
        get() =
            when (type) {
                PortForwardType.Local -> remotePort
                PortForwardType.Remote -> localPort
                PortForwardType.Dynamic -> 0
            }

    companion object {
        const val DEFAULT_DESTINATION_HOST = "localhost"
        const val MIN_PORT = 1
        const val MAX_PORT = 65535
        const val MIN_UNPRIVILEGED_PORT = 1024
    }
}

enum class PortForwardProblem { InvalidLocalPort, PrivilegedLocalPort, InvalidRemotePort, MissingHost, DuplicateListenPort }

fun PortForward.problem(others: List<PortForward>): PortForwardProblem? {
    val portRange = PortForward.MIN_PORT..PortForward.MAX_PORT
    if (localPort !in portRange) return PortForwardProblem.InvalidLocalPort
    if (type != PortForwardType.Remote && localPort < PortForward.MIN_UNPRIVILEGED_PORT) {
        return PortForwardProblem.PrivilegedLocalPort
    }
    if (type == PortForwardType.Dynamic) {
        if (others.any { it.type == type && it.listenPort == listenPort }) {
            return PortForwardProblem.DuplicateListenPort
        }
        return null
    }
    if (remotePort !in portRange) return PortForwardProblem.InvalidRemotePort
    if (destinationHost.isBlank()) return PortForwardProblem.MissingHost
    if (others.any { it.type == type && it.listenPort == listenPort }) return PortForwardProblem.DuplicateListenPort
    return null
}

val PortForward.label: String
    get() =
        when (type) {
            PortForwardType.Dynamic -> "D :$localPort (SOCKS5)"
            PortForwardType.Local -> "L $listenPort → $destinationHost:$targetPort"
            PortForwardType.Remote -> "R $listenPort → $destinationHost:$targetPort"
        }
