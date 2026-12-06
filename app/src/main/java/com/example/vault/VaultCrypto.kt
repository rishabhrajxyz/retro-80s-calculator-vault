package com.example.vault

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.security.KeyStore
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/**
 * Cryptographic primitives for the Hidden Vault:
 * - Password derivation: PBKDF2WithHmacSHA256 (salted, 120,000 iterations)
 * - Authenticated encryption: AES-256-GCM with fresh 12-byte IV per blob
 * - Master-key envelope wrapping so password changes never require re-encrypting files
 * - Optional Android Keystore wrapper for passwordless-after-trigger mode (files stay encrypted at rest)
 */
object VaultCrypto {
  const val PBKDF2_ITERATIONS = 120_000
  const val SALT_BYTES = 16
  const val KEY_BYTES = 32 // 256-bit AES
  const val GCM_IV_BYTES = 12
  private const val GCM_TAG_BITS = 128
  private const val KEYSTORE_PROVIDER = "AndroidKeyStore"
  private const val KEYSTORE_ALIAS = "rasio80_vault_keystore_wrap_v1"

  // Unambiguous Crockford-style characters (no 0/O, 1/I/L)
  private const val RECOVERY_ALPHABET = "ABCDEFGHJKMNPQRSTVWXYZ23456789"
  private val secureRandom = SecureRandom()

  fun randomBytes(length: Int): ByteArray = ByteArray(length).also { secureRandom.nextBytes(it) }

  fun generateMasterKey(): ByteArray = randomBytes(KEY_BYTES)

  fun deriveKey(secret: String, salt: ByteArray, iterations: Int = PBKDF2_ITERATIONS): ByteArray {
    val chars = secret.toCharArray()
    val spec = PBEKeySpec(chars, salt, iterations, KEY_BYTES * 8)
    return try {
      val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
      factory.generateSecret(spec).encoded
    } finally {
      chars.fill('\u0000')
      spec.clearPassword()
    }
  }

  /**
   * Produces a separate verifier digest derived from the KEK so the KEK itself is never stored.
   */
  fun computeKeyVerifier(derivedKey: ByteArray): ByteArray {
    val digest = MessageDigest.getInstance("SHA-256")
    digest.update("vault_verifier_v1:".toByteArray(Charsets.UTF_8))
    digest.update(derivedKey)
    return digest.digest()
  }

  fun constantTimeEquals(a: ByteArray, b: ByteArray): Boolean = MessageDigest.isEqual(a, b)

  /**
   * Encrypts [plaintext] using AES-256-GCM with a freshly generated 12-byte IV.
   * Wire format: [12-byte IV][ciphertext + 16-byte GCM authentication tag].
   */
  fun encryptAesGcm(keyBytes: ByteArray, plaintext: ByteArray): ByteArray {
    require(keyBytes.size == KEY_BYTES) { "AES-256 key must be 32 bytes" }
    val iv = randomBytes(GCM_IV_BYTES)
    val cipher = Cipher.getInstance("AES/GCM/NoPadding")
    val secretKey = SecretKeySpec(keyBytes, "AES")
    cipher.init(Cipher.ENCRYPT_MODE, secretKey, GCMParameterSpec(GCM_TAG_BITS, iv))
    val ciphertext = cipher.doFinal(plaintext)
    val output = ByteArray(GCM_IV_BYTES + ciphertext.size)
    System.arraycopy(iv, 0, output, 0, GCM_IV_BYTES)
    System.arraycopy(ciphertext, 0, output, GCM_IV_BYTES, ciphertext.size)
    return output
  }

  /**
   * Decrypts a payload created by [encryptAesGcm]. Throws AEADBadTagException on wrong key or tampering.
   */
  fun decryptAesGcm(keyBytes: ByteArray, payload: ByteArray): ByteArray {
    require(keyBytes.size == KEY_BYTES) { "AES-256 key must be 32 bytes" }
    require(payload.size > GCM_IV_BYTES + 16) { "Encrypted payload is truncated or invalid" }
    val iv = payload.copyOfRange(0, GCM_IV_BYTES)
    val ciphertext = payload.copyOfRange(GCM_IV_BYTES, payload.size)
    val cipher = Cipher.getInstance("AES/GCM/NoPadding")
    val secretKey = SecretKeySpec(keyBytes, "AES")
    cipher.init(Cipher.DECRYPT_MODE, secretKey, GCMParameterSpec(GCM_TAG_BITS, iv))
    return cipher.doFinal(ciphertext)
  }

  fun generateRecoveryKey(): String {
    val groups =
      List(6) {
        buildString(4) {
          repeat(4) {
            append(RECOVERY_ALPHABET[secureRandom.nextInt(RECOVERY_ALPHABET.length)])
          }
        }
      }
    return groups.joinToString("-")
  }

  fun normalizeRecoveryKey(input: String): String =
    input.uppercase().replace(Regex("[^A-Z0-9]"), "")

  fun wipe(bytes: ByteArray?) {
    bytes?.fill(0)
  }

  /**
   * Wraps the 32-byte Master Key with an Android Keystore AES-256-GCM key.
   * Used only when the user explicitly disables "Require password after trigger" so
   * stored files still remain encrypted at rest.
   */
  fun wrapWithAndroidKeystore(masterKey: ByteArray): ByteArray {
    val ksKey = getOrCreateKeystoreKey()
    val cipher = Cipher.getInstance("AES/GCM/NoPadding")
    cipher.init(Cipher.ENCRYPT_MODE, ksKey)
    val iv = cipher.iv
    val encrypted = cipher.doFinal(masterKey)
    val out = ByteArray(1 + iv.size + encrypted.size)
    out[0] = iv.size.toByte()
    System.arraycopy(iv, 0, out, 1, iv.size)
    System.arraycopy(encrypted, 0, out, 1 + iv.size, encrypted.size)
    return out
  }

  fun unwrapWithAndroidKeystore(wrapped: ByteArray): ByteArray {
    require(wrapped.size > 18) { "Invalid keystore blob" }
    val ivLen = wrapped[0].toInt() and 0xFF
    require(ivLen in 12..16 && wrapped.size > 1 + ivLen + 16) { "Corrupted keystore IV" }
    val iv = wrapped.copyOfRange(1, 1 + ivLen)
    val ciphertext = wrapped.copyOfRange(1 + ivLen, wrapped.size)
    val ksKey = getOrCreateKeystoreKey()
    val cipher = Cipher.getInstance("AES/GCM/NoPadding")
    cipher.init(Cipher.DECRYPT_MODE, ksKey, GCMParameterSpec(GCM_TAG_BITS, iv))
    return cipher.doFinal(ciphertext)
  }

  private fun getOrCreateKeystoreKey(): SecretKey {
    val keyStore = KeyStore.getInstance(KEYSTORE_PROVIDER).apply { load(null) }
    val existing = keyStore.getKey(KEYSTORE_ALIAS, null) as? SecretKey
    if (existing != null) return existing
    val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE_PROVIDER)
    val spec =
      KeyGenParameterSpec.Builder(
        KEYSTORE_ALIAS,
        KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
      )
        .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
        .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
        .setKeySize(256)
        .build()
    generator.init(spec)
    return generator.generateKey()
  }
}
