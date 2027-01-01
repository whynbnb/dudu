package me.whynbnb.dudu.data.repository

import me.whynbnb.dudu.data.db.HostProfileDao
import me.whynbnb.dudu.data.security.decryptSecrets
import me.whynbnb.dudu.data.security.encryptSecrets
import me.whynbnb.dudu.model.HostProfile
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class HostRepository(private val dao: HostProfileDao) {
    fun observeAll(): Flow<List<HostProfile>> =
        dao.observeAll().map { hosts -> hosts.map { it.decryptSecrets() } }

    fun observeKeyUsageCounts(): Flow<Map<Long, Int>> =
        dao.observeKeyUsage().map { rows -> rows.associate { it.keyId to it.count } }

    suspend fun getById(id: Long): HostProfile? = dao.getById(id)?.decryptSecrets()

    suspend fun getAll(): List<HostProfile> = dao.getAll().map { it.decryptSecrets() }

    suspend fun upsert(profile: HostProfile): Long = dao.insert(profile.encryptSecrets())

    suspend fun delete(profile: HostProfile) = dao.deleteAndClearJumpHostReferences(profile)

    suspend fun clearKeyReference(keyId: Long) = dao.clearKeyReference(keyId)

    suspend fun setPinned(hostId: Long, pinned: Boolean) = dao.setPinned(hostId, pinned)
}
