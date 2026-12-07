package com.example.vault

import android.content.Context
import android.content.pm.PackageManager
import android.hardware.biometrics.BiometricManager
import android.hardware.biometrics.BiometricPrompt
import android.os.Build
import android.os.CancellationSignal
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyPermanentlyInvalidatedException
import android.security.keystore.KeyProperties
import java.security.KeyStore
import java.util.concurrent.Executor
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

enum class BiometricAvailability {
  AVAILABLE,
  NOT_ENROLLED,
  UNAVAILABLE,
}

/**
 * Cryptographic biometric unlock backed by Android Keystore AES-256-GCM and native
 * BiometricPrompt (API 28+). The Vault Master Key is wrapped with a biometric-gated
 * hardware key so biometric authentication actually unlocks the cryptographic key
 * rather than acting as a UI-only bypass.
 */
object VaultBiometricHelper {
  private const val KEYSTORE_PROVIDER = "AndroidKeyStore"
  private const val BIOMETRIC_KEY_ALIAS = "rasio80_vault_biometric_wrap_v1"
  private const val GCM_TAG_BITS = 128

  fun checkAvailability(context: Context): BiometricAvailability {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) {
      return BiometricAvailability.UNAVAILABLE
    }
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
      val bm = context.getSystemService(BiometricManager::class.java)
        ?: return BiometricAvailability.UNAVAILABLE
      return when (bm.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG)) {
        BiometricManager.BIOMETRIC_SUCCESS -> BiometricAvailability.AVAILABLE
        BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED -> BiometricAvailability.NOT_ENROLLED
        else -> BiometricAvailability.UNAVAILABLE
      }
    }
    if (Build.VERSION.SDK_INT == Build.VERSION_CODES.Q) {
      val bm = context.getSystemService(BiometricManager::class.java)
        ?: return BiometricAvailability.UNAVAILABLE
      @Suppress("DEPRECATION")
      return when (bm.canAuthenticate()) {
        BiometricManager.BIOMETRIC_SUCCESS -> BiometricAvailability.AVAILABLE
        BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED -> BiometricAvailability.NOT_ENROLLED
        else -> BiometricAvailability.UNAVAILABLE
      }
    }
    val hasFingerprint =
      context.packageManager.hasSystemFeature(PackageManager.FEATURE_FINGERPRINT)
    return if (hasFingerprint) BiometricAvailability.AVAILABLE else BiometricAvailability.UNAVAILABLE
  }

  fun deleteBiometricKey() {
    runCatching {
      val keyStore = KeyStore.getInstance(KEYSTORE_PROVIDER).apply { load(null) }
      if (keyStore.containsAlias(BIOMETRIC_KEY_ALIAS)) {
        keyStore.deleteEntry(BIOMETRIC_KEY_ALIAS)
      }
    }
  }

  /**
   * Generates a fresh biometric-bound Android Keystore key, prompts the user for
   * strong biometric confirmation, and encrypts [masterKey] using the authenticated Cipher.
   */
  fun promptEnrollMasterKey(
    context: Context,
    masterKey: ByteArray,
    onSuccess: (wrappedBlob: ByteArray) -> Unit,
    onError: (String) -> Unit,
  ) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) {
      onError("Biometric unlock requires Android 9 or newer.")
      return
    }
    val cipher =
      try {
        deleteBiometricKey()
        val key = createBiometricKeystoreKey()
        Cipher.getInstance("AES/GCM/NoPadding").apply {
          init(Cipher.ENCRYPT_MODE, key)
        }
      } catch (e: Exception) {
        onError(e.message ?: "Unable to initialize biometric key on this device.")
        return
      }

    val masterKeyCopy = masterKey.copyOf()
    val executor: Executor = context.mainExecutor
    val cancelSignal = CancellationSignal()
    val prompt =
      BiometricPrompt.Builder(context)
        .setTitle("Enable Biometric Unlock")
        .setSubtitle("Confirm with your fingerprint or biometric sensor")
        .setNegativeButton("Cancel", executor) { _, _ ->
          VaultCrypto.wipe(masterKeyCopy)
        }
        .build()

    prompt.authenticate(
      BiometricPrompt.CryptoObject(cipher),
      cancelSignal,
      executor,
      object : BiometricPrompt.AuthenticationCallback() {
        override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
          try {
            val authCipher =
              result.cryptoObject?.cipher ?: error("Biometric cipher unavailable.")
            val iv = authCipher.iv
            val encrypted = authCipher.doFinal(masterKeyCopy)
            val packed = ByteArray(1 + iv.size + encrypted.size)
            packed[0] = iv.size.toByte()
            System.arraycopy(iv, 0, packed, 1, iv.size)
            System.arraycopy(encrypted, 0, packed, 1 + iv.size, encrypted.size)
            onSuccess(packed)
          } catch (e: Exception) {
            onError(e.message ?: "Failed to bind biometric key.")
          } finally {
            VaultCrypto.wipe(masterKeyCopy)
          }
        }

        override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
          VaultCrypto.wipe(masterKeyCopy)
          if (
            errorCode != BiometricPrompt.BIOMETRIC_ERROR_USER_CANCELED &&
              errorCode != BiometricPrompt.BIOMETRIC_ERROR_CANCELED
          ) {
            onError(errString.toString())
          }
        }
      },
    )
  }

  /**
   * Displays a discreet neutral biometric prompt (zero "vault" wording) and uses the
   * hardware-authenticated Cipher to unwrap the 32-byte Master Key.
   */
  fun promptUnlockMasterKey(
    context: Context,
    wrappedBlob: ByteArray,
    onSuccess: (masterKey: ByteArray) -> Unit,
    onFallbackToPin: () -> Unit,
    onInvalidated: () -> Unit,
  ) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) {
      onFallbackToPin()
      return
    }
    if (wrappedBlob.size <= 18) {
      onInvalidated()
      return
    }
    val ivLen = wrappedBlob[0].toInt() and 0xFF
    if (ivLen !in 12..16 || wrappedBlob.size <= 1 + ivLen + 16) {
      onInvalidated()
      return
    }
    val iv = wrappedBlob.copyOfRange(1, 1 + ivLen)
    val ciphertext = wrappedBlob.copyOfRange(1 + ivLen, wrappedBlob.size)

    val cipher =
      try {
        val keyStore = KeyStore.getInstance(KEYSTORE_PROVIDER).apply { load(null) }
        val key = keyStore.getKey(BIOMETRIC_KEY_ALIAS, null) as? SecretKey
        if (key == null) {
          onInvalidated()
          return
        }
        Cipher.getInstance("AES/GCM/NoPadding").apply {
          init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
        }
      } catch (_: KeyPermanentlyInvalidatedException) {
        deleteBiometricKey()
        onInvalidated()
        return
      } catch (_: Exception) {
        onFallbackToPin()
        return
      }

    val executor: Executor = context.mainExecutor
    val cancelSignal = CancellationSignal()
    val prompt =
      BiometricPrompt.Builder(context)
        .setTitle("Verify Identity")
        .setSubtitle("Use biometric to continue")
        .setNegativeButton("Use Code", executor) { _, _ ->
          onFallbackToPin()
        }
        .build()

    prompt.authenticate(
      BiometricPrompt.CryptoObject(cipher),
      cancelSignal,
      executor,
      object : BiometricPrompt.AuthenticationCallback() {
        override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
          try {
            val authCipher =
              result.cryptoObject?.cipher ?: run {
                onFallbackToPin()
                return
              }
            val masterKey = authCipher.doFinal(ciphertext)
            if (masterKey.size == VaultCrypto.KEY_BYTES) {
              onSuccess(masterKey)
            } else {
              VaultCrypto.wipe(masterKey)
              onFallbackToPin()
            }
          } catch (_: Exception) {
            onFallbackToPin()
          }
        }

        override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
          onFallbackToPin()
        }
      },
    )
  }

  private fun createBiometricKeystoreKey(): SecretKey {
    val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE_PROVIDER)
    val builder =
      KeyGenParameterSpec.Builder(
        BIOMETRIC_KEY_ALIAS,
        KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
      )
        .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
        .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
        .setKeySize(256)
        .setUserAuthenticationRequired(true)

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
      builder.setUserAuthenticationParameters(0, KeyProperties.AUTH_BIOMETRIC_STRONG)
    } else {
      @Suppress("DEPRECATION")
      builder.setUserAuthenticationValidityDurationSeconds(-1)
    }
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
      builder.setInvalidatedByBiometricEnrollment(true)
    }
    generator.init(builder.build())
    return generator.generateKey()
  }
}
