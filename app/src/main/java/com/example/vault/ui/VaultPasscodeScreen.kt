package com.example.vault.ui

import android.view.HapticFeedbackConstants
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.Rasio80Theme
import com.example.ui.theme.performRetroHaptic

/**
 * Plain, minimal numeric keypad screen shown after the secret calculation trigger.
 * Intentionally avoids any "vault" wording for stealth privacy.
 */
@Composable
fun VaultPasscodeScreen(
  isVerifying: Boolean,
  hasRecoveryKey: Boolean,
  biometricEnabled: Boolean,
  errorMessage: String?,
  onSubmit: (String) -> Unit,
  onBiometricUnlock: () -> Unit,
  onRecover: (recoveryKey: String, newPwd: String, confirmPwd: String) -> Unit,
  onCancel: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var digits by remember { mutableStateOf("") }
  var showRecoveryDialog by remember { mutableStateOf(false) }
  val hapticsEnabled = Rasio80Theme.hapticsEnabled
  val view = LocalView.current

  LaunchedEffect(biometricEnabled) {
    if (biometricEnabled && !isVerifying) {
      onBiometricUnlock()
    }
  }

  Box(
    modifier =
      modifier
        .fillMaxSize()
        .background(VaultPalette.Background)
        .windowInsetsPadding(WindowInsets.safeDrawing)
        .padding(20.dp)
        .testTag("vault_passcode_screen"),
    contentAlignment = Alignment.Center,
  ) {
    // Discreet top bar: close (back to calculator) + optional biometric & key icons
    Row(
      modifier = Modifier.fillMaxWidth().align(Alignment.TopCenter),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      IconButton(
        onClick = onCancel,
        modifier = Modifier.testTag("passcode_cancel_button"),
      ) {
        Icon(
          imageVector = Icons.Default.Close,
          contentDescription = "Close",
          tint = VaultPalette.TextSecondary,
        )
      }
      Row(verticalAlignment = Alignment.CenterVertically) {
        if (biometricEnabled) {
          IconButton(
            onClick = {
              view.performRetroHaptic(hapticsEnabled, HapticFeedbackConstants.KEYBOARD_TAP)
              onBiometricUnlock()
            },
            modifier = Modifier.testTag("passcode_biometric_button"),
          ) {
            Icon(
              imageVector = VaultIcons.Fingerprint,
              contentDescription = "Verify with biometric",
              tint = VaultPalette.Accent,
            )
          }
        }
        if (hasRecoveryKey) {
          IconButton(
            onClick = { showRecoveryDialog = true },
            modifier = Modifier.testTag("passcode_recovery_button"),
          ) {
            Icon(
              imageVector = VaultIcons.Key,
              contentDescription = "Recovery access",
              tint = VaultPalette.TextMuted,
            )
          }
        }
      }
    }

    Column(
      modifier = Modifier.widthIn(max = 340.dp).fillMaxWidth(),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(24.dp),
    ) {
      Text(
        text = "Enter Code",
        fontSize = 20.sp,
        fontWeight = FontWeight.SemiBold,
        color = VaultPalette.TextPrimary,
        letterSpacing = 0.5.sp,
      )

      // Neutral dot indicator row
      Box(
        modifier =
          Modifier
            .fillMaxWidth()
            .height(52.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(VaultPalette.Surface)
            .border(1.dp, VaultPalette.Border, RoundedCornerShape(14.dp))
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center,
      ) {
        if (isVerifying) {
          CircularProgressIndicator(
            modifier = Modifier.size(22.dp),
            strokeWidth = 2.5.dp,
            color = VaultPalette.Accent,
          )
        } else if (digits.isEmpty()) {
          Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            repeat(6) {
              Box(
                modifier =
                  Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .border(1.5.dp, VaultPalette.Border, CircleShape),
              )
            }
          }
        } else {
          Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            repeat(digits.length.coerceAtMost(12)) {
              Box(
                modifier =
                  Modifier
                    .size(11.dp)
                    .clip(CircleShape)
                    .background(VaultPalette.TextPrimary),
              )
            }
          }
        }
      }

      if (!errorMessage.isNullOrBlank()) {
        Text(
          text = errorMessage,
          fontSize = 13.sp,
          color = VaultPalette.Danger,
        )
      }

      // Plain 3x4 Numeric Keypad
      val rows =
        listOf(
          listOf("1", "2", "3"),
          listOf("4", "5", "6"),
          listOf("7", "8", "9"),
        )
      Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        rows.forEach { row ->
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterHorizontally),
          ) {
            row.forEach { num ->
              NumericKeyCircle(
                label = num,
                enabled = !isVerifying && digits.length < 16,
                tag = "passcode_key_$num",
                onClick = {
                  view.performRetroHaptic(hapticsEnabled, HapticFeedbackConstants.KEYBOARD_TAP)
                  digits += num
                },
              )
            }
          }
        }

        // Bottom row: Backspace, 0, Submit
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterHorizontally),
        ) {
          Box(
            modifier =
              Modifier
                .size(72.dp)
                .clip(CircleShape)
                .background(VaultPalette.Surface)
                .border(1.dp, VaultPalette.Border, CircleShape)
                .testTag("passcode_key_backspace")
                .clickable(
                  enabled = !isVerifying && digits.isNotEmpty(),
                  role = Role.Button,
                  onClick = {
                    view.performRetroHaptic(hapticsEnabled, HapticFeedbackConstants.KEYBOARD_TAP)
                    digits = digits.dropLast(1)
                  },
                ),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = VaultIcons.Backspace,
              contentDescription = "Delete digit",
              tint = if (digits.isNotEmpty()) VaultPalette.TextPrimary else VaultPalette.TextMuted,
            )
          }

          NumericKeyCircle(
            label = "0",
            enabled = !isVerifying && digits.length < 16,
            tag = "passcode_key_0",
            onClick = {
              view.performRetroHaptic(hapticsEnabled, HapticFeedbackConstants.KEYBOARD_TAP)
              digits += "0"
            },
          )

          Box(
            modifier =
              Modifier
                .size(72.dp)
                .clip(CircleShape)
                .background(
                  if (digits.length >= 3 && !isVerifying) VaultPalette.Accent else VaultPalette.Surface
                )
                .border(
                  1.dp,
                  if (digits.length >= 3) VaultPalette.Accent else VaultPalette.Border,
                  CircleShape,
                )
                .testTag("passcode_key_submit")
                .clickable(
                  enabled = digits.length >= 3 && !isVerifying,
                  role = Role.Button,
                  onClick = {
                    view.performRetroHaptic(hapticsEnabled, HapticFeedbackConstants.KEYBOARD_TAP)
                    val entered = digits
                    digits = ""
                    onSubmit(entered)
                  },
                ),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = Icons.Default.Check,
              contentDescription = "Confirm code",
              tint =
                if (digits.length >= 3 && !isVerifying) {
                  VaultPalette.Background
                } else {
                  VaultPalette.TextMuted
                },
            )
          }
        }
      }
    }
  }

  if (showRecoveryDialog) {
    var recoveryKeyInput by remember { mutableStateOf("") }
    var newPwd by remember { mutableStateOf("") }
    var confirmPwd by remember { mutableStateOf("") }

    AlertDialog(
      onDismissRequest = { showRecoveryDialog = false },
      containerColor = VaultPalette.Surface,
      titleContentColor = VaultPalette.TextPrimary,
      textContentColor = VaultPalette.TextSecondary,
      title = { Text("Access Reset", fontWeight = FontWeight.SemiBold) },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text(
            "Enter your 24-character recovery key and choose a new numeric passcode (min 3 digits).",
            fontSize = 13.sp,
          )
          OutlinedTextField(
            value = recoveryKeyInput,
            onValueChange = { recoveryKeyInput = it },
            label = { Text("Recovery Key") },
            singleLine = true,
            colors = vaultTextFieldColors(),
          )
          OutlinedTextField(
            value = newPwd,
            onValueChange = { if (it.all(Char::isDigit)) newPwd = it.take(16) },
            label = { Text("New Passcode") },
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
            colors = vaultTextFieldColors(),
          )
          OutlinedTextField(
            value = confirmPwd,
            onValueChange = { if (it.all(Char::isDigit)) confirmPwd = it.take(16) },
            label = { Text("Confirm Passcode") },
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
            colors = vaultTextFieldColors(),
          )
        }
      },
      confirmButton = {
        Button(
          onClick = {
            showRecoveryDialog = false
            onRecover(recoveryKeyInput, newPwd, confirmPwd)
          },
          colors = ButtonDefaults.buttonColors(containerColor = VaultPalette.Accent),
        ) {
          Text("Reset", color = VaultPalette.Background, fontWeight = FontWeight.SemiBold)
        }
      },
      dismissButton = {
        TextButton(onClick = { showRecoveryDialog = false }) {
          Text("Cancel", color = VaultPalette.TextSecondary)
        }
      },
    )
  }
}

@Composable
private fun NumericKeyCircle(
  label: String,
  enabled: Boolean,
  tag: String,
  onClick: () -> Unit,
) {
  Box(
    modifier =
      Modifier
        .size(72.dp)
        .clip(CircleShape)
        .background(VaultPalette.SurfaceElevated)
        .border(1.dp, VaultPalette.Border, CircleShape)
        .testTag(tag)
        .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
    contentAlignment = Alignment.Center,
  ) {
    Text(
      text = label,
      fontSize = 26.sp,
      fontWeight = FontWeight.Medium,
      color = VaultPalette.TextPrimary,
    )
  }
}

@Composable
internal fun vaultTextFieldColors() =
  OutlinedTextFieldDefaults.colors(
    focusedTextColor = VaultPalette.TextPrimary,
    unfocusedTextColor = VaultPalette.TextPrimary,
    focusedBorderColor = VaultPalette.Accent,
    unfocusedBorderColor = VaultPalette.Border,
    focusedLabelColor = VaultPalette.Accent,
    unfocusedLabelColor = VaultPalette.TextSecondary,
    cursorColor = VaultPalette.Accent,
  )
