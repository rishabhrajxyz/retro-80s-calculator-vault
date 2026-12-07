package com.example.vault

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.StatFs
import android.provider.OpenableColumns
import android.util.Base64
import com.example.calculator.CalcOperator
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.util.UUID
import org.json.JSONArray
import org.json.JSONObject

data class VaultHeader(
  val salt: ByteArray,
  val iterations: Int,
  val passwordVerifier: ByteArray,
  val wrappedMasterKey: ByteArray,
  val recoverySalt: ByteArray?,
  val recoveryWrappedMasterKey: ByteArray?,
  val keystoreWrappedMasterKey: ByteArray?,
  val biometricWrappedMasterKey: ByteArray? = null,
  val biometricEnabled: Boolean = false,
  val flipToLockEnabled: Boolean = true,
  val shakeToLockEnabled: Boolean = true,
  val requirePassword: Boolean,
  val usingDefaultPassword: Boolean,
  val failedAttempts: Int,
  val lockoutUntilMs: Long,
  val lockoutTier: Int,
  val autoLockMs: Long,
  val trigger: VaultTriggerConfig,
) {
  val hasRecoveryKey: Boolean
    get() = recoverySalt != null && recoveryWrappedMasterKey != null

  val canUseBiometricUnlock: Boolean
    get() = biometricEnabled && biometricWrappedMasterKey != null
}

data class VaultCatalog(
  val sections: List<VaultSection>,
  val files: List<VaultFileItem>,
)

sealed class UnlockOutcome {
  data class Success(val masterKey: ByteArray, val header: VaultHeader) : UnlockOutcome()
  data class WrongPassword(val failedAttempts: Int, val lockoutUntilMs: Long) : UnlockOutcome()
  data class LockedOut(val remainingMs: Long) : UnlockOutcome()
  data class StorageError(val message: String) : UnlockOutcome()
}

/**
 * Encrypted local vault repository stored strictly inside private app storage
 * (filesDir/vault_store) with .nomedia isolation, AES-256-GCM file/thumbnail/index
 * encryption, safe temp-file shredding, and encrypted .rvault backup export/import.
 */
class VaultRepository(private val context: Context) {
  private val rootDir: File = File(context.filesDir, "vault_store")
  private val blobsDir: File = File(rootDir, "blobs")
  private val thumbsDir: File = File(rootDir, "thumbs")
  private val tempDir: File = File(context.cacheDir, "vault_tmp")
  private val headerFile: File = File(rootDir, "vault_header.json")
  private val indexFile: File = File(rootDir, "vault_index.enc")

  private val lock = Any()

  init {
    shredTempFiles()
  }

  fun ensureInitialized(): Result<VaultHeader> =
    synchronized(lock) {
      runCatching {
        ensureDirectories()
        if (headerFile.exists()) {
          readHeaderLocked()
        } else {
          bootstrapFreshVaultLocked()
        }
      }
    }

  fun getHeaderOrDefault(): VaultHeader =
    ensureInitialized().getOrElse {
      // Fallback non-persistent header if storage is somehow restricted
      val salt = VaultCrypto.randomBytes(VaultCrypto.SALT_BYTES)
      val kek = VaultCrypto.deriveKey(VaultDefaults.DEFAULT_PASSCODE, salt, VaultCrypto.PBKDF2_ITERATIONS)
      val mk = VaultCrypto.generateMasterKey()
      val wrapped = VaultCrypto.encryptAesGcm(kek, mk)
      val verifier = VaultCrypto.computeKeyVerifier(kek)
      VaultCrypto.wipe(kek)
      VaultCrypto.wipe(mk)
      VaultHeader(
        salt = salt,
        iterations = VaultCrypto.PBKDF2_ITERATIONS,
        passwordVerifier = verifier,
        wrappedMasterKey = wrapped,
        recoverySalt = null,
        recoveryWrappedMasterKey = null,
        keystoreWrappedMasterKey = null,
        requirePassword = true,
        usingDefaultPassword = true,
        failedAttempts = 0,
        lockoutUntilMs = 0L,
        lockoutTier = 0,
        autoLockMs = VaultAutoLockTimeout.OFF.durationMs,
        trigger = VaultTriggerConfig(),
      )
    }

  fun isStorageWritable(): Boolean =
    runCatching {
      ensureDirectories()
      val probe = File(rootDir, ".write_probe")
      probe.writeText("ok")
      val deleted = probe.delete()
      deleted || !probe.exists()
    }.getOrDefault(false)

  fun getLockoutRemainingMs(nowMs: Long = System.currentTimeMillis()): Long {
    val header = ensureInitialized().getOrNull() ?: return 0L
    return (header.lockoutUntilMs - nowMs).coerceAtLeast(0L)
  }

  fun unlockWithPassword(password: String, nowMs: Long = System.currentTimeMillis()): UnlockOutcome =
    synchronized(lock) {
      val header =
        ensureInitialized().getOrElse { err ->
          return UnlockOutcome.StorageError("Private vault storage is unavailable: ${err.message}")
        }

      if (header.lockoutUntilMs > nowMs) {
        return UnlockOutcome.LockedOut(header.lockoutUntilMs - nowMs)
      }

      val kek = VaultCrypto.deriveKey(password, header.salt, header.iterations)
      try {
        val candidateVerifier = VaultCrypto.computeKeyVerifier(kek)
        val matches = VaultCrypto.constantTimeEquals(candidateVerifier, header.passwordVerifier)
        if (!matches) {
          val nextFailed = header.failedAttempts + 1
          val updated =
            if (nextFailed >= MAX_WRONG_ATTEMPTS) {
              val nextTier = (header.lockoutTier + 1).coerceAtMost(LOCKOUT_DURATIONS_MS.size)
              val lockDuration = LOCKOUT_DURATIONS_MS[nextTier - 1]
              header.copy(
                failedAttempts = 0,
                lockoutTier = nextTier,
                lockoutUntilMs = nowMs + lockDuration,
              )
            } else {
              header.copy(failedAttempts = nextFailed)
            }
          writeHeaderLocked(updated)
          return UnlockOutcome.WrongPassword(updated.failedAttempts, updated.lockoutUntilMs)
        }

        val masterKey = VaultCrypto.decryptAesGcm(kek, header.wrappedMasterKey)
        val resetHeader =
          if (header.failedAttempts != 0 || header.lockoutUntilMs != 0L || header.lockoutTier != 0) {
            header.copy(failedAttempts = 0, lockoutUntilMs = 0L, lockoutTier = 0).also {
              writeHeaderLocked(it)
            }
          } else {
            header
          }
        UnlockOutcome.Success(masterKey = masterKey, header = resetHeader)
      } catch (e: Exception) {
        UnlockOutcome.StorageError("Unable to decrypt vault key: ${e.message}")
      } finally {
        VaultCrypto.wipe(kek)
      }
    }

  fun unlockPasswordless(): Result<Pair<ByteArray, VaultHeader>> =
    synchronized(lock) {
      runCatching {
        val header = ensureInitialized().getOrThrow()
        require(!header.requirePassword) { "Password is required" }
        val wrapped =
          header.keystoreWrappedMasterKey
            ?: error("Keystore key missing; enable password unlock.")
        val masterKey = VaultCrypto.unwrapWithAndroidKeystore(wrapped)
        masterKey to header
      }
    }

  fun recoverAndResetPassword(recoveryKeyInput: String, newPassword: String): Result<Pair<ByteArray, VaultHeader>> =
    synchronized(lock) {
      runCatching {
        require(newPassword.length >= 3 && newPassword.all { it.isDigit() }) {
          "New password must be numeric and at least 3 digits."
        }
        val header = ensureInitialized().getOrThrow()
        val recSalt = header.recoverySalt ?: error("No recovery key was configured.")
        val recWrapped = header.recoveryWrappedMasterKey ?: error("No recovery key was configured.")
        val normalized = VaultCrypto.normalizeRecoveryKey(recoveryKeyInput)
        val recKek = VaultCrypto.deriveKey(normalized, recSalt, header.iterations)
        val masterKey =
          try {
            VaultCrypto.decryptAesGcm(recKek, recWrapped)
          } catch (_: Exception) {
            error("Invalid recovery key.")
          } finally {
            VaultCrypto.wipe(recKek)
          }

        val newSalt = VaultCrypto.randomBytes(VaultCrypto.SALT_BYTES)
        val newKek = VaultCrypto.deriveKey(newPassword, newSalt, VaultCrypto.PBKDF2_ITERATIONS)
        val updatedHeader =
          try {
            val newVerifier = VaultCrypto.computeKeyVerifier(newKek)
            val newWrapped = VaultCrypto.encryptAesGcm(newKek, masterKey)
            header.copy(
              salt = newSalt,
              iterations = VaultCrypto.PBKDF2_ITERATIONS,
              passwordVerifier = newVerifier,
              wrappedMasterKey = newWrapped,
              usingDefaultPassword = false,
              failedAttempts = 0,
              lockoutUntilMs = 0L,
              lockoutTier = 0,
            )
          } finally {
            VaultCrypto.wipe(newKek)
          }
        writeHeaderLocked(updatedHeader)
        masterKey to updatedHeader
      }
    }

  fun changePassword(
    currentPassword: String,
    newPassword: String,
    activeMasterKey: ByteArray,
  ): Result<VaultHeader> =
    synchronized(lock) {
      runCatching {
        require(newPassword.length >= 3 && newPassword.all { it.isDigit() }) {
          "Password must be numeric and at least 3 digits."
        }
        require(newPassword != currentPassword) {
          "New password must differ from current password."
        }
        val header = ensureInitialized().getOrThrow()
        val oldKek = VaultCrypto.deriveKey(currentPassword, header.salt, header.iterations)
        val verified =
          try {
            VaultCrypto.constantTimeEquals(
              VaultCrypto.computeKeyVerifier(oldKek),
              header.passwordVerifier,
            )
          } finally {
            VaultCrypto.wipe(oldKek)
          }
        require(verified) { "Current password is incorrect." }

        val newSalt = VaultCrypto.randomBytes(VaultCrypto.SALT_BYTES)
        val newKek = VaultCrypto.deriveKey(newPassword, newSalt, VaultCrypto.PBKDF2_ITERATIONS)
        val updated =
          try {
            header.copy(
              salt = newSalt,
              iterations = VaultCrypto.PBKDF2_ITERATIONS,
              passwordVerifier = VaultCrypto.computeKeyVerifier(newKek),
              wrappedMasterKey = VaultCrypto.encryptAesGcm(newKek, activeMasterKey),
              usingDefaultPassword = false,
            )
          } finally {
            VaultCrypto.wipe(newKek)
          }
        writeHeaderLocked(updated)
        updated
      }
    }

  fun generateAndStoreRecoveryKey(activeMasterKey: ByteArray): Result<Pair<String, VaultHeader>> =
    synchronized(lock) {
      runCatching {
        val header = ensureInitialized().getOrThrow()
        val displayKey = VaultCrypto.generateRecoveryKey()
        val normalized = VaultCrypto.normalizeRecoveryKey(displayKey)
        val recSalt = VaultCrypto.randomBytes(VaultCrypto.SALT_BYTES)
        val recKek = VaultCrypto.deriveKey(normalized, recSalt, VaultCrypto.PBKDF2_ITERATIONS)
        val wrapped =
          try {
            VaultCrypto.encryptAesGcm(recKek, activeMasterKey)
          } finally {
            VaultCrypto.wipe(recKek)
          }
        val updated =
          header.copy(
            recoverySalt = recSalt,
            recoveryWrappedMasterKey = wrapped,
          )
        writeHeaderLocked(updated)
        displayKey to updated
      }
    }

  fun setRequirePassword(enabled: Boolean, activeMasterKey: ByteArray): Result<VaultHeader> =
    synchronized(lock) {
      runCatching {
        val header = ensureInitialized().getOrThrow()
        val keystoreBlob =
          if (enabled) null else VaultCrypto.wrapWithAndroidKeystore(activeMasterKey)
        val updated =
          header.copy(
            requirePassword = enabled,
            keystoreWrappedMasterKey = keystoreBlob,
          )
        writeHeaderLocked(updated)
        updated
      }
    }

  fun updateTriggerConfig(trigger: VaultTriggerConfig): Result<VaultHeader> =
    synchronized(lock) {
      runCatching {
        require(trigger.firstNumber.trim().toDoubleOrNull() != null) { "Invalid first number." }
        require(trigger.secondNumber.trim().toDoubleOrNull() != null) { "Invalid second number." }
        val header = ensureInitialized().getOrThrow()
        val updated = header.copy(trigger = trigger)
        writeHeaderLocked(updated)
        updated
      }
    }

  fun updateAutoLockTimeout(timeout: VaultAutoLockTimeout): Result<VaultHeader> =
    synchronized(lock) {
      runCatching {
        val header = ensureInitialized().getOrThrow()
        val updated = header.copy(autoLockMs = timeout.durationMs)
        writeHeaderLocked(updated)
        updated
      }
    }

  fun saveBiometricWrappedKey(wrappedBlob: ByteArray): Result<VaultHeader> =
    synchronized(lock) {
      runCatching {
        val header = ensureInitialized().getOrThrow()
        val updated =
          header.copy(
            biometricWrappedMasterKey = wrappedBlob.copyOf(),
            biometricEnabled = true,
          )
        writeHeaderLocked(updated)
        updated
      }
    }

  fun disableBiometricUnlock(): Result<VaultHeader> =
    synchronized(lock) {
      runCatching {
        VaultBiometricHelper.deleteBiometricKey()
        val header = ensureInitialized().getOrThrow()
        val updated =
          header.copy(
            biometricWrappedMasterKey = null,
            biometricEnabled = false,
          )
        writeHeaderLocked(updated)
        updated
      }
    }

  fun updateMotionLockSettings(flipEnabled: Boolean, shakeEnabled: Boolean): Result<VaultHeader> =
    synchronized(lock) {
      runCatching {
        val header = ensureInitialized().getOrThrow()
        val updated =
          header.copy(
            flipToLockEnabled = flipEnabled,
            shakeToLockEnabled = shakeEnabled,
          )
        writeHeaderLocked(updated)
        updated
      }
    }

  fun loadCatalog(masterKey: ByteArray): Result<VaultCatalog> =
    synchronized(lock) {
      runCatching {
        ensureDirectories()
        if (!indexFile.exists()) {
          val fresh = VaultCatalog(VaultDefaults.createDefaultSections(), emptyList())
          saveCatalogLocked(fresh, masterKey)
          fresh
        } else {
          val encrypted = indexFile.readBytes()
          val decrypted = VaultCrypto.decryptAesGcm(masterKey, encrypted)
          try {
            parseCatalogJson(String(decrypted, Charsets.UTF_8))
          } finally {
            VaultCrypto.wipe(decrypted)
          }
        }
      }
    }

  fun saveCatalog(catalog: VaultCatalog, masterKey: ByteArray): Result<Unit> =
    synchronized(lock) {
      runCatching { saveCatalogLocked(catalog, masterKey) }
    }

  fun importFileFromUri(
    uri: Uri,
    sectionId: String,
    masterKey: ByteArray,
  ): Result<VaultFileItem> =
    runCatching {
      ensureDirectories()
      val (displayName, mimeType) = resolveFileMetadata(uri)
      val rawBytes =
        context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
          ?: throw IOException("Unable to read selected file.")

      try {
        val available = getAvailableDeviceBytes()
        if (available > 0 && rawBytes.size.toLong() + 1_048_576L > available) {
          throw IOException("Not enough device storage available to encrypt this file.")
        }

        val itemId = UUID.randomUUID().toString()
        val encryptedBlob = VaultCrypto.encryptAesGcm(masterKey, rawBytes)
        val blobFile = safeChildFile(blobsDir, "$itemId.enc")
        writeAtomic(blobFile, encryptedBlob)

        val thumbBytes = generateThumbnailBytes(rawBytes, mimeType, uri)
        val hasThumb =
          if (thumbBytes != null) {
            val encThumb = VaultCrypto.encryptAesGcm(masterKey, thumbBytes)
            writeAtomic(safeChildFile(thumbsDir, "$itemId.enc"), encThumb)
            VaultCrypto.wipe(thumbBytes)
            true
          } else {
            false
          }

        val now = System.currentTimeMillis()
        VaultFileItem(
          id = itemId,
          sectionId = sectionId,
          name = sanitizeDisplayName(displayName),
          mimeType = mimeType,
          sizeBytes = rawBytes.size.toLong(),
          createdAtMs = now,
          updatedAtMs = now,
          hasThumbnail = hasThumb,
          isNote = false,
        )
      } finally {
        VaultCrypto.wipe(rawBytes)
      }
    }

  fun saveNote(
    sectionId: String,
    existingItem: VaultFileItem?,
    title: String,
    body: String,
    masterKey: ByteArray,
  ): Result<VaultFileItem> =
    runCatching {
      ensureDirectories()
      val cleanTitle = sanitizeDisplayName(title.ifBlank { "Untitled Note" })
      val rawBytes = body.toByteArray(Charsets.UTF_8)
      try {
        val itemId = existingItem?.id ?: UUID.randomUUID().toString()
        val encryptedBlob = VaultCrypto.encryptAesGcm(masterKey, rawBytes)
        writeAtomic(safeChildFile(blobsDir, "$itemId.enc"), encryptedBlob)
        val now = System.currentTimeMillis()
        VaultFileItem(
          id = itemId,
          sectionId = existingItem?.sectionId ?: sectionId,
          name = cleanTitle,
          mimeType = "text/plain",
          sizeBytes = rawBytes.size.toLong(),
          createdAtMs = existingItem?.createdAtMs ?: now,
          updatedAtMs = now,
          hasThumbnail = false,
          isNote = true,
        )
      } finally {
        VaultCrypto.wipe(rawBytes)
      }
    }

  fun readDecryptedBytes(item: VaultFileItem, masterKey: ByteArray): Result<ByteArray> =
    runCatching {
      val blobFile = safeChildFile(blobsDir, "${item.id}.enc")
      if (!blobFile.exists()) throw IOException("Encrypted file payload not found.")
      VaultCrypto.decryptAesGcm(masterKey, blobFile.readBytes())
    }

  fun readDecryptedThumbnail(item: VaultFileItem, masterKey: ByteArray): ByteArray? {
    if (!item.hasThumbnail) return null
    return runCatching {
      val thumbFile = safeChildFile(thumbsDir, "${item.id}.enc")
      if (!thumbFile.exists()) return null
      VaultCrypto.decryptAesGcm(masterKey, thumbFile.readBytes())
    }.getOrNull()
  }

  /**
   * Decrypts a file into a short-lived private cache file for native streaming viewers
   * (VideoView, MediaPlayer, PdfRenderer). Call [shredTempFiles] immediately on close/lock.
   */
  fun decryptToTempFile(item: VaultFileItem, masterKey: ByteArray): Result<File> =
    runCatching {
      if (!tempDir.exists()) tempDir.mkdirs()
      val ext = item.name.substringAfterLast('.', "").take(8).filter { it.isLetterOrDigit() }
      val tempName = if (ext.isNotEmpty()) "${item.id}.$ext" else "${item.id}.bin"
      val outFile = safeChildFile(tempDir, tempName)
      val plain = readDecryptedBytes(item, masterKey).getOrThrow()
      try {
        FileOutputStream(outFile).use { it.write(plain) }
      } finally {
        VaultCrypto.wipe(plain)
      }
      outFile
    }

  fun shredTempFiles() {
    runCatching {
      if (!tempDir.exists()) return
      tempDir.listFiles()?.forEach { file ->
        runCatching {
          val len = file.length().coerceAtMost(2 * 1024 * 1024L).toInt()
          if (len > 0) {
            FileOutputStream(file).use { it.write(ByteArray(len)) }
          }
          file.delete()
        }
      }
    }
  }

  fun deleteFilePayloads(itemIds: Collection<String>) {
    itemIds.forEach { id ->
      runCatching { safeChildFile(blobsDir, "$id.enc").delete() }
      runCatching { safeChildFile(thumbsDir, "$id.enc").delete() }
    }
  }

  fun exportFileToUri(item: VaultFileItem, destUri: Uri, masterKey: ByteArray): Result<Unit> =
    runCatching {
      val plain = readDecryptedBytes(item, masterKey).getOrThrow()
      try {
        context.contentResolver.openOutputStream(destUri)?.use { out ->
          out.write(plain)
          out.flush()
        } ?: throw IOException("Unable to open export destination.")
      } finally {
        VaultCrypto.wipe(plain)
      }
    }

  /**
   * Exports the entire Vault (sections, metadata, all files, and thumbnails) as a single
   * AES-256-GCM encrypted backup protected by a fresh salted PBKDF2 key derived from [backupPassword].
   */
  fun exportEncryptedBackup(
    destUri: Uri,
    backupPassword: String,
    masterKey: ByteArray,
    onProgress: (Int, Int) -> Unit,
  ): Result<Int> =
    runCatching {
      require(backupPassword.length >= 3) { "Backup password must be at least 3 characters." }
      val catalog = loadCatalog(masterKey).getOrThrow()
      val total = catalog.files.size.coerceAtLeast(1)
      val bundleJson = JSONObject()
      bundleJson.put("formatVersion", 1)
      bundleJson.put("exportedAtMs", System.currentTimeMillis())
      bundleJson.put("sections", serializeSections(catalog.sections))

      val itemsArray = JSONArray()
      catalog.files.forEachIndexed { idx, item ->
        onProgress(idx + 1, total)
        val plain = readDecryptedBytes(item, masterKey).getOrThrow()
        val thumb = readDecryptedThumbnail(item, masterKey)
        try {
          val obj = serializeFileItem(item)
          obj.put("payloadB64", encodeB64(plain))
          if (thumb != null) {
            obj.put("thumbB64", encodeB64(thumb))
          }
          itemsArray.put(obj)
        } finally {
          VaultCrypto.wipe(plain)
          VaultCrypto.wipe(thumb)
        }
      }
      bundleJson.put("items", itemsArray)

      val plainBundleBytes = bundleJson.toString().toByteArray(Charsets.UTF_8)
      val backupSalt = VaultCrypto.randomBytes(VaultCrypto.SALT_BYTES)
      val backupKey = VaultCrypto.deriveKey(backupPassword, backupSalt, VaultCrypto.PBKDF2_ITERATIONS)
      val encryptedArchive =
        try {
          VaultCrypto.encryptAesGcm(backupKey, plainBundleBytes)
        } finally {
          VaultCrypto.wipe(plainBundleBytes)
          VaultCrypto.wipe(backupKey)
        }

      val envelope =
        JSONObject().apply {
          put("magic", "RASIO80_VAULT_BACKUP_V1")
          put("saltB64", encodeB64(backupSalt))
          put("iterations", VaultCrypto.PBKDF2_ITERATIONS)
          put("ciphertextB64", encodeB64(encryptedArchive))
        }

      context.contentResolver.openOutputStream(destUri)?.use { out ->
        out.write(envelope.toString().toByteArray(Charsets.UTF_8))
        out.flush()
      } ?: throw IOException("Unable to write backup file.")

      catalog.files.size
    }

  /**
   * Decrypts an encrypted .rvault backup archive and merges sections + files into the live Vault,
   * re-encrypting every restored item under the active Vault Master Key.
   */
  fun importEncryptedBackup(
    srcUri: Uri,
    backupPassword: String,
    masterKey: ByteArray,
    onProgress: (Int, Int) -> Unit,
  ): Result<Pair<VaultCatalog, Int>> =
    runCatching {
      ensureDirectories()
      val rawEnvelope =
        context.contentResolver.openInputStream(srcUri)?.use { it.readBytes() }
          ?: throw IOException("Unable to read backup file.")
      val envelope = JSONObject(String(rawEnvelope, Charsets.UTF_8))
      if (envelope.optString("magic") != "RASIO80_VAULT_BACKUP_V1") {
        throw IOException("Selected file is not a valid encrypted Vault backup.")
      }
      val salt = decodeB64(envelope.getString("saltB64"))
      val iterations = envelope.optInt("iterations", VaultCrypto.PBKDF2_ITERATIONS)
      val ciphertext = decodeB64(envelope.getString("ciphertextB64"))

      val backupKey = VaultCrypto.deriveKey(backupPassword, salt, iterations)
      val plainBytes =
        try {
          VaultCrypto.decryptAesGcm(backupKey, ciphertext)
        } catch (_: Exception) {
          throw IOException("Incorrect backup password or corrupted backup file.")
        } finally {
          VaultCrypto.wipe(backupKey)
        }

      val bundle =
        try {
          JSONObject(String(plainBytes, Charsets.UTF_8))
        } finally {
          VaultCrypto.wipe(plainBytes)
        }

      val existing = loadCatalog(masterKey).getOrThrow()
      val mergedSections = existing.sections.toMutableList()
      val existingSectionIds = mergedSections.map { it.id }.toMutableSet()

      val backupSections = parseSections(bundle.optJSONArray("sections"))
      for (sec in backupSections) {
        if (sec.id !in existingSectionIds) {
          mergedSections.add(sec.copy(order = mergedSections.size))
          existingSectionIds.add(sec.id)
        }
      }

      val mergedFiles = existing.files.toMutableList()
      val itemsArray = bundle.optJSONArray("items") ?: JSONArray()
      val total = itemsArray.length().coerceAtLeast(1)
      var importedCount = 0

      for (i in 0 until itemsArray.length()) {
        onProgress(i + 1, total)
        val obj = itemsArray.getJSONObject(i)
        val parsed = parseFileItem(obj)
        val plainPayload = decodeB64(obj.getString("payloadB64"))
        val plainThumb = if (obj.has("thumbB64")) decodeB64(obj.getString("thumbB64")) else null
        try {
          val newId = UUID.randomUUID().toString()
          val encPayload = VaultCrypto.encryptAesGcm(masterKey, plainPayload)
          writeAtomic(safeChildFile(blobsDir, "$newId.enc"), encPayload)

          val hasThumb =
            if (plainThumb != null) {
              val encThumb = VaultCrypto.encryptAesGcm(masterKey, plainThumb)
              writeAtomic(safeChildFile(thumbsDir, "$newId.enc"), encThumb)
              true
            } else {
              false
            }

          val targetSectionId =
            if (parsed.sectionId in existingSectionIds) parsed.sectionId else VaultDefaults.SECTION_OTHER
          mergedFiles.add(
            parsed.copy(
              id = newId,
              sectionId = targetSectionId,
              hasThumbnail = hasThumb,
            )
          )
          importedCount++
        } finally {
          VaultCrypto.wipe(plainPayload)
          VaultCrypto.wipe(plainThumb)
        }
      }

      val updatedCatalog = VaultCatalog(mergedSections, mergedFiles)
      saveCatalog(updatedCatalog, masterKey).getOrThrow()
      updatedCatalog to importedCount
    }

  fun getStorageInfo(totalFileCount: Int): VaultStorageInfo {
    val writable = isStorageWritable()
    val usedBytes = directorySizeBytes(rootDir)
    val availableBytes = getAvailableDeviceBytes()
    val warning =
      when {
        !writable -> "Private storage is restricted or read-only on this device."
        availableBytes in 1L..(50L * 1024L * 1024L) ->
          "Device storage is running low (< 50 MB free). Consider exporting a backup."
        else -> null
      }
    return VaultStorageInfo(
      vaultUsedBytes = usedBytes,
      deviceAvailableBytes = availableBytes,
      totalFiles = totalFileCount,
      storageWritable = writable,
      storageWarning = warning,
    )
  }

  private fun bootstrapFreshVaultLocked(): VaultHeader {
    val salt = VaultCrypto.randomBytes(VaultCrypto.SALT_BYTES)
    val kek = VaultCrypto.deriveKey(VaultDefaults.DEFAULT_PASSCODE, salt, VaultCrypto.PBKDF2_ITERATIONS)
    val masterKey = VaultCrypto.generateMasterKey()
    return try {
      val header =
        VaultHeader(
          salt = salt,
          iterations = VaultCrypto.PBKDF2_ITERATIONS,
          passwordVerifier = VaultCrypto.computeKeyVerifier(kek),
          wrappedMasterKey = VaultCrypto.encryptAesGcm(kek, masterKey),
          recoverySalt = null,
          recoveryWrappedMasterKey = null,
          keystoreWrappedMasterKey = null,
          requirePassword = true,
          usingDefaultPassword = true,
          failedAttempts = 0,
          lockoutUntilMs = 0L,
          lockoutTier = 0,
          autoLockMs = VaultAutoLockTimeout.OFF.durationMs,
          trigger = VaultTriggerConfig(),
        )
      writeHeaderLocked(header)
      saveCatalogLocked(VaultCatalog(VaultDefaults.createDefaultSections(), emptyList()), masterKey)
      header
    } finally {
      VaultCrypto.wipe(kek)
      VaultCrypto.wipe(masterKey)
    }
  }

  private fun ensureDirectories() {
    if (!rootDir.exists() && !rootDir.mkdirs()) {
      throw IOException("Could not create private vault directory.")
    }
    if (!blobsDir.exists()) blobsDir.mkdirs()
    if (!thumbsDir.exists()) thumbsDir.mkdirs()
    val noMedia = File(rootDir, ".nomedia")
    if (!noMedia.exists()) {
      runCatching { noMedia.createNewFile() }
    }
  }

  private fun safeChildFile(baseDir: File, fileName: String): File {
    val cleanName = fileName.replace(Regex("[^a-zA-Z0-9._-]"), "_")
    val candidate = File(baseDir, cleanName).canonicalFile
    val canonicalBase = baseDir.canonicalPath
    if (!candidate.path.startsWith(canonicalBase + File.separator)) {
      throw SecurityException("Path escape detected.")
    }
    return candidate
  }

  private fun writeAtomic(target: File, bytes: ByteArray) {
    val tmp = File(target.parentFile, "${target.name}.tmp")
    FileOutputStream(tmp).use { out ->
      out.write(bytes)
      out.fd.sync()
    }
    if (!tmp.renameTo(target)) {
      target.writeBytes(bytes)
      tmp.delete()
    }
  }

  private fun saveCatalogLocked(catalog: VaultCatalog, masterKey: ByteArray) {
    val json =
      JSONObject().apply {
        put("sections", serializeSections(catalog.sections))
        val filesArr = JSONArray()
        catalog.files.forEach { filesArr.put(serializeFileItem(it)) }
        put("files", filesArr)
      }
    val plain = json.toString().toByteArray(Charsets.UTF_8)
    try {
      val encrypted = VaultCrypto.encryptAesGcm(masterKey, plain)
      writeAtomic(indexFile, encrypted)
    } finally {
      VaultCrypto.wipe(plain)
    }
  }

  private fun readHeaderLocked(): VaultHeader {
    val json = JSONObject(headerFile.readText(Charsets.UTF_8))
    return VaultHeader(
      salt = decodeB64(json.getString("saltB64")),
      iterations = json.optInt("iterations", VaultCrypto.PBKDF2_ITERATIONS),
      passwordVerifier = decodeB64(json.getString("verifierB64")),
      wrappedMasterKey = decodeB64(json.getString("wrappedMasterKeyB64")),
      recoverySalt = json.optString("recoverySaltB64", "").takeIf { it.isNotEmpty() }?.let(::decodeB64),
      recoveryWrappedMasterKey =
        json.optString("recoveryWrappedMasterKeyB64", "").takeIf { it.isNotEmpty() }?.let(::decodeB64),
      keystoreWrappedMasterKey =
        json.optString("keystoreWrappedMasterKeyB64", "").takeIf { it.isNotEmpty() }?.let(::decodeB64),
      biometricWrappedMasterKey =
        json.optString("biometricWrappedMasterKeyB64", "").takeIf { it.isNotEmpty() }?.let(::decodeB64),
      biometricEnabled = json.optBoolean("biometricEnabled", false),
      flipToLockEnabled = json.optBoolean("flipToLockEnabled", true),
      shakeToLockEnabled = json.optBoolean("shakeToLockEnabled", true),
      requirePassword = json.optBoolean("requirePassword", true),
      usingDefaultPassword = json.optBoolean("usingDefaultPassword", true),
      failedAttempts = json.optInt("failedAttempts", 0),
      lockoutUntilMs = json.optLong("lockoutUntilMs", 0L),
      lockoutTier = json.optInt("lockoutTier", 0),
      autoLockMs = json.optLong("autoLockMs", VaultAutoLockTimeout.OFF.durationMs),
      trigger =
        VaultTriggerConfig(
          firstNumber = json.optString("triggerFirst", VaultTriggerConfig.DEFAULT_FIRST_NUMBER),
          operator = VaultTriggerConfig.operatorFromName(json.optString("triggerOp", CalcOperator.ADD.name)),
          secondNumber = json.optString("triggerSecond", VaultTriggerConfig.DEFAULT_SECOND_NUMBER),
        ),
    )
  }

  private fun writeHeaderLocked(header: VaultHeader) {
    val json =
      JSONObject().apply {
        put("version", 1)
        put("saltB64", encodeB64(header.salt))
        put("iterations", header.iterations)
        put("verifierB64", encodeB64(header.passwordVerifier))
        put("wrappedMasterKeyB64", encodeB64(header.wrappedMasterKey))
        if (header.recoverySalt != null && header.recoveryWrappedMasterKey != null) {
          put("recoverySaltB64", encodeB64(header.recoverySalt))
          put("recoveryWrappedMasterKeyB64", encodeB64(header.recoveryWrappedMasterKey))
        }
        if (header.keystoreWrappedMasterKey != null) {
          put("keystoreWrappedMasterKeyB64", encodeB64(header.keystoreWrappedMasterKey))
        }
        if (header.biometricWrappedMasterKey != null && header.biometricEnabled) {
          put("biometricWrappedMasterKeyB64", encodeB64(header.biometricWrappedMasterKey))
        }
        put("biometricEnabled", header.biometricEnabled)
        put("flipToLockEnabled", header.flipToLockEnabled)
        put("shakeToLockEnabled", header.shakeToLockEnabled)
        put("requirePassword", header.requirePassword)
        put("usingDefaultPassword", header.usingDefaultPassword)
        put("failedAttempts", header.failedAttempts)
        put("lockoutUntilMs", header.lockoutUntilMs)
        put("lockoutTier", header.lockoutTier)
        put("autoLockMs", header.autoLockMs)
        put("triggerFirst", header.trigger.firstNumber)
        put("triggerOp", header.trigger.operator.name)
        put("triggerSecond", header.trigger.secondNumber)
      }
    writeAtomic(headerFile, json.toString().toByteArray(Charsets.UTF_8))
  }

  private fun resolveFileMetadata(uri: Uri): Pair<String, String> {
    var name = "file_${System.currentTimeMillis()}"
    runCatching {
      context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
        if (cursor.moveToFirst()) {
          val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
          if (idx >= 0) {
            cursor.getString(idx)?.takeIf { it.isNotBlank() }?.let { name = it }
          }
        }
      }
    }
    val mime = context.contentResolver.getType(uri) ?: guessMimeFromName(name)
    return name to mime
  }

  private fun generateThumbnailBytes(rawBytes: ByteArray, mimeType: String, uri: Uri): ByteArray? =
    runCatching {
      val bitmap: Bitmap? =
        when {
          mimeType.startsWith("image/", ignoreCase = true) -> {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, bounds)
            val maxDim = maxOf(bounds.outWidth, bounds.outHeight).coerceAtLeast(1)
            val sample = (maxDim / 320).coerceAtLeast(1)
            val opts = BitmapFactory.Options().apply { inSampleSize = sample }
            BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, opts)
          }
          mimeType.startsWith("video/", ignoreCase = true) -> {
            val retriever = MediaMetadataRetriever()
            try {
              retriever.setDataSource(context, uri)
              retriever.getFrameAtTime(500_000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                ?: retriever.frameAtTime
            } finally {
              runCatching { retriever.release() }
            }
          }
          else -> null
        }

      if (bitmap == null) return null
      val scaled = scaleBitmapDown(bitmap, 320)
      val out = ByteArrayOutputStream()
      scaled.compress(Bitmap.CompressFormat.JPEG, 76, out)
      if (scaled !== bitmap) scaled.recycle()
      bitmap.recycle()
      out.toByteArray()
    }.getOrNull()

  private fun scaleBitmapDown(src: Bitmap, maxEdge: Int): Bitmap {
    val w = src.width
    val h = src.height
    if (w <= maxEdge && h <= maxEdge) return src
    val ratio = maxEdge.toFloat() / maxOf(w, h).toFloat()
    return Bitmap.createScaledBitmap(
      src,
      (w * ratio).toInt().coerceAtLeast(1),
      (h * ratio).toInt().coerceAtLeast(1),
      true,
    )
  }

  private fun serializeSections(sections: List<VaultSection>): JSONArray =
    JSONArray().apply {
      sections.sortedBy { it.order }.forEachIndexed { idx, s ->
        put(
          JSONObject().apply {
            put("id", s.id)
            put("name", s.name)
            put("iconType", s.iconType.key)
            put("isDefault", s.isDefault)
            put("order", idx)
          }
        )
      }
    }

  private fun parseSections(array: JSONArray?): List<VaultSection> {
    if (array == null || array.length() == 0) return VaultDefaults.createDefaultSections()
    val list = mutableListOf<VaultSection>()
    for (i in 0 until array.length()) {
      val obj = array.getJSONObject(i)
      list.add(
        VaultSection(
          id = obj.getString("id"),
          name = obj.getString("name"),
          iconType = VaultSectionIcon.fromKey(obj.optString("iconType")),
          isDefault = obj.optBoolean("isDefault", false),
          order = obj.optInt("order", i),
        )
      )
    }
    return list.sortedBy { it.order }
  }

  private fun serializeFileItem(item: VaultFileItem): JSONObject =
    JSONObject().apply {
      put("id", item.id)
      put("sectionId", item.sectionId)
      put("name", item.name)
      put("mimeType", item.mimeType)
      put("sizeBytes", item.sizeBytes)
      put("createdAtMs", item.createdAtMs)
      put("updatedAtMs", item.updatedAtMs)
      put("hasThumbnail", item.hasThumbnail)
      put("isNote", item.isNote)
    }

  private fun parseFileItem(obj: JSONObject): VaultFileItem =
    VaultFileItem(
      id = obj.getString("id"),
      sectionId = obj.getString("sectionId"),
      name = obj.getString("name"),
      mimeType = obj.optString("mimeType", "application/octet-stream"),
      sizeBytes = obj.optLong("sizeBytes", 0L),
      createdAtMs = obj.optLong("createdAtMs", System.currentTimeMillis()),
      updatedAtMs = obj.optLong("updatedAtMs", System.currentTimeMillis()),
      hasThumbnail = obj.optBoolean("hasThumbnail", false),
      isNote = obj.optBoolean("isNote", false),
    )

  private fun parseCatalogJson(raw: String): VaultCatalog {
    val json = JSONObject(raw)
    val sections = parseSections(json.optJSONArray("sections"))
    val filesArr = json.optJSONArray("files") ?: JSONArray()
    val files = mutableListOf<VaultFileItem>()
    for (i in 0 until filesArr.length()) {
      files.add(parseFileItem(filesArr.getJSONObject(i)))
    }
    return VaultCatalog(sections, files)
  }

  private fun directorySizeBytes(dir: File): Long {
    if (!dir.exists()) return 0L
    var total = 0L
    dir.walkTopDown().forEach { f -> if (f.isFile) total += f.length() }
    return total
  }

  private fun getAvailableDeviceBytes(): Long =
    runCatching { StatFs(context.filesDir.absolutePath).availableBytes }.getOrDefault(0L)

  private fun sanitizeDisplayName(name: String): String =
    name.trim().replace(Regex("[\\r\\n/\\\\]"), "_").take(120).ifEmpty { "Untitled" }

  private fun guessMimeFromName(name: String): String {
    val ext = name.substringAfterLast('.', "").lowercase()
    return when (ext) {
      "jpg", "jpeg" -> "image/jpeg"
      "png" -> "image/png"
      "webp" -> "image/webp"
      "gif" -> "image/gif"
      "mp4", "m4v" -> "video/mp4"
      "mkv" -> "video/x-matroska"
      "webm" -> "video/webm"
      "mp3" -> "audio/mpeg"
      "wav" -> "audio/wav"
      "m4a", "aac" -> "audio/mp4"
      "ogg" -> "audio/ogg"
      "pdf" -> "application/pdf"
      "txt", "md", "log", "csv" -> "text/plain"
      "json" -> "application/json"
      else -> "application/octet-stream"
    }
  }

  private fun encodeB64(bytes: ByteArray): String = Base64.encodeToString(bytes, Base64.NO_WRAP)

  private fun decodeB64(str: String): ByteArray = Base64.decode(str, Base64.NO_WRAP)

  companion object {
    const val MAX_WRONG_ATTEMPTS = 5
    private val LOCKOUT_DURATIONS_MS =
      longArrayOf(
        2 * 60_000L,  // 2 minutes
        5 * 60_000L,  // 5 minutes
        15 * 60_000L, // 15 minutes
        30 * 60_000L, // 30 minutes
      )
  }
}
