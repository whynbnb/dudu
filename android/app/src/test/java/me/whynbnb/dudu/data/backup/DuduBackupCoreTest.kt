package me.whynbnb.dudu.data.backup

import me.whynbnb.dudu.model.AuthMethod
import me.whynbnb.dudu.model.HostProfile
import me.whynbnb.dudu.model.MultiplexerType
import me.whynbnb.dudu.model.PortForward
import me.whynbnb.dudu.model.PortForwardType
import me.whynbnb.dudu.model.SshKey
import me.whynbnb.dudu.model.Transport
import me.whynbnb.dudu.service.backup.DuduBackupCodec
import me.whynbnb.dudu.service.backup.NativeBackupBridge
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test

class DuduBackupCoreTest {
    private companion object {
        const val ENCODED_NULL_LONG_SIZE = 1
    }

    @Test
    fun encryptedBackupRoundTripPreservesAllCurrentFields() {
        assumeNativeBackupAvailable()
        val payload = samplePayload()

        val encrypted = DuduBackupCodec.encrypt(payload, "correct horse".toCharArray())
        val decrypted = DuduBackupCodec.decrypt(encrypted, "correct horse".toCharArray())

        assertEquals(payload, decrypted)
        assertEquals("echo hello", decrypted.hosts.single().postConnectCommand)
        assertEquals(MultiplexerType.Tmux, decrypted.hosts.single().multiplexer)
        assertFalse(String(encrypted, Charsets.ISO_8859_1).contains("PRIVATE KEY"))
    }

    @Test(expected = InvalidBackupPassphraseException::class)
    fun wrongPassphraseFailsWithoutPayload() {
        assumeNativeBackupAvailable()
        val encrypted = DuduBackupCodec.encrypt(samplePayload(), "right".toCharArray())

        DuduBackupCodec.decrypt(encrypted, "wrong".toCharArray())
    }

    @Test
    fun encryptedBackupsUseFreshSaltAndIv() {
        assumeNativeBackupAvailable()
        val payload = samplePayload()

        val first = DuduBackupCodec.encrypt(payload, "same passphrase".toCharArray())
        val second = DuduBackupCodec.encrypt(payload, "same passphrase".toCharArray())

        assertFalse(first.contentEquals(second))
    }

    @Test(expected = InvalidBackupPassphraseException::class)
    fun encryptedBackupRejectsCiphertextTampering() {
        assumeNativeBackupAvailable()
        val encrypted = DuduBackupCodec.encrypt(samplePayload(), "right".toCharArray())
        encrypted[encrypted.lastIndex] = (encrypted[encrypted.lastIndex].toInt() xor 0x01).toByte()

        DuduBackupCodec.decrypt(encrypted, "right".toCharArray())
    }

    @Test(expected = BackupFormatException::class)
    fun encryptedBackupRejectsOversizedCiphertextBeforeAllocation() {
        assumeNativeBackupAvailable()
        val encrypted = DuduBackupCodec.encrypt(samplePayload(), "right".toCharArray())
        writeIntAt(
            encrypted,
            offset = ciphertextSizeOffset(encrypted),
            value = DuduBackupCodec.MAX_BACKUP_SIZE_BYTES + 1,
        )

        DuduBackupCodec.decrypt(encrypted, "right".toCharArray())
    }

    @Test(expected = BackupFormatException::class)
    fun payloadEncodeRejectsOversizedStrings() {
        val oversizedName = "x".repeat((4 * 1024 * 1024) + 1)

        DuduBackupCodec.encodePayload(
            samplePayload().copy(
                keys = listOf(BackupSshKey.fromEntity(sampleKey(name = oversizedName))),
            ),
        )
    }

    @Test
    fun importPlanReusesIdenticalKeysAndRenamesConflictingKeys() {
        val existing = sampleKey(id = 50L, name = "main")
        val conflicting = sampleKey(id = 1L, name = "main", privateKeyPem = "DIFFERENT")
        val identical = BackupSshKey.fromEntity(existing.copy(id = 2L))
        val payload = BackupPayload(
            keys = listOf(identical, BackupSshKey.fromEntity(conflicting)),
            hosts = emptyList(),
        )

        val plan = DuduBackupImportPlanner.planImport(
            payload = payload,
            existingKeys = listOf(existing),
            existingHosts = emptyList(),
        )

        assertEquals(1, plan.keyReuseCount)
        assertEquals(1, plan.keyInsertCount)
        val insert = plan.keyActions.filterIsInstance<KeyImportAction.Insert>().single()
        assertEquals("main-2", insert.key.name)
        assertEquals(0L, insert.key.id)
        assertTrue(insert.renamed)
    }

    @Test
    fun importPlanNeverPreservesExportedPrimaryKeys() {
        val payload = BackupPayload(
            keys = listOf(BackupSshKey.fromEntity(sampleKey(id = 10L, name = "new"))),
            hosts = listOf(BackupHostProfile.fromEntity(sampleHost(id = 10L, keyId = 10L))),
        )

        val plan = DuduBackupImportPlanner.planImport(
            payload = payload,
            existingKeys = listOf(sampleKey(id = 10L, name = "local")),
            existingHosts = listOf(sampleHost(id = 10L, name = "local-host", keyId = null)),
        )

        val insertKey = plan.keyActions.filterIsInstance<KeyImportAction.Insert>().single()
        val insertHost = plan.hostActions.single()
        assertEquals(0L, insertKey.key.id)
        assertEquals(0L, insertHost.host.id)
        assertEquals("new", insertKey.key.name)
        assertEquals("server", insertHost.host.name)
    }

    @Test
    fun importPlanRemapsHostsToReusedLocalKeyIds() {
        val existing = sampleKey(id = 77L, name = "main")
        val payload = BackupPayload(
            keys = listOf(BackupSshKey.fromEntity(existing.copy(id = 1L))),
            hosts = listOf(BackupHostProfile.fromEntity(sampleHost(id = 2L, keyId = 1L))),
        )

        val plan = DuduBackupImportPlanner.planImport(
            payload = payload,
            existingKeys = listOf(existing),
            existingHosts = emptyList(),
        )

        assertEquals(77L, plan.hostActions.single().host.keyId)
        assertNull(plan.hostActions.single().keyActionIndex)
    }

    @Test
    fun importPlanTracksInsertedKeyForDeferredHostRemap() {
        val payload = BackupPayload(
            keys = listOf(BackupSshKey.fromEntity(sampleKey(id = 1L, name = "main"))),
            hosts = listOf(BackupHostProfile.fromEntity(sampleHost(id = 2L, keyId = 1L))),
        )

        val plan = DuduBackupImportPlanner.planImport(
            payload = payload,
            existingKeys = emptyList(),
            existingHosts = emptyList(),
        )

        assertNull(plan.hostActions.single().host.keyId)
        assertEquals(0, plan.hostActions.single().keyActionIndex)
    }

    @Test(expected = BackupFormatException::class)
    fun importPlanRejectsMissingKeyReferences() {
        val payload = BackupPayload(
            keys = emptyList(),
            hosts = listOf(BackupHostProfile.fromEntity(sampleHost(id = 2L, keyId = 1L))),
        )

        DuduBackupImportPlanner.planImport(
            payload = payload,
            existingKeys = emptyList(),
            existingHosts = emptyList(),
        )
    }

    @Test
    fun payloadV4PreservesPluginTransportId() {
        val host = sampleHost(transport = Transport.Plugin).copy(transportId = "rex")
        val payload = samplePayload().copy(hosts = listOf(BackupHostProfile.fromEntity(host)))

        val decoded = DuduBackupCodec.decodePayload(DuduBackupCodec.encodePayload(payload))

        assertEquals(Transport.Plugin, decoded.hosts.single().transport)
        assertEquals("rex", decoded.hosts.single().transportId)
    }

    @Test
    fun payloadV3DefaultsTransportIdToNull() {
        val host = sampleHost(id = 3L, transport = Transport.SSH).copy(jumpHostId = 2L)
        val payload = samplePayload().copy(hosts = listOf(BackupHostProfile.fromEntity(host)))
        val v3 = DuduBackupCodec.encodePayload(payload, version = 3)

        val decoded = DuduBackupCodec.decodePayload(v3)

        assertNull(decoded.hosts.single().transportId)
        assertEquals(2L, decoded.hosts.single().jumpHostId)
        assertTrue(decoded.preferences.isEmpty())
    }

    @Test(expected = BackupFormatException::class)
    fun payloadDecodeRejectsUnknownEnums() {
        val payload = samplePayload().copy(
            hosts = listOf(BackupHostProfile.fromEntity(sampleHost(authMethod = AuthMethod.Key))),
        )
        val encoded = DuduBackupCodec.encodePayload(payload)
        replaceLastAscii(encoded, "Key", "Bog")

        DuduBackupCodec.decodePayload(encoded)
    }

    @Test
    fun payloadV2PreservesMultiplexerWithStableLowercaseId() {
        val encoded = DuduBackupCodec.encodePayload(samplePayload())
        val encodedText = String(encoded, Charsets.ISO_8859_1)
        val decoded = DuduBackupCodec.decodePayload(encoded)

        assertTrue(encodedText.contains("tmux"))
        assertFalse(encodedText.contains("Tmux"))
        assertEquals(MultiplexerType.Tmux, decoded.hosts.single().multiplexer)
    }

    @Test
    fun payloadV2ReadsLegacyEnumMultiplexerName() {
        val encoded = DuduBackupCodec.encodePayload(samplePayload())
        replaceLastAscii(encoded, "tmux", "Tmux")

        val decoded = DuduBackupCodec.decodePayload(encoded)

        assertEquals(MultiplexerType.Tmux, decoded.hosts.single().multiplexer)
    }

    @Test
    fun payloadV1DefaultsMultiplexerToNull() {
        val v1 = DuduBackupCodec.encodePayload(samplePayload(), version = 1)

        val decoded = DuduBackupCodec.decodePayload(v1)

        assertNull(decoded.hosts.single().multiplexer)
        assertEquals("echo hello", decoded.hosts.single().postConnectCommand)
    }

    @Test
    fun payloadV3PreservesJumpHostId() {
        val payload = jumpPayload()

        val decoded = DuduBackupCodec.decodePayload(DuduBackupCodec.encodePayload(payload))

        assertEquals(payload, decoded)
        assertEquals(2L, decoded.hosts.single { it.id == 3L }.jumpHostId)
    }

    @Test
    fun payloadV2DefaultsJumpHostToNull() {
        val v2 = DuduBackupCodec.encodePayload(samplePayload(), version = 2)

        val decoded = DuduBackupCodec.decodePayload(v2)

        assertNull(decoded.hosts.single().jumpHostId)
        assertEquals(MultiplexerType.Tmux, decoded.hosts.single().multiplexer)
    }

    @Test
    fun importPlanCarriesExportedJumpHostReference() {
        val plan = DuduBackupImportPlanner.planImport(
            payload = jumpPayload(),
            existingKeys = emptyList(),
            existingHosts = emptyList(),
        )

        val target = plan.hostActions.single { it.exportedId == 3L }
        assertEquals(2L, target.exportedJumpHostId)
        assertNull(plan.hostActions.single { it.exportedId == 2L }.exportedJumpHostId)
    }

    @Test(expected = BackupFormatException::class)
    fun importPlanRejectsMissingJumpHostReferences() {
        val payload = BackupPayload(
            keys = emptyList(),
            hosts = listOf(
                BackupHostProfile.fromEntity(
                    sampleHost(id = 3L, keyId = null, authMethod = AuthMethod.Password)
                        .copy(jumpHostId = 99L),
                ),
            ),
        )

        DuduBackupImportPlanner.planImport(payload, emptyList(), emptyList())
    }

    @Test(expected = BackupFormatException::class)
    fun importPlanRejectsSelfJumpHost() {
        val payload = BackupPayload(
            keys = emptyList(),
            hosts = listOf(
                BackupHostProfile.fromEntity(
                    sampleHost(id = 3L, keyId = null, authMethod = AuthMethod.Password)
                        .copy(jumpHostId = 3L),
                ),
            ),
        )

        DuduBackupImportPlanner.planImport(payload, emptyList(), emptyList())
    }

    @Test
    fun payloadV5PreservesPortForwardsAndPreferenceFiles() {
        val forwards = listOf(
            PortForward(
                type = PortForwardType.Local,
                localPort = 8080,
                destinationHost = "127.0.0.1",
                remotePort = 80,
            ),
            PortForward(
                type = PortForwardType.Remote,
                localPort = 9000,
                destinationHost = "localhost",
                remotePort = 3000,
            ),
        )
        val host = sampleHost().copy(portForwards = forwards)
        val preferences = listOf(
            BackupPreferenceFile(
                name = "dudu_settings",
                entries = listOf(
                    BackupPreference(
                        key = "theme_name",
                        type = BackupPreferenceType.String,
                        stringValue = "Dracula",
                    ),
                    BackupPreference(
                        key = "auto_reconnect_enabled",
                        type = BackupPreferenceType.Boolean,
                        booleanValue = true,
                    ),
                    BackupPreference(
                        key = "terminal_font_size_sp",
                        type = BackupPreferenceType.Float,
                        floatValue = 16.5f,
                    ),
                    BackupPreference(
                        key = "counter",
                        type = BackupPreferenceType.Long,
                        longValue = 42L,
                    ),
                    BackupPreference(
                        key = "level",
                        type = BackupPreferenceType.Int,
                        intValue = 7,
                    ),
                    BackupPreference(
                        key = "tags",
                        type = BackupPreferenceType.StringSet,
                        stringSetValue = listOf("a", "b"),
                    ),
                ),
            ),
        )
        val payload = samplePayload().copy(
            keys = emptyList(),
            hosts = listOf(BackupHostProfile.fromEntity(host)),
            preferences = preferences,
        )

        val decoded = DuduBackupCodec.decodePayload(DuduBackupCodec.encodePayload(payload))

        assertEquals(forwards, decoded.hosts.single().portForwards)
        assertEquals(preferences, decoded.preferences)
    }

    @Test
    fun payloadV4DefaultsPortForwardsAndPreferencesToEmpty() {
        val v4 = DuduBackupCodec.encodePayload(samplePayload(), version = 4)

        val decoded = DuduBackupCodec.decodePayload(v4)

        assertTrue(decoded.hosts.single().portForwards.isEmpty())
        assertTrue(decoded.preferences.isEmpty())
    }

    @Test
    fun containerMagicDetectionDistinguishesProtectedAndPlainBackups() {
        val plain = DuduBackupCodec.encodePayload(samplePayload())
        assertFalse(DuduBackupCodec.isEncryptedContainer(plain))
        assertTrue(DuduBackupCodec.isEncryptedContainer(byteArrayOf(0x43, 0x48, 0x42, 0x4b, 1, 2)))
        assertFalse(DuduBackupCodec.isEncryptedContainer(byteArrayOf(0x43, 0x48)))
    }

    @Test(expected = BackupFormatException::class)
    fun payloadDecodeRejectsMalformedBytes() {
        DuduBackupCodec.decodePayload(byteArrayOf(1, 2, 3))
    }

    private fun assumeNativeBackupAvailable() {
        assumeTrue("native backup bridge unavailable in this JVM", NativeBackupBridge().isLoaded())
    }

    private fun jumpPayload(): BackupPayload = BackupPayload(
        keys = listOf(BackupSshKey.fromEntity(sampleKey())),
        hosts = listOf(
            BackupHostProfile.fromEntity(sampleHost(id = 2L, name = "bastion", transport = Transport.SSH)),
            BackupHostProfile.fromEntity(
                sampleHost(id = 3L, name = "internal", transport = Transport.SSH).copy(jumpHostId = 2L),
            ),
        ),
    )

    private fun samplePayload(): BackupPayload = BackupPayload(
        keys = listOf(BackupSshKey.fromEntity(sampleKey())),
        hosts = listOf(BackupHostProfile.fromEntity(sampleHost())),
    )

    private fun sampleKey(
        id: Long = 1L,
        name: String = "main",
        privateKeyPem: String = "-----BEGIN PRIVATE KEY-----\nabc\n-----END PRIVATE KEY-----",
    ): SshKey = SshKey(
        id = id,
        name = name,
        algorithm = "ED25519",
        privateKeyPem = privateKeyPem,
        publicKeyOpenSsh = "ssh-ed25519 AAAA test",
        createdAtEpochMs = 1234L,
    )

    private fun sampleHost(
        id: Long = 2L,
        name: String = "server",
        keyId: Long? = 1L,
        authMethod: AuthMethod = AuthMethod.KeyWithPassphrase,
        transport: Transport = Transport.Mosh,
    ): HostProfile = HostProfile(
        id = id,
        name = name,
        host = "example.com",
        port = 2222,
        username = "salem",
        password = "saved-password",
        keyId = keyId,
        keyPassphrase = "key-passphrase",
        transport = transport,
        authMethod = authMethod,
        requireAuthOnConnect = true,
        postConnectCommand = "echo hello",
        multiplexer = MultiplexerType.Tmux,
    )

    @Test
    fun payloadV7PreservesCertificateAndV6DefaultsItEmpty() {
        val cert = "ssh-ed25519-cert-v01@openssh.com AAAAC3NzaC1lZDI1NTE5AAAAIOMqqnkVzrm0SdG6UOoqKLsabgH5C9okWi0dh2l9GKJl"
        val key =
            sampleKey().copy(certificateOpenSsh = cert)
        val payload = samplePayload().copy(keys = listOf(BackupSshKey.fromEntity(key)))

        val decoded = DuduBackupCodec.decodePayload(DuduBackupCodec.encodePayload(payload))
        assertEquals(cert, decoded.keys.single().certificateOpenSsh)

        val v6 = DuduBackupCodec.decodePayload(DuduBackupCodec.encodePayload(payload, version = 6))
        assertEquals("", v6.keys.single().certificateOpenSsh)
    }

    private val NULL_FIELD_SIZE = 1

    private fun encodedNullableStringSize(value: String): Int =
        1 + Int.SIZE_BYTES + value.toByteArray(Charsets.UTF_8).size

    private fun ciphertextSizeOffset(bytes: ByteArray): Int {
        var offset = Int.SIZE_BYTES * 5
        val saltSize = readIntAt(bytes, offset)
        offset += Int.SIZE_BYTES + saltSize
        val ivSize = readIntAt(bytes, offset)
        offset += Int.SIZE_BYTES + ivSize
        return offset
    }

    private fun readIntAt(bytes: ByteArray, offset: Int): Int {
        return ((bytes[offset].toInt() and 0xff) shl 24) or
            ((bytes[offset + 1].toInt() and 0xff) shl 16) or
            ((bytes[offset + 2].toInt() and 0xff) shl 8) or
            (bytes[offset + 3].toInt() and 0xff)
    }

    private fun writeIntAt(bytes: ByteArray, offset: Int, value: Int) {
        bytes[offset] = (value ushr 24).toByte()
        bytes[offset + 1] = (value ushr 16).toByte()
        bytes[offset + 2] = (value ushr 8).toByte()
        bytes[offset + 3] = value.toByte()
    }

    private fun replaceLastAscii(bytes: ByteArray, oldValue: String, newValue: String) {
        val oldBytes = oldValue.toByteArray(Charsets.UTF_8)
        val newBytes = newValue.toByteArray(Charsets.UTF_8)
        require(oldBytes.size == newBytes.size)
        var matchIndex = -1
        for (index in 0..bytes.size - oldBytes.size) {
            if (oldBytes.indices.all { offset -> bytes[index + offset] == oldBytes[offset] }) {
                matchIndex = index
            }
        }
        require(matchIndex >= 0)
        newBytes.copyInto(bytes, destinationOffset = matchIndex)
    }
}
