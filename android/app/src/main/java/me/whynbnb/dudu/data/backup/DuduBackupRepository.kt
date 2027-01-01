package me.whynbnb.dudu.data.backup

import android.content.Context
import android.content.SharedPreferences
import androidx.room.withTransaction
import me.whynbnb.dudu.data.db.AppDatabase
import me.whynbnb.dudu.data.repository.ClipboardHistoryRepository
import me.whynbnb.dudu.data.repository.HostRepository
import me.whynbnb.dudu.data.repository.SettingsRepository
import me.whynbnb.dudu.data.repository.SshKeyRepository
import me.whynbnb.dudu.data.security.encryptSecrets
import me.whynbnb.dudu.model.HostProfile
import me.whynbnb.dudu.model.SshKey
import me.whynbnb.dudu.service.backup.DuduBackupCodec
import me.whynbnb.dudu.service.ssh.HostKeyStore

class DuduBackupRepository(
    private val db: AppDatabase,
    private val context: Context,
) {
    private val appContext = context.applicationContext

    suspend fun createBackup(passphrase: CharArray?): ByteArray {
        val payload = buildPayload()
        return if (passphrase != null && passphrase.isNotEmpty()) {
            DuduBackupCodec.encrypt(payload, passphrase)
        } else {
            DuduBackupCodec.encodePayload(payload)
        }
    }

    suspend fun createEncryptedBackup(passphrase: CharArray): ByteArray =
        createBackup(passphrase)

    private suspend fun buildPayload(): BackupPayload {
        val (keys, hosts) = db.withTransaction {
            SshKeyRepository(db.sshKeyDao()).getAll().map(BackupSshKey::fromEntity) to
                HostRepository(db.hostProfileDao()).getAll().map(BackupHostProfile::fromEntity)
        }
        return BackupPayload(
            keys = keys,
            hosts = hosts,
            preferences = readPreferenceFiles(),
        )
    }

    fun readBackup(
        bytes: ByteArray,
        passphrase: CharArray?,
    ): BackupPayload {
        if (DuduBackupCodec.isEncryptedContainer(bytes)) {
            if (passphrase == null || passphrase.isEmpty()) {
                throw BackupMasterKeyRequiredException()
            }
            return DuduBackupCodec.decrypt(bytes, passphrase)
        }
        return DuduBackupCodec.decodePayload(bytes)
    }

    fun readEncryptedBackup(
        bytes: ByteArray,
        passphrase: CharArray,
    ): BackupPayload = DuduBackupCodec.decrypt(bytes, passphrase)

    suspend fun planImport(payload: BackupPayload): BackupImportPlan {
        return DuduBackupImportPlanner.planImport(
            payload = payload,
            existingKeys = SshKeyRepository(db.sshKeyDao()).getAll(),
            existingHosts = HostRepository(db.hostProfileDao()).getAll(),
        )
    }

    suspend fun importPayload(payload: BackupPayload): BackupImportResult {
        val result = db.withTransaction {
            val plan = DuduBackupImportPlanner.planImport(
                payload = payload,
                existingKeys = SshKeyRepository(db.sshKeyDao()).getAll(),
                existingHosts = HostRepository(db.hostProfileDao()).getAll(),
            )
            applyImportPlan(plan)
        }
        val appliedPreferences = applyPreferenceFiles(payload.preferences)
        if (appliedPreferences > 0) {
            SettingsRepository.getInstance(appContext).reload()
            ClipboardHistoryRepository.getInstance(appContext).reload()
        }
        return result.copy(importedPreferenceEntries = appliedPreferences)
    }

    suspend fun importEncryptedBackup(
        bytes: ByteArray,
        passphrase: CharArray,
    ): BackupImportResult {
        val payload = readBackup(bytes, passphrase)
        return importPayload(payload)
    }

    private suspend fun applyImportPlan(plan: BackupImportPlan): BackupImportResult {
        val insertedKeyIdsByActionIndex = mutableMapOf<Int, Long>()
        plan.keyActions.forEachIndexed { index, action ->
            if (action is KeyImportAction.Insert) {
                check(action.key.id == 0L) { "Imported SSH keys must not preserve exported ids" }
                val localId = db.sshKeyDao().insertForImport(action.key.encryptSecrets())
                insertedKeyIdsByActionIndex[index] = localId
            }
        }

        var importedHosts = 0
        val localHostIdsByExportedId = mutableMapOf<Long, Long>()
        plan.hostActions.forEach { action ->
            check(action.host.id == 0L) { "Imported hosts must not preserve exported ids" }
            val localKeyId = action.keyActionIndex?.let { insertedKeyIdsByActionIndex[it] }
                ?: action.host.keyId
            val host = action.host.copy(keyId = localKeyId, jumpHostId = null).encryptSecrets()
            localHostIdsByExportedId[action.exportedId] = db.hostProfileDao().insertForImport(host)
            importedHosts += 1
        }
        plan.hostActions.forEach { action ->
            val exportedJumpHostId = action.exportedJumpHostId ?: return@forEach
            val localId = localHostIdsByExportedId.getValue(action.exportedId)
            val localJumpHostId = localHostIdsByExportedId.getValue(exportedJumpHostId)
            db.hostProfileDao().setJumpHostId(localId, localJumpHostId)
        }

        return BackupImportResult(
            importedKeys = plan.keyInsertCount,
            reusedKeys = plan.keyReuseCount,
            importedHosts = importedHosts,
            renamedKeys = plan.renamedKeyCount,
            renamedHosts = plan.renamedHostCount,
        )
    }

    private fun readPreferenceFiles(): List<BackupPreferenceFile> =
        BACKUP_PREFERENCE_FILES.map { fileName ->
            val all = appContext.getSharedPreferences(fileName, Context.MODE_PRIVATE).all
            val entries =
                all.mapNotNull { (key, value) -> toBackupPreference(key, value) }
                    .sortedBy { it.key }
            BackupPreferenceFile(name = fileName, entries = entries)
        }

    private fun toBackupPreference(key: String, value: Any?): BackupPreference? =
        when (value) {
            is Boolean ->
                BackupPreference(key = key, type = BackupPreferenceType.Boolean, booleanValue = value)
            is Int ->
                BackupPreference(key = key, type = BackupPreferenceType.Int, intValue = value)
            is Long ->
                BackupPreference(key = key, type = BackupPreferenceType.Long, longValue = value)
            is Float ->
                BackupPreference(key = key, type = BackupPreferenceType.Float, floatValue = value)
            is String ->
                BackupPreference(key = key, type = BackupPreferenceType.String, stringValue = value)
            is Set<*> ->
                BackupPreference(
                    key = key,
                    type = BackupPreferenceType.StringSet,
                    stringSetValue = value.filterIsInstance<String>().sorted(),
                )
            else -> null
        }

    private fun applyPreferenceFiles(files: List<BackupPreferenceFile>): Int {
        var applied = 0
        for (file in files) {
            if (file.name !in BACKUP_PREFERENCE_FILES) continue
            val prefs = appContext.getSharedPreferences(file.name, Context.MODE_PRIVATE)
            val editor = prefs.edit().clear()
            for (entry in file.entries) {
                applyPreference(editor, entry)
                applied += 1
            }
            editor.commit()
        }
        return applied
    }

    private fun applyPreference(editor: SharedPreferences.Editor, entry: BackupPreference) {
        when (entry.type) {
            BackupPreferenceType.String ->
                editor.putString(entry.key, entry.stringValue ?: "")
            BackupPreferenceType.Boolean ->
                editor.putBoolean(entry.key, entry.booleanValue ?: false)
            BackupPreferenceType.Int ->
                editor.putInt(entry.key, entry.intValue ?: 0)
            BackupPreferenceType.Long ->
                editor.putLong(entry.key, entry.longValue ?: 0L)
            BackupPreferenceType.Float ->
                editor.putFloat(entry.key, entry.floatValue ?: 0f)
            BackupPreferenceType.StringSet ->
                editor.putStringSet(entry.key, entry.stringSetValue.toSet())
        }
    }

    companion object {
        private val BACKUP_PREFERENCE_FILES =
            listOf(
                SettingsRepository.PREFS_NAME,
                HostKeyStore.PREFS_NAME,
                ClipboardHistoryRepository.PREFS_NAME,
            )
    }
}

data class BackupImportResult(
    val importedKeys: Int,
    val reusedKeys: Int,
    val importedHosts: Int,
    val renamedKeys: Int,
    val renamedHosts: Int,
    val importedPreferenceEntries: Int = 0,
)

fun buildBackupPayload(
    keys: List<SshKey>,
    hosts: List<HostProfile>,
): BackupPayload = BackupPayload(
    keys = keys.map(BackupSshKey::fromEntity),
    hosts = hosts.map(BackupHostProfile::fromEntity),
)
