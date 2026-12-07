package com.example.vault.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import com.example.vault.VaultDefaults
import com.example.vault.VaultMotionLockDetector
import com.example.vault.VaultScreenPhase
import com.example.vault.VaultSubScreen
import com.example.vault.VaultUiState
import com.example.vault.VaultViewModel

/**
 * Self-contained overlay hosting the Hidden Vault flows (discreet numeric keypad,
 * unlocked sections grid, section browser, in-app viewers, and security settings).
 * Mounted above the untouched calculator only when the secret trigger activates it.
 */
@Composable
fun VaultRootOverlay(
  uiState: VaultUiState,
  vaultViewModel: VaultViewModel,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current

  DisposableEffect(
    uiState.phase,
    uiState.flipToLockEnabled,
    uiState.shakeToLockEnabled,
  ) {
    val active =
      uiState.phase == VaultScreenPhase.UNLOCKED &&
        (uiState.flipToLockEnabled || uiState.shakeToLockEnabled)
    val detector =
      if (active) {
        VaultMotionLockDetector(
          context = context,
          flipEnabled = uiState.flipToLockEnabled,
          shakeEnabled = uiState.shakeToLockEnabled,
          onLockTriggered = { vaultViewModel.lockVault() },
        ).also { it.start() }
      } else {
        null
      }
    onDispose {
      detector?.stop()
    }
  }

  AnimatedVisibility(
    visible = uiState.isVisible,
    enter = fadeIn(animationSpec = tween(180)),
    exit = fadeOut(animationSpec = tween(140)),
    modifier = modifier.fillMaxSize(),
  ) {
    // Intercept hardware/system Back cleanly inside Vault
    BackHandler(enabled = uiState.isVisible) {
      when {
        uiState.phase == VaultScreenPhase.PASSCODE_GATE -> vaultViewModel.cancelPasscodeGate()
        uiState.activeViewerItem != null || uiState.isEditingNewNote -> vaultViewModel.closeViewer()
        uiState.isMultiSelectActive -> vaultViewModel.clearSelection()
        uiState.subScreen != VaultSubScreen.SECTIONS_GRID -> vaultViewModel.backToSectionsGrid()
        else -> vaultViewModel.lockVault()
      }
    }

    // Track pointer activity without consuming events to keep inactivity auto-lock accurate
    Box(
      modifier =
        Modifier
          .fillMaxSize()
          .pointerInput(uiState.phase) {
            awaitPointerEventScope {
              while (true) {
                awaitPointerEvent(PointerEventPass.Initial)
                vaultViewModel.onUserInteraction()
              }
            }
          },
    ) {
      when (uiState.phase) {
        VaultScreenPhase.HIDDEN -> Unit

        VaultScreenPhase.PASSCODE_GATE -> {
          VaultPasscodeScreen(
            isVerifying = uiState.isVerifyingPasscode,
            hasRecoveryKey = uiState.hasRecoveryKey,
            biometricEnabled = uiState.biometricEnabled,
            errorMessage = uiState.errorMessage,
            onSubmit = { code -> vaultViewModel.submitPasscode(code) },
            onBiometricUnlock = { vaultViewModel.promptBiometricUnlock(context) },
            onRecover = { key, newPwd, confirmPwd ->
              vaultViewModel.recoverWithKey(key, newPwd, confirmPwd)
            },
            onCancel = { vaultViewModel.cancelPasscodeGate() },
          )
        }

        VaultScreenPhase.UNLOCKED -> {
          val activeItem = uiState.activeViewerItem
          when {
            uiState.isEditingNewNote -> {
              val targetSectionId = uiState.activeSectionId ?: VaultDefaults.SECTION_NOTES
              VaultNoteEditorScreen(
                existingItem = null,
                loadDecryptedBytes = { item -> vaultViewModel.loadDecryptedBytes(item) },
                onSave = { title, body -> vaultViewModel.saveNote(targetSectionId, null, title, body) },
                onClose = { vaultViewModel.closeViewer() },
              )
            }

            activeItem != null -> {
              val siblingImages =
                uiState
                  .filteredAndSortedFiles(activeItem.sectionId)
                  .filter { it.isImage }
              VaultFileViewerRouter(
                item = activeItem,
                siblingImages = siblingImages,
                loadDecryptedBytes = { item -> vaultViewModel.loadDecryptedBytes(item) },
                decryptToTempFile = { item -> vaultViewModel.decryptToTempFile(item) },
                onShredTempFiles = { vaultViewModel.shredTempFilesNow() },
                onSaveNote = { item, title, body ->
                  vaultViewModel.saveNote(item.sectionId, item, title, body)
                },
                onExportFile = { item, uri -> vaultViewModel.exportFile(item, uri) },
                onClose = { vaultViewModel.closeViewer() },
              )
            }

            uiState.subScreen == VaultSubScreen.SETTINGS -> {
              VaultSettingsScreen(
                uiState = uiState,
                onBack = { vaultViewModel.backToSectionsGrid() },
                onLock = { vaultViewModel.lockVault() },
                onChangePassword = { cur, next, conf -> vaultViewModel.changePassword(cur, next, conf) },
                onSetRequirePassword = { enabled -> vaultViewModel.setRequirePassword(enabled) },
                onToggleBiometric = { enabled ->
                  if (enabled) {
                    vaultViewModel.enableBiometricUnlock(context)
                  } else {
                    vaultViewModel.disableBiometricUnlock()
                  }
                },
                onToggleFlipToLock = { enabled -> vaultViewModel.setFlipToLock(enabled) },
                onToggleShakeToLock = { enabled -> vaultViewModel.setShakeToLock(enabled) },
                onUpdateTrigger = { a, op, b -> vaultViewModel.updateTriggerConfig(a, op, b) },
                onGenerateRecoveryKey = { vaultViewModel.generateRecoveryKey() },
                onDismissRecoveryKey = { vaultViewModel.dismissOneTimeRecoveryKey() },
                onUpdateAutoLock = { timeout -> vaultViewModel.updateAutoLockTimeout(timeout) },
                onExportBackup = { uri, pwd -> vaultViewModel.exportEncryptedBackup(uri, pwd) },
                onImportBackup = { uri, pwd -> vaultViewModel.importEncryptedBackup(uri, pwd) },
                onDismissBanners = { vaultViewModel.clearBannerMessages() },
              )
            }

            uiState.subScreen == VaultSubScreen.SECTION_DETAIL -> {
              val secId = uiState.activeSectionId ?: VaultDefaults.SECTION_OTHER
              VaultSectionScreen(
                uiState = uiState,
                loadThumbnail = { item -> vaultViewModel.loadDecryptedThumbnail(item) },
                onBack = { vaultViewModel.backToSectionsGrid() },
                onLock = { vaultViewModel.lockVault() },
                onSearchChange = { q -> vaultViewModel.updateSearchQuery(q) },
                onSortChange = { field, order -> vaultViewModel.updateSort(field, order) },
                onImportUris = { uris -> vaultViewModel.importFiles(uris, secId) },
                onNewNote = { vaultViewModel.openNewNoteEditor() },
                onOpenFile = { item -> vaultViewModel.openFileViewer(item) },
                onToggleSelect = { id -> vaultViewModel.toggleFileSelection(id) },
                onSelectAll = { vaultViewModel.selectAllInActiveSection() },
                onClearSelection = { vaultViewModel.clearSelection() },
                onRenameFile = { item, name -> vaultViewModel.renameFile(item, name) },
                onDeleteFiles = { ids -> vaultViewModel.deleteFiles(ids) },
                onMoveFiles = { ids, targetSec -> vaultViewModel.moveFiles(ids, targetSec) },
                onExportFile = { item, uri -> vaultViewModel.exportFile(item, uri) },
                onDismissBanners = { vaultViewModel.clearBannerMessages() },
              )
            }

            else -> {
              VaultHomeScreen(
                uiState = uiState,
                onOpenSection = { secId -> vaultViewModel.openSection(secId) },
                onOpenFile = { item -> vaultViewModel.openFileViewer(item) },
                onSearchChange = { q -> vaultViewModel.updateSearchQuery(q) },
                onCreateSection = { name -> vaultViewModel.createSection(name) },
                onRenameSection = { id, name -> vaultViewModel.renameSection(id, name) },
                onDeleteSection = { id, deleteFiles -> vaultViewModel.deleteSection(id, deleteFiles) },
                onReorderSection = { id, earlier -> vaultViewModel.reorderSection(id, earlier) },
                onOpenSettings = { vaultViewModel.openSettings() },
                onLock = { vaultViewModel.lockVault() },
                onDismissBanners = { vaultViewModel.clearBannerMessages() },
              )
            }
          }
        }
      }
    }
  }
}
