package com.example.vault

import android.app.Application
import android.content.Context
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.calculator.CalcOperator
import com.example.calculator.CalculatorState
import java.io.File
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class VaultUiState(
  val phase: VaultScreenPhase = VaultScreenPhase.HIDDEN,
  val subScreen: VaultSubScreen = VaultSubScreen.SECTIONS_GRID,
  val isVerifyingPasscode: Boolean = false,
  val sections: List<VaultSection> = emptyList(),
  val files: List<VaultFileItem> = emptyList(),
  val activeSectionId: String? = null,
  val activeViewerItem: VaultFileItem? = null,
  val isEditingNewNote: Boolean = false,
  val searchQuery: String = "",
  val sortField: VaultSortField = VaultSortField.DATE,
  val sortOrder: VaultSortOrder = VaultSortOrder.DESC,
  val selectedFileIds: Set<String> = emptySet(),
  val requirePassword: Boolean = true,
  val biometricEnabled: Boolean = false,
  val biometricAvailability: BiometricAvailability = BiometricAvailability.UNAVAILABLE,
  val flipToLockEnabled: Boolean = true,
  val shakeToLockEnabled: Boolean = true,
  val usingDefaultPassword: Boolean = true,
  val hasRecoveryKey: Boolean = false,
  val triggerConfig: VaultTriggerConfig = VaultTriggerConfig(),
  val autoLockTimeout: VaultAutoLockTimeout = VaultAutoLockTimeout.OFF,
  val storageInfo: VaultStorageInfo = VaultStorageInfo(),
  val progress: VaultProgressState? = null,
  val oneTimeRecoveryKey: String? = null,
  val statusMessage: String? = null,
  val errorMessage: String? = null,
) {
  val isVisible: Boolean
    get() = phase != VaultScreenPhase.HIDDEN

  val isMultiSelectActive: Boolean
    get() = selectedFileIds.isNotEmpty()

  val activeSection: VaultSection?
    get() = sections.firstOrNull { it.id == activeSectionId }

  fun fileCountForSection(sectionId: String): Int = files.count { it.sectionId == sectionId }

  fun filteredAndSortedFiles(sectionId: String?): List<VaultFileItem> {
    val q = searchQuery.trim().lowercase()
    val base =
      files.filter { item ->
        val matchesSection = sectionId == null || item.sectionId == sectionId
        val matchesQuery = q.isEmpty() || item.name.lowercase().contains(q)
        matchesSection && matchesQuery
      }
    val comparator =
      when (sortField) {
        VaultSortField.NAME -> compareBy<VaultFileItem> { it.name.lowercase() }
        VaultSortField.DATE -> compareBy<VaultFileItem> { it.updatedAtMs }
        VaultSortField.SIZE -> compareBy<VaultFileItem> { it.sizeBytes }
      }
    val sorted = base.sortedWith(comparator)
    return if (sortOrder == VaultSortOrder.ASC) sorted else sorted.reversed()
  }
}

class VaultViewModel(application: Application) : AndroidViewModel(application) {
  private val repository = VaultRepository(application.applicationContext)

  private val _uiState = MutableStateFlow(VaultUiState())
  val uiState: StateFlow<VaultUiState> = _uiState.asStateFlow()

  @Volatile private var cachedTrigger: VaultTriggerConfig = VaultTriggerConfig()
  @Volatile private var cachedRequirePassword: Boolean = true
  private var masterKey: ByteArray? = null
  private var inactivityJob: Job? = null

  init {
    viewModelScope.launch(Dispatchers.IO) {
      val header = repository.getHeaderOrDefault()
      val bioAvail = VaultBiometricHelper.checkAvailability(getApplication())
      cachedTrigger = header.trigger
      cachedRequirePassword = header.requirePassword
      _uiState.update {
        it.copy(
          triggerConfig = header.trigger,
          requirePassword = header.requirePassword,
          biometricEnabled = header.canUseBiometricUnlock && bioAvail == BiometricAvailability.AVAILABLE,
          biometricAvailability = bioAvail,
          flipToLockEnabled = header.flipToLockEnabled,
          shakeToLockEnabled = header.shakeToLockEnabled,
          usingDefaultPassword = header.usingDefaultPassword,
          hasRecoveryKey = header.hasRecoveryKey,
          autoLockTimeout = VaultAutoLockTimeout.fromDurationMs(header.autoLockMs),
        )
      }
    }
  }

  /**
   * Called synchronously from the calculator's "=" hook.
   * Fast O(1) check — never blocks the UI thread and never exposes vault state.
   */
  fun matchesSecretTrigger(calcState: CalculatorState): Boolean =
    cachedTrigger.matches(calcState)

  fun onSecretTriggerMatched() {
    viewModelScope.launch(Dispatchers.IO) {
      val headerResult = repository.ensureInitialized()
      val header =
        headerResult.getOrElse {
          // Storage restricted — surface clear message only if user explicitly triggered
          _uiState.update {
            it.copy(
              phase = VaultScreenPhase.PASSCODE_GATE,
              errorMessage = "Private storage is restricted on this device.",
            )
          }
          return@launch
        }

      cachedTrigger = header.trigger
      cachedRequirePassword = header.requirePassword

      if (repository.getLockoutRemainingMs() > 0L) {
        // Locked out after 5 wrong attempts: silently stay on normal calculator
        return@launch
      }

      if (header.requirePassword) {
        val bioAvail = VaultBiometricHelper.checkAvailability(getApplication())
        _uiState.update {
          it.copy(
            phase = VaultScreenPhase.PASSCODE_GATE,
            isVerifyingPasscode = false,
            errorMessage = null,
            statusMessage = null,
            hasRecoveryKey = header.hasRecoveryKey,
            biometricAvailability = bioAvail,
            biometricEnabled = header.canUseBiometricUnlock && bioAvail == BiometricAvailability.AVAILABLE,
          )
        }
      } else {
        val unlocked = repository.unlockPasswordless()
        unlocked.onSuccess { (mk, freshHeader) ->
          enterUnlockedVault(mk, freshHeader)
        }.onFailure {
          // Fall back cleanly to numeric keypad if keystore unavailable
          _uiState.update {
            it.copy(
              phase = VaultScreenPhase.PASSCODE_GATE,
              isVerifyingPasscode = false,
              errorMessage = null,
            )
          }
        }
      }
    }
  }

  fun cancelPasscodeGate() {
    _uiState.update {
      it.copy(
        phase = VaultScreenPhase.HIDDEN,
        isVerifyingPasscode = false,
        errorMessage = null,
      )
    }
  }

  fun submitPasscode(passcode: String) {
    if (_uiState.value.isVerifyingPasscode) return
    _uiState.update { it.copy(isVerifyingPasscode = true, errorMessage = null) }

    viewModelScope.launch(Dispatchers.IO) {
      when (val outcome = repository.unlockWithPassword(passcode)) {
        is UnlockOutcome.Success -> {
          enterUnlockedVault(outcome.masterKey, outcome.header)
        }
        is UnlockOutcome.WrongPassword, is UnlockOutcome.LockedOut -> {
          // Requirement: Wrong password silently returns to the normal calculator (no "vault" wording)
          _uiState.update {
            it.copy(
              phase = VaultScreenPhase.HIDDEN,
              isVerifyingPasscode = false,
              errorMessage = null,
            )
          }
        }
        is UnlockOutcome.StorageError -> {
          _uiState.update {
            it.copy(
              phase = VaultScreenPhase.HIDDEN,
              isVerifyingPasscode = false,
              errorMessage = null,
            )
          }
        }
      }
    }
  }

  fun recoverWithKey(recoveryKey: String, newPassword: String, confirmPassword: String) {
    if (newPassword.length < 3 || !newPassword.all { it.isDigit() }) {
      _uiState.update { it.copy(errorMessage = "Passcode must be numeric and at least 3 digits.") }
      return
    }
    if (newPassword != confirmPassword) {
      _uiState.update { it.copy(errorMessage = "Passcodes do not match.") }
      return
    }
    _uiState.update { it.copy(isVerifyingPasscode = true, errorMessage = null) }
    viewModelScope.launch(Dispatchers.IO) {
      val result = repository.recoverAndResetPassword(recoveryKey, newPassword)
      result.onSuccess { (mk, header) ->
        enterUnlockedVault(mk, header, initialStatus = "Password reset with recovery key.")
      }.onFailure { err ->
        _uiState.update {
          it.copy(
            isVerifyingPasscode = false,
            errorMessage = err.message ?: "Recovery failed.",
          )
        }
      }
    }
  }

  private fun enterUnlockedVault(
    unwrappedKey: ByteArray,
    header: VaultHeader,
    initialStatus: String? = null,
  ) {
    VaultCrypto.wipe(masterKey)
    masterKey = unwrappedKey
    val catalog = repository.loadCatalog(unwrappedKey).getOrElse {
      VaultCatalog(VaultDefaults.createDefaultSections(), emptyList())
    }
    val storage = repository.getStorageInfo(catalog.files.size)
    cachedTrigger = header.trigger
    cachedRequirePassword = header.requirePassword
    val timeout = VaultAutoLockTimeout.fromDurationMs(header.autoLockMs)
    val bioAvail = VaultBiometricHelper.checkAvailability(getApplication())

    _uiState.update {
      it.copy(
        phase = VaultScreenPhase.UNLOCKED,
        subScreen = VaultSubScreen.SECTIONS_GRID,
        isVerifyingPasscode = false,
        sections = catalog.sections,
        files = catalog.files,
        activeSectionId = null,
        activeViewerItem = null,
        isEditingNewNote = false,
        searchQuery = "",
        selectedFileIds = emptySet(),
        requirePassword = header.requirePassword,
        biometricEnabled = header.canUseBiometricUnlock && bioAvail == BiometricAvailability.AVAILABLE,
        biometricAvailability = bioAvail,
        flipToLockEnabled = header.flipToLockEnabled,
        shakeToLockEnabled = header.shakeToLockEnabled,
        usingDefaultPassword = header.usingDefaultPassword,
        hasRecoveryKey = header.hasRecoveryKey,
        triggerConfig = header.trigger,
        autoLockTimeout = timeout,
        storageInfo = storage,
        oneTimeRecoveryKey = null,
        statusMessage = initialStatus,
        errorMessage = storage.storageWarning,
      )
    }
    resetInactivityTimer(timeout)
  }

  fun lockVault() {
    inactivityJob?.cancel()
    inactivityJob = null
    VaultCrypto.wipe(masterKey)
    masterKey = null
    repository.shredTempFiles()
    _uiState.update {
      it.copy(
        phase = VaultScreenPhase.HIDDEN,
        subScreen = VaultSubScreen.SECTIONS_GRID,
        isVerifyingPasscode = false,
        sections = emptyList(),
        files = emptyList(),
        activeSectionId = null,
        activeViewerItem = null,
        isEditingNewNote = false,
        searchQuery = "",
        selectedFileIds = emptySet(),
        progress = null,
        oneTimeRecoveryKey = null,
        statusMessage = null,
        errorMessage = null,
      )
    }
  }

  fun onUserInteraction() {
    val state = _uiState.value
    if (state.phase == VaultScreenPhase.UNLOCKED) {
      resetInactivityTimer(state.autoLockTimeout)
    }
  }

  private fun resetInactivityTimer(timeout: VaultAutoLockTimeout) {
    inactivityJob?.cancel()
    if (timeout.durationMs > 0L && _uiState.value.phase == VaultScreenPhase.UNLOCKED) {
      inactivityJob =
        viewModelScope.launch {
          delay(timeout.durationMs)
          lockVault()
        }
    }
  }

  // --- Navigation inside Vault ---

  fun openSection(sectionId: String) {
    onUserInteraction()
    _uiState.update {
      it.copy(
        subScreen = VaultSubScreen.SECTION_DETAIL,
        activeSectionId = sectionId,
        searchQuery = "",
        selectedFileIds = emptySet(),
        activeViewerItem = null,
        isEditingNewNote = false,
      )
    }
  }

  fun backToSectionsGrid() {
    onUserInteraction()
    repository.shredTempFiles()
    _uiState.update {
      it.copy(
        subScreen = VaultSubScreen.SECTIONS_GRID,
        activeSectionId = null,
        searchQuery = "",
        selectedFileIds = emptySet(),
        activeViewerItem = null,
        isEditingNewNote = false,
      )
    }
  }

  fun openSettings() {
    onUserInteraction()
    viewModelScope.launch(Dispatchers.IO) {
      val info = repository.getStorageInfo(_uiState.value.files.size)
      val bioAvail = VaultBiometricHelper.checkAvailability(getApplication())
      _uiState.update {
        it.copy(
          subScreen = VaultSubScreen.SETTINGS,
          storageInfo = info,
          biometricAvailability = bioAvail,
          selectedFileIds = emptySet(),
          activeViewerItem = null,
          isEditingNewNote = false,
        )
      }
    }
  }

  fun openFileViewer(item: VaultFileItem) {
    onUserInteraction()
    _uiState.update { it.copy(activeViewerItem = item, isEditingNewNote = false) }
  }

  fun openNewNoteEditor() {
    onUserInteraction()
    _uiState.update { it.copy(activeViewerItem = null, isEditingNewNote = true) }
  }

  fun closeViewer() {
    onUserInteraction()
    repository.shredTempFiles()
    _uiState.update { it.copy(activeViewerItem = null, isEditingNewNote = false) }
  }

  fun updateSearchQuery(query: String) {
    onUserInteraction()
    _uiState.update { it.copy(searchQuery = query) }
  }

  fun updateSort(field: VaultSortField, order: VaultSortOrder) {
    onUserInteraction()
    _uiState.update { it.copy(sortField = field, sortOrder = order) }
  }

  fun toggleFileSelection(fileId: String) {
    onUserInteraction()
    _uiState.update { state ->
      val next = state.selectedFileIds.toMutableSet()
      if (!next.add(fileId)) next.remove(fileId)
      state.copy(selectedFileIds = next)
    }
  }

  fun selectAllInActiveSection() {
    onUserInteraction()
    val state = _uiState.value
    val ids = state.filteredAndSortedFiles(state.activeSectionId).map { it.id }.toSet()
    _uiState.update { it.copy(selectedFileIds = ids) }
  }

  fun clearSelection() {
    onUserInteraction()
    _uiState.update { it.copy(selectedFileIds = emptySet()) }
  }

  fun clearBannerMessages() {
    _uiState.update { it.copy(statusMessage = null, errorMessage = null) }
  }

  fun dismissOneTimeRecoveryKey() {
    _uiState.update { it.copy(oneTimeRecoveryKey = null) }
  }

  // --- Sections CRUD & Reordering ---

  fun createSection(name: String) {
    val mk = masterKey ?: return
    val clean = name.trim().take(36)
    if (clean.isEmpty()) return
    onUserInteraction()
    viewModelScope.launch(Dispatchers.IO) {
      val current = _uiState.value
      val newSec =
        VaultSection(
          id = "sec_${UUID.randomUUID().toString().take(8)}",
          name = clean,
          iconType = VaultSectionIcon.CUSTOM,
          isDefault = false,
          order = current.sections.size,
        )
      val nextSections = current.sections + newSec
      repository.saveCatalog(VaultCatalog(nextSections, current.files), mk).onSuccess {
        _uiState.update { it.copy(sections = nextSections, statusMessage = "Section \"$clean\" created.") }
      }.onFailure { err ->
        _uiState.update { it.copy(errorMessage = err.message ?: "Failed to create section.") }
      }
    }
  }

  fun renameSection(sectionId: String, newName: String) {
    val mk = masterKey ?: return
    val clean = newName.trim().take(36)
    if (clean.isEmpty()) return
    onUserInteraction()
    viewModelScope.launch(Dispatchers.IO) {
      val current = _uiState.value
      val nextSections = current.sections.map { if (it.id == sectionId) it.copy(name = clean) else it }
      repository.saveCatalog(VaultCatalog(nextSections, current.files), mk).onSuccess {
        _uiState.update { it.copy(sections = nextSections, statusMessage = "Section renamed.") }
      }.onFailure { err ->
        _uiState.update { it.copy(errorMessage = err.message ?: "Failed to rename section.") }
      }
    }
  }

  fun deleteSection(sectionId: String, deleteContainedFiles: Boolean) {
    val mk = masterKey ?: return
    onUserInteraction()
    viewModelScope.launch(Dispatchers.IO) {
      val current = _uiState.value
      val target = current.sections.firstOrNull { it.id == sectionId } ?: return@launch
      if (target.isDefault) return@launch
      val nextSections =
        current.sections.filterNot { it.id == sectionId }.mapIndexed { idx, s -> s.copy(order = idx) }
      val affected = current.files.filter { it.sectionId == sectionId }
      val nextFiles =
        if (deleteContainedFiles) {
          repository.deleteFilePayloads(affected.map { it.id })
          current.files.filterNot { it.sectionId == sectionId }
        } else {
          val fallbackId =
            nextSections.firstOrNull { it.id == VaultDefaults.SECTION_OTHER }?.id
              ?: nextSections.first().id
          current.files.map { if (it.sectionId == sectionId) it.copy(sectionId = fallbackId) else it }
        }
      repository.saveCatalog(VaultCatalog(nextSections, nextFiles), mk).onSuccess {
        val info = repository.getStorageInfo(nextFiles.size)
        _uiState.update {
          it.copy(
            sections = nextSections,
            files = nextFiles,
            storageInfo = info,
            activeSectionId = if (it.activeSectionId == sectionId) null else it.activeSectionId,
            subScreen = if (it.activeSectionId == sectionId) VaultSubScreen.SECTIONS_GRID else it.subScreen,
            statusMessage = "Section \"${target.name}\" deleted.",
          )
        }
      }.onFailure { err ->
        _uiState.update { it.copy(errorMessage = err.message ?: "Failed to delete section.") }
      }
    }
  }

  fun reorderSection(sectionId: String, moveEarlier: Boolean) {
    val mk = masterKey ?: return
    onUserInteraction()
    viewModelScope.launch(Dispatchers.IO) {
      val current = _uiState.value
      val sorted = current.sections.sortedBy { it.order }.toMutableList()
      val idx = sorted.indexOfFirst { it.id == sectionId }
      if (idx < 0) return@launch
      val swapIdx = if (moveEarlier) idx - 1 else idx + 1
      if (swapIdx !in sorted.indices) return@launch
      val tmp = sorted[idx]
      sorted[idx] = sorted[swapIdx]
      sorted[swapIdx] = tmp
      val reindexed = sorted.mapIndexed { i, s -> s.copy(order = i) }
      repository.saveCatalog(VaultCatalog(reindexed, current.files), mk).onSuccess {
        _uiState.update { it.copy(sections = reindexed) }
      }
    }
  }

  // --- File & Note Operations ---

  fun importFiles(uris: List<Uri>, sectionId: String) {
    val mk = masterKey ?: return
    if (uris.isEmpty()) return
    onUserInteraction()
    viewModelScope.launch(Dispatchers.IO) {
      val added = mutableListOf<VaultFileItem>()
      var firstError: String? = null
      uris.forEachIndexed { idx, uri ->
        _uiState.update {
          it.copy(
            progress = VaultProgressState("Encrypting files...", idx + 1, uris.size),
            errorMessage = null,
          )
        }
        val res = repository.importFileFromUri(uri, sectionId, mk)
        res.onSuccess { added.add(it) }
        res.onFailure { err -> if (firstError == null) firstError = err.message }
      }
      if (added.isNotEmpty()) {
        val current = _uiState.value
        val nextFiles = added + current.files
        repository.saveCatalog(VaultCatalog(current.sections, nextFiles), mk)
        val info = repository.getStorageInfo(nextFiles.size)
        _uiState.update {
          it.copy(
            files = nextFiles,
            storageInfo = info,
            progress = null,
            statusMessage = "Encrypted ${added.size} file${if (added.size == 1) "" else "s"}.",
            errorMessage = firstError,
          )
        }
      } else {
        _uiState.update {
          it.copy(
            progress = null,
            errorMessage = firstError ?: "No files could be imported.",
          )
        }
      }
    }
  }

  fun saveNote(sectionId: String, existingItem: VaultFileItem?, title: String, body: String) {
    val mk = masterKey ?: return
    onUserInteraction()
    viewModelScope.launch(Dispatchers.IO) {
      repository.saveNote(sectionId, existingItem, title, body, mk).onSuccess { saved ->
        val current = _uiState.value
        val nextFiles =
          if (existingItem != null) {
            current.files.map { if (it.id == existingItem.id) saved else it }
          } else {
            listOf(saved) + current.files
          }
        repository.saveCatalog(VaultCatalog(current.sections, nextFiles), mk)
        val info = repository.getStorageInfo(nextFiles.size)
        _uiState.update {
          it.copy(
            files = nextFiles,
            storageInfo = info,
            activeViewerItem = null,
            isEditingNewNote = false,
            statusMessage = "Encrypted note saved.",
          )
        }
      }.onFailure { err ->
        _uiState.update { it.copy(errorMessage = err.message ?: "Failed to save note.") }
      }
    }
  }

  fun renameFile(item: VaultFileItem, newName: String) {
    val mk = masterKey ?: return
    val clean = newName.trim().take(120)
    if (clean.isEmpty()) return
    onUserInteraction()
    viewModelScope.launch(Dispatchers.IO) {
      val current = _uiState.value
      val now = System.currentTimeMillis()
      val nextFiles =
        current.files.map { if (it.id == item.id) it.copy(name = clean, updatedAtMs = now) else it }
      repository.saveCatalog(VaultCatalog(current.sections, nextFiles), mk).onSuccess {
        _uiState.update {
          it.copy(
            files = nextFiles,
            activeViewerItem =
              if (it.activeViewerItem?.id == item.id) {
                it.activeViewerItem.copy(name = clean, updatedAtMs = now)
              } else {
                it.activeViewerItem
              },
            statusMessage = "Renamed to \"$clean\".",
          )
        }
      }
    }
  }

  fun deleteFiles(fileIds: Set<String>) {
    val mk = masterKey ?: return
    if (fileIds.isEmpty()) return
    onUserInteraction()
    viewModelScope.launch(Dispatchers.IO) {
      val current = _uiState.value
      repository.deleteFilePayloads(fileIds)
      val nextFiles = current.files.filterNot { it.id in fileIds }
      repository.saveCatalog(VaultCatalog(current.sections, nextFiles), mk).onSuccess {
        val info = repository.getStorageInfo(nextFiles.size)
        _uiState.update {
          it.copy(
            files = nextFiles,
            storageInfo = info,
            selectedFileIds = it.selectedFileIds - fileIds,
            activeViewerItem =
              if (it.activeViewerItem?.id in fileIds) null else it.activeViewerItem,
            statusMessage = "Deleted ${fileIds.size} item${if (fileIds.size == 1) "" else "s"}.",
          )
        }
      }
    }
  }

  fun moveFiles(fileIds: Set<String>, targetSectionId: String) {
    val mk = masterKey ?: return
    if (fileIds.isEmpty()) return
    onUserInteraction()
    viewModelScope.launch(Dispatchers.IO) {
      val current = _uiState.value
      val now = System.currentTimeMillis()
      val nextFiles =
        current.files.map {
          if (it.id in fileIds) it.copy(sectionId = targetSectionId, updatedAtMs = now) else it
        }
      val targetName = current.sections.firstOrNull { it.id == targetSectionId }?.name ?: "section"
      repository.saveCatalog(VaultCatalog(current.sections, nextFiles), mk).onSuccess {
        _uiState.update {
          it.copy(
            files = nextFiles,
            selectedFileIds = emptySet(),
            statusMessage = "Moved ${fileIds.size} item${if (fileIds.size == 1) "" else "s"} to $targetName.",
          )
        }
      }
    }
  }

  fun exportFile(item: VaultFileItem, destUri: Uri) {
    val mk = masterKey ?: return
    onUserInteraction()
    viewModelScope.launch(Dispatchers.IO) {
      _uiState.update { it.copy(progress = VaultProgressState("Exporting ${item.name}...", 1, 1)) }
      repository.exportFileToUri(item, destUri, mk).onSuccess {
        _uiState.update {
          it.copy(progress = null, statusMessage = "Exported \"${item.name}\" successfully.")
        }
      }.onFailure { err ->
        _uiState.update {
          it.copy(progress = null, errorMessage = err.message ?: "Export failed.")
        }
      }
    }
  }

  suspend fun loadDecryptedThumbnail(item: VaultFileItem): ByteArray? =
    withContext(Dispatchers.IO) {
      val mk = masterKey ?: return@withContext null
      repository.readDecryptedThumbnail(item, mk)
    }

  suspend fun loadDecryptedBytes(item: VaultFileItem): Result<ByteArray> =
    withContext(Dispatchers.IO) {
      val mk = masterKey ?: return@withContext Result.failure(IllegalStateException("Vault locked"))
      repository.readDecryptedBytes(item, mk)
    }

  suspend fun decryptToTempFile(item: VaultFileItem): Result<File> =
    withContext(Dispatchers.IO) {
      val mk = masterKey ?: return@withContext Result.failure(IllegalStateException("Vault locked"))
      repository.decryptToTempFile(item, mk)
    }

  fun shredTempFilesNow() {
    viewModelScope.launch(Dispatchers.IO) { repository.shredTempFiles() }
  }

  // --- Security Settings & Encrypted Backups ---

  fun changePassword(currentPwd: String, newPwd: String, confirmPwd: String) {
    val mk = masterKey ?: return
    onUserInteraction()
    if (newPwd.length < 3 || !newPwd.all { it.isDigit() }) {
      _uiState.update { it.copy(errorMessage = "New password must be numeric and at least 3 digits.") }
      return
    }
    if (newPwd != confirmPwd) {
      _uiState.update { it.copy(errorMessage = "New password and confirmation do not match.") }
      return
    }
    if (newPwd == currentPwd) {
      _uiState.update { it.copy(errorMessage = "New password must differ from current password.") }
      return
    }

    viewModelScope.launch(Dispatchers.IO) {
      _uiState.update { it.copy(progress = VaultProgressState("Re-wrapping encryption key...", 1, 1)) }
      repository.changePassword(currentPwd, newPwd, mk).onSuccess { updated ->
        _uiState.update {
          it.copy(
            progress = null,
            usingDefaultPassword = updated.usingDefaultPassword,
            statusMessage = "Password updated. All existing encrypted files remain readable.",
            errorMessage = null,
          )
        }
      }.onFailure { err ->
        _uiState.update {
          it.copy(progress = null, errorMessage = err.message ?: "Failed to change password.")
        }
      }
    }
  }

  fun setRequirePassword(enabled: Boolean) {
    val mk = masterKey ?: return
    onUserInteraction()
    viewModelScope.launch(Dispatchers.IO) {
      repository.setRequirePassword(enabled, mk).onSuccess { updated ->
        cachedRequirePassword = updated.requirePassword
        _uiState.update {
          it.copy(
            requirePassword = updated.requirePassword,
            statusMessage =
              if (enabled) {
                "Passcode required after secret trigger."
              } else {
                "Passwordless trigger enabled (less secure — anyone entering the trigger can open Vault)."
              },
          )
        }
      }.onFailure { err ->
        _uiState.update { it.copy(errorMessage = err.message ?: "Could not update setting.") }
      }
    }
  }

  fun updateTriggerConfig(firstNumber: String, operator: CalcOperator, secondNumber: String) {
    onUserInteraction()
    val a = firstNumber.trim()
    val b = secondNumber.trim()
    if (a.toDoubleOrNull() == null || b.toDoubleOrNull() == null) {
      _uiState.update { it.copy(errorMessage = "Enter valid numbers for both sides of the trigger.") }
      return
    }
    val nextConfig = VaultTriggerConfig(a, operator, b)
    viewModelScope.launch(Dispatchers.IO) {
      repository.updateTriggerConfig(nextConfig).onSuccess { updated ->
        cachedTrigger = updated.trigger
        _uiState.update {
          it.copy(
            triggerConfig = updated.trigger,
            statusMessage = "Secret trigger updated to ${updated.trigger.formattedPreview()}",
            errorMessage = null,
          )
        }
      }.onFailure { err ->
        _uiState.update { it.copy(errorMessage = err.message ?: "Could not save trigger.") }
      }
    }
  }

  fun generateRecoveryKey() {
    val mk = masterKey ?: return
    onUserInteraction()
    viewModelScope.launch(Dispatchers.IO) {
      _uiState.update { it.copy(progress = VaultProgressState("Generating recovery key...", 1, 1)) }
      repository.generateAndStoreRecoveryKey(mk).onSuccess { (displayKey, updated) ->
        _uiState.update {
          it.copy(
            progress = null,
            hasRecoveryKey = updated.hasRecoveryKey,
            oneTimeRecoveryKey = displayKey,
            errorMessage = null,
          )
        }
      }.onFailure { err ->
        _uiState.update { it.copy(progress = null, errorMessage = err.message ?: "Failed to create recovery key.") }
      }
    }
  }

  fun updateAutoLockTimeout(timeout: VaultAutoLockTimeout) {
    onUserInteraction()
    viewModelScope.launch(Dispatchers.IO) {
      repository.updateAutoLockTimeout(timeout).onSuccess {
        _uiState.update { it.copy(autoLockTimeout = timeout, statusMessage = "Auto-lock set to ${timeout.label}.") }
        resetInactivityTimer(timeout)
      }
    }
  }

  fun setFlipToLock(enabled: Boolean) {
    onUserInteraction()
    val shake = _uiState.value.shakeToLockEnabled
    viewModelScope.launch(Dispatchers.IO) {
      repository.updateMotionLockSettings(flipEnabled = enabled, shakeEnabled = shake).onSuccess {
        _uiState.update {
          it.copy(
            flipToLockEnabled = enabled,
            statusMessage =
              if (enabled) "Flip face-down instant lock enabled." else "Flip face-down lock disabled.",
          )
        }
      }
    }
  }

  fun setShakeToLock(enabled: Boolean) {
    onUserInteraction()
    val flip = _uiState.value.flipToLockEnabled
    viewModelScope.launch(Dispatchers.IO) {
      repository.updateMotionLockSettings(flipEnabled = flip, shakeEnabled = enabled).onSuccess {
        _uiState.update {
          it.copy(
            shakeToLockEnabled = enabled,
            statusMessage =
              if (enabled) "Shake-to-lock enabled." else "Shake-to-lock disabled.",
          )
        }
      }
    }
  }

  fun enableBiometricUnlock(activityContext: Context) {
    val mk = masterKey ?: return
    onUserInteraction()
    val availability = VaultBiometricHelper.checkAvailability(activityContext)
    if (availability != BiometricAvailability.AVAILABLE) {
      val msg =
        if (availability == BiometricAvailability.NOT_ENROLLED) {
          "No fingerprint or strong biometric enrolled in Android Settings."
        } else {
          "Biometric hardware is not available on this device."
        }
      _uiState.update { it.copy(biometricAvailability = availability, errorMessage = msg) }
      return
    }

    VaultBiometricHelper.promptEnrollMasterKey(
      context = activityContext,
      masterKey = mk,
      onSuccess = { wrappedBlob ->
        viewModelScope.launch(Dispatchers.IO) {
          repository.saveBiometricWrappedKey(wrappedBlob).onSuccess {
            _uiState.update {
              it.copy(
                biometricEnabled = true,
                biometricAvailability = BiometricAvailability.AVAILABLE,
                statusMessage = "Biometric unlock enabled.",
                errorMessage = null,
              )
            }
          }.onFailure { err ->
            _uiState.update { it.copy(errorMessage = err.message ?: "Failed to save biometric key.") }
          }
        }
      },
      onError = { errMsg ->
        _uiState.update { it.copy(errorMessage = errMsg) }
      },
    )
  }

  fun disableBiometricUnlock() {
    onUserInteraction()
    viewModelScope.launch(Dispatchers.IO) {
      repository.disableBiometricUnlock().onSuccess {
        _uiState.update {
          it.copy(
            biometricEnabled = false,
            statusMessage = "Biometric unlock disabled.",
            errorMessage = null,
          )
        }
      }
    }
  }

  fun promptBiometricUnlock(activityContext: Context) {
    if (_uiState.value.phase != VaultScreenPhase.PASSCODE_GATE || _uiState.value.isVerifyingPasscode) {
      return
    }
    viewModelScope.launch(Dispatchers.IO) {
      val header = repository.ensureInitialized().getOrNull() ?: return@launch
      val wrapped = header.biometricWrappedMasterKey
      if (!header.biometricEnabled || wrapped == null) return@launch
      if (repository.getLockoutRemainingMs() > 0L) return@launch

      withContext(Dispatchers.Main) {
        VaultBiometricHelper.promptUnlockMasterKey(
          context = activityContext,
          wrappedBlob = wrapped,
          onSuccess = { unwrappedKey ->
            viewModelScope.launch(Dispatchers.IO) {
              enterUnlockedVault(unwrappedKey, header)
            }
          },
          onFallbackToPin = {
            // Stay quietly on numeric keypad so user can enter passcode
          },
          onInvalidated = {
            viewModelScope.launch(Dispatchers.IO) {
              repository.disableBiometricUnlock()
              _uiState.update { it.copy(biometricEnabled = false) }
            }
          },
        )
      }
    }
  }

  fun exportEncryptedBackup(destUri: Uri, backupPassword: String) {
    val mk = masterKey ?: return
    onUserInteraction()
    viewModelScope.launch(Dispatchers.IO) {
      _uiState.update { it.copy(progress = VaultProgressState("Creating encrypted backup...", 0, 1)) }
      repository.exportEncryptedBackup(destUri, backupPassword, mk) { cur, tot ->
        _uiState.update { it.copy(progress = VaultProgressState("Encrypting backup...", cur, tot)) }
      }.onSuccess { count ->
        _uiState.update {
          it.copy(
            progress = null,
            statusMessage = "Encrypted backup exported ($count file${if (count == 1) "" else "s"}).",
            errorMessage = null,
          )
        }
      }.onFailure { err ->
        _uiState.update {
          it.copy(progress = null, errorMessage = err.message ?: "Backup export failed.")
        }
      }
    }
  }

  fun importEncryptedBackup(srcUri: Uri, backupPassword: String) {
    val mk = masterKey ?: return
    onUserInteraction()
    viewModelScope.launch(Dispatchers.IO) {
      _uiState.update { it.copy(progress = VaultProgressState("Decrypting backup...", 0, 1)) }
      repository.importEncryptedBackup(srcUri, backupPassword, mk) { cur, tot ->
        _uiState.update { it.copy(progress = VaultProgressState("Restoring files...", cur, tot)) }
      }.onSuccess { (catalog, count) ->
        val info = repository.getStorageInfo(catalog.files.size)
        _uiState.update {
          it.copy(
            sections = catalog.sections,
            files = catalog.files,
            storageInfo = info,
            progress = null,
            statusMessage = "Restored $count encrypted item${if (count == 1) "" else "s"} from backup.",
            errorMessage = null,
          )
        }
      }.onFailure { err ->
        _uiState.update {
          it.copy(progress = null, errorMessage = err.message ?: "Backup import failed.")
        }
      }
    }
  }

  override fun onCleared() {
    super.onCleared()
    inactivityJob?.cancel()
    VaultCrypto.wipe(masterKey)
    masterKey = null
    repository.shredTempFiles()
  }
}
