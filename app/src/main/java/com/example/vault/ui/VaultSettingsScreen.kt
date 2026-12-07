package com.example.vault.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material3.HorizontalDivider
import com.example.calculator.CalcOperator
import com.example.vault.BiometricAvailability
import com.example.vault.VaultAutoLockTimeout
import com.example.vault.VaultUiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VaultSettingsScreen(
  uiState: VaultUiState,
  onBack: () -> Unit,
  onLock: () -> Unit,
  onChangePassword: (current: String, next: String, confirm: String) -> Unit,
  onSetRequirePassword: (Boolean) -> Unit,
  onToggleBiometric: (Boolean) -> Unit,
  onToggleFlipToLock: (Boolean) -> Unit,
  onToggleShakeToLock: (Boolean) -> Unit,
  onUpdateTrigger: (first: String, op: CalcOperator, second: String) -> Unit,
  onGenerateRecoveryKey: () -> Unit,
  onDismissRecoveryKey: () -> Unit,
  onUpdateAutoLock: (VaultAutoLockTimeout) -> Unit,
  onExportBackup: (Uri, String) -> Unit,
  onImportBackup: (Uri, String) -> Unit,
  onDismissBanners: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val clipboard = LocalClipboardManager.current

  // Change password fields
  var currentPwd by remember { mutableStateOf("") }
  var newPwd by remember { mutableStateOf("") }
  var confirmPwd by remember { mutableStateOf("") }

  // Trigger editor fields
  var trigFirst by remember(uiState.triggerConfig) { mutableStateOf(uiState.triggerConfig.firstNumber) }
  var trigOp by remember(uiState.triggerConfig) { mutableStateOf(uiState.triggerConfig.operator) }
  var trigSecond by remember(uiState.triggerConfig) { mutableStateOf(uiState.triggerConfig.secondNumber) }

  // Dialogs
  var showDisablePasswordWarning by remember { mutableStateOf(false) }
  var pendingBackupMode by remember { mutableStateOf<String?>(null) } // "EXPORT" or "IMPORT"
  var pendingBackupPassword by remember { mutableStateOf("") }

  val exportBackupLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) { uri ->
      val pwd = pendingBackupPassword
      pendingBackupPassword = ""
      if (uri != null && pwd.length >= 3) {
        onExportBackup(uri, pwd)
      }
    }

  val importBackupLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
      val pwd = pendingBackupPassword
      pendingBackupPassword = ""
      if (uri != null && pwd.length >= 3) {
        onImportBackup(uri, pwd)
      }
    }

  Column(
    modifier =
      modifier
        .fillMaxSize()
        .background(VaultPalette.Background)
        .windowInsetsPadding(WindowInsets.safeDrawing)
        .testTag("vault_settings_screen"),
  ) {
    // Top bar
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onBack, modifier = Modifier.testTag("vault_settings_back")) {
          Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
            contentDescription = "Back to Vault",
            tint = VaultPalette.TextPrimary,
          )
        }
        Text(
          text = "Vault Security & Settings",
          fontSize = 18.sp,
          fontWeight = FontWeight.Bold,
          color = VaultPalette.TextPrimary,
        )
      }
      IconButton(onClick = onLock) {
        Icon(Icons.Default.Lock, contentDescription = "Lock Vault", tint = VaultPalette.Accent)
      }
    }

    Column(
      modifier =
        Modifier
          .weight(1f)
          .fillMaxWidth()
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 16.dp, vertical = 8.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      VaultBannerStrip(
        statusMessage = uiState.statusMessage,
        errorMessage = uiState.errorMessage,
        onDismiss = onDismissBanners,
      )

      uiState.progress?.let { prog ->
        Column(
          modifier =
            Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(12.dp))
              .background(VaultPalette.Surface)
              .border(1.dp, VaultPalette.Border, RoundedCornerShape(12.dp))
              .padding(12.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Text(prog.label, color = VaultPalette.TextPrimary, fontSize = 13.sp)
          LinearProgressIndicator(
            progress = { prog.fraction },
            color = VaultPalette.Accent,
            trackColor = VaultPalette.SurfaceElevated,
            modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(50)),
          )
        }
      }

      // 1. Secret Calculation Trigger Card
      SettingsSectionCard(title = "Secret Calculation Trigger") {
        Text(
          text = "Current trigger: ${uiState.triggerConfig.formattedPreview()} (only this operator opens Vault)",
          color = VaultPalette.TextSecondary,
          fontSize = 12.sp,
        )
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          OutlinedTextField(
            value = trigFirst,
            onValueChange = { trigFirst = it.take(10) },
            label = { Text("Number A") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            colors = vaultTextFieldColors(),
            modifier = Modifier.weight(1f).testTag("trigger_first_input"),
          )
          OutlinedTextField(
            value = trigSecond,
            onValueChange = { trigSecond = it.take(10) },
            label = { Text("Number B") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            colors = vaultTextFieldColors(),
            modifier = Modifier.weight(1f).testTag("trigger_second_input"),
          )
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          CalcOperator.entries.forEach { op ->
            val selected = trigOp == op
            Box(
              modifier =
                Modifier
                  .weight(1f)
                  .height(44.dp)
                  .clip(RoundedCornerShape(10.dp))
                  .background(if (selected) VaultPalette.Accent else VaultPalette.SurfaceElevated)
                  .border(
                    1.dp,
                    if (selected) VaultPalette.Accent else VaultPalette.Border,
                    RoundedCornerShape(10.dp),
                  )
                  .clickable(role = Role.RadioButton) { trigOp = op },
              contentAlignment = Alignment.Center,
            ) {
              Text(
                text = op.symbol,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = if (selected) VaultPalette.Background else VaultPalette.TextPrimary,
              )
            }
          }
        }

        Button(
          onClick = { onUpdateTrigger(trigFirst, trigOp, trigSecond) },
          colors = ButtonDefaults.buttonColors(containerColor = VaultPalette.Accent),
          modifier = Modifier.fillMaxWidth().testTag("save_trigger_button"),
        ) {
          Text("Save Secret Trigger", color = VaultPalette.Background, fontWeight = FontWeight.SemiBold)
        }
      }

      // 2. Require Password After Trigger Toggle
      SettingsSectionCard(title = "Access Protection") {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
              text = "Require password after trigger",
              color = VaultPalette.TextPrimary,
              fontSize = 14.sp,
              fontWeight = FontWeight.Medium,
            )
            Text(
              text =
                if (uiState.requirePassword) {
                  "Recommended: shows a plain numeric keypad before unlocking."
                } else {
                  "Warning: less secure. The secret equation opens Vault directly."
                },
              color = if (uiState.requirePassword) VaultPalette.TextSecondary else VaultPalette.Warning,
              fontSize = 12.sp,
            )
          }
          Switch(
            checked = uiState.requirePassword,
            onCheckedChange = { checked ->
              if (!checked) {
                showDisablePasswordWarning = true
              } else {
                onSetRequirePassword(true)
              }
            },
            colors =
              SwitchDefaults.colors(
                checkedThumbColor = VaultPalette.Background,
                checkedTrackColor = VaultPalette.Accent,
              ),
            modifier = Modifier.testTag("require_password_switch"),
          )
        }

        HorizontalDivider(color = VaultPalette.Border.copy(alpha = 0.6f))

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
              text = "Fingerprint / Biometric unlock",
              color = VaultPalette.TextPrimary,
              fontSize = 14.sp,
              fontWeight = FontWeight.Medium,
            )
            val bioSubtitle =
              when {
                !uiState.requirePassword -> "Enable passcode protection above to use biometric unlock."
                uiState.biometricAvailability == BiometricAvailability.NOT_ENROLLED ->
                  "Enroll a fingerprint or strong biometric in Android Settings first."
                uiState.biometricAvailability == BiometricAvailability.UNAVAILABLE ->
                  "Strong biometric hardware is unavailable on this device."
                uiState.biometricEnabled ->
                  "Enabled: hardware-backed biometric unlock after the secret trigger."
                else ->
                  "Optional: unlock quickly with your fingerprint alongside your numeric passcode."
              }
            Text(
              text = bioSubtitle,
              color = VaultPalette.TextSecondary,
              fontSize = 12.sp,
            )
          }
          Switch(
            checked = uiState.biometricEnabled,
            enabled =
              uiState.requirePassword &&
                (uiState.biometricEnabled || uiState.biometricAvailability == BiometricAvailability.AVAILABLE),
            onCheckedChange = { checked -> onToggleBiometric(checked) },
            colors =
              SwitchDefaults.colors(
                checkedThumbColor = VaultPalette.Background,
                checkedTrackColor = VaultPalette.Accent,
              ),
            modifier = Modifier.testTag("biometric_unlock_switch"),
          )
        }
      }

      // 3. Change Password Card
      SettingsSectionCard(title = "Change Passcode") {
        Text(
          text = "Numeric only, minimum 3 digits (6+ digits recommended). Existing files stay readable immediately.",
          color = VaultPalette.TextSecondary,
          fontSize = 12.sp,
        )
        OutlinedTextField(
          value = currentPwd,
          onValueChange = { if (it.all(Char::isDigit)) currentPwd = it.take(16) },
          label = { Text("Current passcode") },
          singleLine = true,
          visualTransformation = PasswordVisualTransformation(),
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
          colors = vaultTextFieldColors(),
          modifier = Modifier.fillMaxWidth().testTag("current_password_input"),
        )
        OutlinedTextField(
          value = newPwd,
          onValueChange = { if (it.all(Char::isDigit)) newPwd = it.take(16) },
          label = { Text("New passcode") },
          singleLine = true,
          visualTransformation = PasswordVisualTransformation(),
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
          colors = vaultTextFieldColors(),
          modifier = Modifier.fillMaxWidth().testTag("new_password_input"),
        )
        if (newPwd.isNotEmpty()) {
          val strengthText =
            when {
              newPwd.length < 3 -> "Too short (min 3 digits)"
              newPwd.length < 6 -> "Fair — 6+ digits recommended"
              else -> "Strong numeric passcode"
            }
          val strengthColor =
            when {
              newPwd.length < 3 -> VaultPalette.Danger
              newPwd.length < 6 -> VaultPalette.Warning
              else -> VaultPalette.Accent
            }
          Text(strengthText, color = strengthColor, fontSize = 12.sp)
        }
        OutlinedTextField(
          value = confirmPwd,
          onValueChange = { if (it.all(Char::isDigit)) confirmPwd = it.take(16) },
          label = { Text("Confirm new passcode") },
          singleLine = true,
          visualTransformation = PasswordVisualTransformation(),
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
          colors = vaultTextFieldColors(),
          modifier = Modifier.fillMaxWidth().testTag("confirm_password_input"),
        )
        Button(
          onClick = {
            onChangePassword(currentPwd, newPwd, confirmPwd)
            currentPwd = ""
            newPwd = ""
            confirmPwd = ""
          },
          colors = ButtonDefaults.buttonColors(containerColor = VaultPalette.Accent),
          modifier = Modifier.fillMaxWidth().testTag("change_password_button"),
        ) {
          Text("Update Passcode", color = VaultPalette.Background, fontWeight = FontWeight.SemiBold)
        }
      }

      // 4. Optional One-Time Recovery Key
      SettingsSectionCard(title = "Recovery Key") {
        Text(
          text =
            if (uiState.hasRecoveryKey) {
              "A recovery key is configured. Generating a new one replaces the previous key."
            } else {
              "No recovery key yet. Without one, a forgotten passcode means permanent data loss."
            },
          color = if (uiState.hasRecoveryKey) VaultPalette.TextSecondary else VaultPalette.Warning,
          fontSize = 12.sp,
        )
        OutlinedButton(
          onClick = onGenerateRecoveryKey,
          modifier = Modifier.fillMaxWidth().testTag("generate_recovery_key_button"),
        ) {
          Icon(VaultIcons.Key, contentDescription = null, tint = VaultPalette.Secondary, modifier = Modifier.size(18.dp))
          Spacer(modifier = Modifier.size(8.dp))
          Text(
            text = if (uiState.hasRecoveryKey) "Regenerate Recovery Key" else "Generate Recovery Key",
            color = VaultPalette.Secondary,
          )
        }
      }

      // 5. Auto-Lock Inactivity Timeout
      SettingsSectionCard(title = "Auto-Lock Timer") {
        Text(
          text = "Vault always locks immediately when switching apps or tapping Lock. Optional inactivity timer:",
          color = VaultPalette.TextSecondary,
          fontSize = 12.sp,
        )
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          VaultAutoLockTimeout.entries.forEach { timeout ->
            val selected = uiState.autoLockTimeout == timeout
            Box(
              modifier =
                Modifier
                  .clip(RoundedCornerShape(8.dp))
                  .background(if (selected) VaultPalette.Accent else VaultPalette.SurfaceElevated)
                  .border(
                    1.dp,
                    if (selected) VaultPalette.Accent else VaultPalette.Border,
                    RoundedCornerShape(8.dp),
                  )
                  .clickable(role = Role.RadioButton) { onUpdateAutoLock(timeout) }
                  .padding(horizontal = 12.dp, vertical = 8.dp),
            ) {
              Text(
                text = timeout.label,
                fontSize = 12.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                color = if (selected) VaultPalette.Background else VaultPalette.TextPrimary,
              )
            }
          }
        }
      }

      // 5b. Instant Panic Lock (Flip / Shake)
      SettingsSectionCard(title = "Instant Motion Lock") {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
              text = "Flip face-down to lock",
              color = VaultPalette.TextPrimary,
              fontSize = 14.sp,
              fontWeight = FontWeight.Medium,
            )
            Text(
              text = "Turning the phone face-down immediately locks Vault back to the calculator.",
              color = VaultPalette.TextSecondary,
              fontSize = 12.sp,
            )
          }
          Switch(
            checked = uiState.flipToLockEnabled,
            onCheckedChange = onToggleFlipToLock,
            colors =
              SwitchDefaults.colors(
                checkedThumbColor = VaultPalette.Background,
                checkedTrackColor = VaultPalette.Accent,
              ),
            modifier = Modifier.testTag("flip_to_lock_switch"),
          )
        }

        HorizontalDivider(color = VaultPalette.Border.copy(alpha = 0.6f))

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
              text = "Shake phone to lock",
              color = VaultPalette.TextPrimary,
              fontSize = 14.sp,
              fontWeight = FontWeight.Medium,
            )
            Text(
              text = "A quick firm shake immediately locks Vault and wipes keys from memory.",
              color = VaultPalette.TextSecondary,
              fontSize = 12.sp,
            )
          }
          Switch(
            checked = uiState.shakeToLockEnabled,
            onCheckedChange = onToggleShakeToLock,
            colors =
              SwitchDefaults.colors(
                checkedThumbColor = VaultPalette.Background,
                checkedTrackColor = VaultPalette.Accent,
              ),
            modifier = Modifier.testTag("shake_to_lock_switch"),
          )
        }
      }

      // 6. Storage & Encrypted Backup Export / Import
      SettingsSectionCard(title = "Storage & Encrypted Backup") {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
          Text("Vault encrypted data", color = VaultPalette.TextSecondary, fontSize = 13.sp)
          Text(
            formatByteSize(uiState.storageInfo.vaultUsedBytes),
            color = VaultPalette.TextPrimary,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
          )
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
          Text("Device free space", color = VaultPalette.TextSecondary, fontSize = 13.sp)
          Text(
            formatByteSize(uiState.storageInfo.deviceAvailableBytes),
            color = VaultPalette.TextPrimary,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
          )
        }
        Text(
          text = "Backups are encrypted with AES-256-GCM using a backup password you choose.",
          color = VaultPalette.TextMuted,
          fontSize = 12.sp,
        )
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          Button(
            onClick = { pendingBackupMode = "EXPORT" },
            colors = ButtonDefaults.buttonColors(containerColor = VaultPalette.SurfaceHighlight),
            modifier = Modifier.weight(1f).testTag("export_backup_button"),
          ) {
            Text("Export Backup", color = VaultPalette.TextPrimary, fontSize = 13.sp)
          }
          Button(
            onClick = { pendingBackupMode = "IMPORT" },
            colors = ButtonDefaults.buttonColors(containerColor = VaultPalette.SurfaceHighlight),
            modifier = Modifier.weight(1f).testTag("import_backup_button"),
          ) {
            Text("Import Backup", color = VaultPalette.Secondary, fontSize = 13.sp)
          }
        }
      }

      Spacer(modifier = Modifier.height(24.dp))
    }
  }

  // Warning when disabling password requirement
  if (showDisablePasswordWarning) {
    AlertDialog(
      onDismissRequest = { showDisablePasswordWarning = false },
      containerColor = VaultPalette.Surface,
      titleContentColor = VaultPalette.TextPrimary,
      textContentColor = VaultPalette.TextSecondary,
      icon = { Icon(Icons.Default.Warning, contentDescription = null, tint = VaultPalette.Warning) },
      title = { Text("Disable Passcode Screen?", fontWeight = FontWeight.SemiBold) },
      text = {
        Text(
          "This is less secure: entering ${uiState.triggerConfig.formattedPreview()} will open your Vault immediately without asking for a passcode.",
          fontSize = 14.sp,
        )
      },
      confirmButton = {
        Button(
          onClick = {
            showDisablePasswordWarning = false
            onSetRequirePassword(false)
          },
          colors = ButtonDefaults.buttonColors(containerColor = VaultPalette.Warning),
        ) {
          Text("Disable Passcode", color = VaultPalette.Background, fontWeight = FontWeight.SemiBold)
        }
      },
      dismissButton = {
        TextButton(onClick = { showDisablePasswordWarning = false }) {
          Text("Keep Protected", color = VaultPalette.TextSecondary)
        }
      },
    )
  }

  // One-time Recovery Key Display Dialog
  uiState.oneTimeRecoveryKey?.let { keyStr ->
    var copied by remember(keyStr) { mutableStateOf(false) }
    AlertDialog(
      onDismissRequest = onDismissRecoveryKey,
      containerColor = VaultPalette.Surface,
      titleContentColor = VaultPalette.TextPrimary,
      textContentColor = VaultPalette.TextSecondary,
      title = { Text("Save Your Recovery Key", fontWeight = FontWeight.Bold) },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
          Text(
            "This key is shown ONCE. Store it somewhere safe offline. Without it, a forgotten passcode means permanent data loss.",
            color = VaultPalette.Warning,
            fontSize = 13.sp,
          )
          Box(
            modifier =
              Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(VaultPalette.Background)
                .border(1.dp, VaultPalette.Accent, RoundedCornerShape(10.dp))
                .padding(14.dp),
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text = keyStr,
              fontFamily = FontFamily.Monospace,
              fontSize = 15.sp,
              fontWeight = FontWeight.Bold,
              color = VaultPalette.Accent,
              modifier = Modifier.testTag("one_time_recovery_key_text"),
            )
          }
          OutlinedButton(
            onClick = {
              clipboard.setText(AnnotatedString(keyStr))
              copied = true
            },
            modifier = Modifier.fillMaxWidth(),
          ) {
            Text(if (copied) "Copied to Clipboard" else "Copy Recovery Key", color = VaultPalette.Secondary)
          }
        }
      },
      confirmButton = {
        Button(
          onClick = onDismissRecoveryKey,
          colors = ButtonDefaults.buttonColors(containerColor = VaultPalette.Accent),
        ) {
          Text("I Saved It", color = VaultPalette.Background, fontWeight = FontWeight.SemiBold)
        }
      },
    )
  }

  // Backup password prompt before launching SAF picker
  pendingBackupMode?.let { mode ->
    var pwd by remember(mode) { mutableStateOf("") }
    AlertDialog(
      onDismissRequest = { pendingBackupMode = null },
      containerColor = VaultPalette.Surface,
      titleContentColor = VaultPalette.TextPrimary,
      textContentColor = VaultPalette.TextSecondary,
      title = {
        Text(
          if (mode == "EXPORT") "Encrypt Backup Archive" else "Decrypt Backup Archive",
          fontWeight = FontWeight.SemiBold,
        )
      },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text(
            if (mode == "EXPORT") {
              "Choose a password (min 3 characters) to encrypt your .rvault backup file."
            } else {
              "Enter the password used when this .rvault backup was exported."
            },
            fontSize = 13.sp,
          )
          OutlinedTextField(
            value = pwd,
            onValueChange = { pwd = it.take(64) },
            label = { Text("Backup password") },
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            colors = vaultTextFieldColors(),
          )
        }
      },
      confirmButton = {
        Button(
          enabled = pwd.length >= 3,
          onClick = {
            pendingBackupPassword = pwd
            pendingBackupMode = null
            if (mode == "EXPORT") {
              exportBackupLauncher.launch("vault_backup_${System.currentTimeMillis()}.rvault")
            } else {
              importBackupLauncher.launch(arrayOf("*/*"))
            }
          },
          colors = ButtonDefaults.buttonColors(containerColor = VaultPalette.Accent),
        ) {
          Text("Continue", color = VaultPalette.Background, fontWeight = FontWeight.SemiBold)
        }
      },
      dismissButton = {
        TextButton(onClick = { pendingBackupMode = null }) {
          Text("Cancel", color = VaultPalette.TextSecondary)
        }
      },
    )
  }
}

@Composable
private fun SettingsSectionCard(
  title: String,
  content: @Composable () -> Unit,
) {
  Column(
    modifier =
      Modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(16.dp))
        .background(VaultPalette.Surface)
        .border(1.dp, VaultPalette.Border, RoundedCornerShape(16.dp))
        .padding(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    Text(
      text = title,
      color = VaultPalette.TextPrimary,
      fontSize = 15.sp,
      fontWeight = FontWeight.SemiBold,
    )
    content()
  }
}
