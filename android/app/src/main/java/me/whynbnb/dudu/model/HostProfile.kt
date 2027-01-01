package me.whynbnb.dudu.model

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "host_profiles",
    indices = [Index(value = ["name"])],
)
data class HostProfile(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val host: String,
    val port: Int = 22,
    val username: String,
    val password: String = "",
    val keyId: Long? = null,
    val keyPassphrase: String = "",
    val transport: Transport = Transport.SSH,
    val authMethod: AuthMethod = AuthMethod.Password,
    @ColumnInfo(defaultValue = "0")
    val requireAuthOnConnect: Boolean = false,
    val postConnectCommand: String? = null,
    @ColumnInfo(defaultValue = "NULL")
    val multiplexer: MultiplexerType? = null,
    @ColumnInfo(defaultValue = "NULL")
    val jumpHostId: Long? = null,
    @ColumnInfo(defaultValue = "[]")
    val portForwards: List<PortForward> = emptyList(),
    @ColumnInfo(defaultValue = "NULL")
    val transportId: String? = null,
    @ColumnInfo(defaultValue = "''")
    val groupName: String = "",
    @ColumnInfo(defaultValue = "0")
    val pinned: Boolean = false,
)

fun HostProfile.canServeAsJumpHostFor(hostId: Long?): Boolean =
    id != hostId && transport != Transport.LocalShell && transport != Transport.Plugin

/** True when selecting this host as a jump host would create a cycle back to [targetId]. */
fun HostProfile.wouldCycleAsJumpHostFor(
    targetId: Long?,
    allHosts: List<HostProfile>,
): Boolean {
    if (targetId == null) return false
    val byId = allHosts.associateBy { it.id }
    var next = jumpHostId
    val seen = mutableSetOf<Long>()
    while (next != null && seen.add(next)) {
        if (next == targetId) return true
        next = byId[next]?.jumpHostId
    }
    return false
}
