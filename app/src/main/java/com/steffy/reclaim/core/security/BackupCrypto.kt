package com.steffy.reclaim.core.security

import android.util.Base64
import org.json.JSONObject
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

class BackupCryptoException(message: String) : Exception(message)

/**
 * Optional offline passphrase encryption for `.lifeos` backups (ADR-008).
 * PBKDF2WithHmacSHA256 + AES/GCM/NoPadding, 100% JCA (no external/paid crypto).
 */
object BackupCrypto {
    const val FORMAT = "lifeos-encrypted-v1"
    const val KDF = "PBKDF2WithHmacSHA256"
    const val ITERATIONS = 120_000
    private const val KEY_BITS = 256
    private const val SALT_BYTES = 16
    private const val IV_BYTES = 12
    private const val TAG_BITS = 128

    fun isEncrypted(raw: String): Boolean = runCatching {
        JSONObject(raw).optString("format") == FORMAT
    }.getOrDefault(false)

    fun encrypt(plainJson: String, passphrase: String): String {
        if (passphrase.length < 6) throw BackupCryptoException("Passphrase must be at least 6 characters.")
        val random = SecureRandom()
        val salt = ByteArray(SALT_BYTES).also { random.nextBytes(it) }
        val iv = ByteArray(IV_BYTES).also { random.nextBytes(it) }
        val key = deriveKey(passphrase, salt)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(TAG_BITS, iv))
        val cipherBytes = cipher.doFinal(plainJson.toByteArray(Charsets.UTF_8))
        return JSONObject()
            .put("format", FORMAT)
            .put("kdf", KDF)
            .put("iterations", ITERATIONS)
            .put("saltB64", Base64.encodeToString(salt, Base64.NO_WRAP))
            .put("ivB64", Base64.encodeToString(iv, Base64.NO_WRAP))
            .put("cipherB64", Base64.encodeToString(cipherBytes, Base64.NO_WRAP))
            .toString(2)
    }

    fun decrypt(envelopeJson: String, passphrase: String): String {
        val root = runCatching { JSONObject(envelopeJson) }
            .getOrElse { throw BackupCryptoException("Backup file is not valid JSON.") }
        if (root.optString("format") != FORMAT) {
            throw BackupCryptoException("Not a LifeOs encrypted backup.")
        }
        val iterations = root.optInt("iterations", ITERATIONS).coerceIn(10_000, 600_000)
        val salt = decode(root.optString("saltB64"))
        val iv = decode(root.optString("ivB64"))
        val cipherBytes = decode(root.optString("cipherB64"))
        return try {
            val key = deriveKey(passphrase, salt, iterations)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(TAG_BITS, iv))
            String(cipher.doFinal(cipherBytes), Charsets.UTF_8)
        } catch (e: Exception) {
            throw BackupCryptoException("Wrong passphrase or corrupted backup file.")
        }
    }

    private fun deriveKey(passphrase: String, salt: ByteArray, iterations: Int = ITERATIONS): SecretKeySpec {
        val spec = PBEKeySpec(passphrase.toCharArray(), salt, iterations, KEY_BITS)
        val factory = SecretKeyFactory.getInstance(KDF)
        val keyBytes = factory.generateSecret(spec).encoded
        return SecretKeySpec(keyBytes, "AES")
    }

    private fun decode(value: String): ByteArray =
        runCatching { Base64.decode(value, Base64.NO_WRAP) }
            .getOrElse { throw BackupCryptoException("Corrupted backup encoding.") }
}
