package me.whynbnb.dudu.model

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "ssh_keys",
    indices = [Index(value = ["name"], unique = true)],
)
data class SshKey(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val algorithm: String = "RSA",
    val privateKeyPem: String,
    val publicKeyOpenSsh: String,
    val createdAtEpochMs: Long,
    @androidx.room.ColumnInfo(defaultValue = "''")
    val passphrase: String = "",
    @androidx.room.ColumnInfo(defaultValue = "''")
    val certificateOpenSsh: String = "",
)

/** Public key line presented during authentication; prefers an attached OpenSSH certificate. */
fun SshKey.authPublicKeyOpenSsh(): String =
    certificateOpenSsh.trim().takeIf { it.isNotEmpty() } ?: publicKeyOpenSsh

