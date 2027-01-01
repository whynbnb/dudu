package me.whynbnb.dudu.data.security

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import me.whynbnb.dudu.model.HostProfile
import me.whynbnb.dudu.model.SshKey

/**
 * Encrypts small secrets (passwords, private keys, passphrases) with a key held
 * in Android Keystore. Values without the prefix are legacy plaintext and are
 * still readable; they get re-encrypted the next time they are saved.
 */
object SecretCipher {
    private const val PREFIX = "enc:v1:"
    private const val KEY_ALIAS = "dudu_secret_key"
    private const val TRANSFORMATION = "AES/GCM/NoPadding"
    private const val IV_LENGTH = 12
    private const val TAG_BITS = 128

    private val lock = Any()

    fun isEncrypted(value: String): Boolean = value.startsWith(PREFIX)

    fun encrypt(plain: String): String {
        if (plain.isEmpty() || isEncrypted(plain)) return plain
        return try {
            synchronized(lock) {
                val cipher = Cipher.getInstance(TRANSFORMATION)
                cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
                val iv = cipher.iv
                val ciphertext = cipher.doFinal(plain.toByteArray(Charsets.UTF_8))
                PREFIX + Base64.encodeToString(iv + ciphertext, Base64.NO_WRAP)
            }
        } catch (_: Throwable) {
            plain
        }
    }

    fun decrypt(value: String): String {
        if (!isEncrypted(value)) return value
        return try {
            synchronized(lock) {
                val payload = Base64.decode(value.removePrefix(PREFIX), Base64.NO_WRAP)
                if (payload.size <= IV_LENGTH) return value
                val iv = payload.copyOfRange(0, IV_LENGTH)
                val ciphertext = payload.copyOfRange(IV_LENGTH, payload.size)
                val cipher = Cipher.getInstance(TRANSFORMATION)
                cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), GCMParameterSpec(TAG_BITS, iv))
                String(cipher.doFinal(ciphertext), Charsets.UTF_8)
            }
        } catch (_: Throwable) {
            value
        }
    }

    private fun getOrCreateKey(): SecretKey {
        val keyStore = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (keyStore.getEntry(KEY_ALIAS, null) as? KeyStore.SecretKeyEntry)?.let { return it.secretKey }
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        generator.init(
            KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build(),
        )
        return generator.generateKey()
    }
}

fun HostProfile.encryptSecrets(): HostProfile =
    copy(
        password = SecretCipher.encrypt(password),
        keyPassphrase = SecretCipher.encrypt(keyPassphrase),
    )

fun HostProfile.decryptSecrets(): HostProfile =
    copy(
        password = SecretCipher.decrypt(password),
        keyPassphrase = SecretCipher.decrypt(keyPassphrase),
    )

fun SshKey.encryptSecrets(): SshKey =
    copy(
        privateKeyPem = SecretCipher.encrypt(privateKeyPem),
        passphrase = SecretCipher.encrypt(passphrase),
    )

fun SshKey.decryptSecrets(): SshKey =
    copy(
        privateKeyPem = SecretCipher.decrypt(privateKeyPem),
        passphrase = SecretCipher.decrypt(passphrase),
    )
