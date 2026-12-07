package com.example

import com.example.calculator.CalcKey
import com.example.calculator.CalcOperator
import com.example.calculator.CalculatorState
import com.example.calculator.RetroCalculatorEngine
import com.example.ui.theme.RetroDisplayTheme
import com.example.vault.MotionLockEvaluator
import com.example.vault.MotionLockReason
import com.example.vault.VaultCrypto
import com.example.vault.VaultTriggerConfig
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class VaultSecurityAndTriggerTest {
  private fun runSequence(vararg keys: CalcKey): CalculatorState {
    var state = CalculatorState()
    for (key in keys) {
      state = RetroCalculatorEngine.pressKey(state, key).state
    }
    return state
  }

  @Test
  fun defaultTriggerMatchesOnlyExactAddOperatorAndOtherOperatorsCalculateNormally() {
    val trigger = VaultTriggerConfig() // default: 25 + 357 =

    // 25 + 357 (before =) matches trigger
    val pendingAdd =
      runSequence(
        CalcKey.TWO,
        CalcKey.FIVE,
        CalcKey.ADD,
        CalcKey.THREE,
        CalcKey.FIVE,
        CalcKey.SEVEN,
      )
    assertTrue(trigger.matches(pendingAdd))

    // Same numbers with -, x, / MUST NOT match trigger and MUST calculate normally
    val pendingSub =
      runSequence(
        CalcKey.TWO,
        CalcKey.FIVE,
        CalcKey.SUBTRACT,
        CalcKey.THREE,
        CalcKey.FIVE,
        CalcKey.SEVEN,
      )
    assertFalse(trigger.matches(pendingSub))
    val subResult = RetroCalculatorEngine.pressKey(pendingSub, CalcKey.EQUALS).state
    assertEquals("-332", subResult.formattedDisplay)

    val pendingMul =
      runSequence(
        CalcKey.TWO,
        CalcKey.FIVE,
        CalcKey.MULTIPLY,
        CalcKey.THREE,
        CalcKey.FIVE,
        CalcKey.SEVEN,
      )
    assertFalse(trigger.matches(pendingMul))
    val mulResult = RetroCalculatorEngine.pressKey(pendingMul, CalcKey.EQUALS).state
    assertEquals("8,925", mulResult.formattedDisplay)

    val pendingDiv =
      runSequence(
        CalcKey.TWO,
        CalcKey.FIVE,
        CalcKey.DIVIDE,
        CalcKey.THREE,
        CalcKey.FIVE,
        CalcKey.SEVEN,
      )
    assertFalse(trigger.matches(pendingDiv))
  }

  @Test
  fun customTriggerMatchesUpdatedEquationAndOldDefaultCalculatesNormally() {
    val customTrigger = VaultTriggerConfig("12", CalcOperator.MULTIPLY, "34")

    val oldDefault =
      runSequence(
        CalcKey.TWO,
        CalcKey.FIVE,
        CalcKey.ADD,
        CalcKey.THREE,
        CalcKey.FIVE,
        CalcKey.SEVEN,
      )
    assertFalse(customTrigger.matches(oldDefault))
    assertEquals("382", RetroCalculatorEngine.pressKey(oldDefault, CalcKey.EQUALS).state.formattedDisplay)

    val newPending =
      runSequence(
        CalcKey.ONE,
        CalcKey.TWO,
        CalcKey.MULTIPLY,
        CalcKey.THREE,
        CalcKey.FOUR,
      )
    assertTrue(customTrigger.matches(newPending))
  }

  @Test
  fun passwordChangeRewrapsMasterKeyAndKeepsExistingFilesReadable() {
    val originalFileBytes = "Top secret AES-256-GCM payload 12345".toByteArray(Charsets.UTF_8)
    val masterKey = VaultCrypto.generateMasterKey()

    // Encrypt file with random 256-bit master key
    val encryptedFile = VaultCrypto.encryptAesGcm(masterKey, originalFileBytes)

    // Initial wrap with default passcode 007
    val salt1 = VaultCrypto.randomBytes(VaultCrypto.SALT_BYTES)
    val kek1 = VaultCrypto.deriveKey("007", salt1, 20_000)
    val wrapped1 = VaultCrypto.encryptAesGcm(kek1, masterKey)

    // Unlock with 007
    val unwrapped1 = VaultCrypto.decryptAesGcm(kek1, wrapped1)
    assertArrayEquals(masterKey, unwrapped1)

    // Change password to 987654 -> only re-wrap master key with fresh salt
    val salt2 = VaultCrypto.randomBytes(VaultCrypto.SALT_BYTES)
    val kek2 = VaultCrypto.deriveKey("987654", salt2, 20_000)
    val wrapped2 = VaultCrypto.encryptAesGcm(kek2, unwrapped1)

    // Wrong password cannot unwrap new wrapped master key
    val wrongKek = VaultCrypto.deriveKey("007", salt2, 20_000)
    val wrongFailed = runCatching { VaultCrypto.decryptAesGcm(wrongKek, wrapped2) }.isFailure
    assertTrue(wrongFailed)

    // New password unwraps identical master key and decrypts original file untouched
    val unwrapped2 = VaultCrypto.decryptAesGcm(kek2, wrapped2)
    val decryptedFile = VaultCrypto.decryptAesGcm(unwrapped2, encryptedFile)
    assertArrayEquals(originalFileBytes, decryptedFile)
  }

  @Test
  fun recoveryKeyUnwrapsMasterKeyIndependently() {
    val masterKey = VaultCrypto.generateMasterKey()
    val recoveryKey = VaultCrypto.generateRecoveryKey()
    val normalized = VaultCrypto.normalizeRecoveryKey(recoveryKey)
    assertEquals(24, normalized.length)

    val recSalt = VaultCrypto.randomBytes(VaultCrypto.SALT_BYTES)
    val recKek = VaultCrypto.deriveKey(normalized, recSalt, 20_000)
    val wrapped = VaultCrypto.encryptAesGcm(recKek, masterKey)

    val recovered = VaultCrypto.decryptAesGcm(recKek, wrapped)
    assertArrayEquals(masterKey, recovered)
  }

  @Test
  fun motionLockDetectsFaceDownFlipOnlyAfterFaceUpAndHold() {
    val evaluator = MotionLockEvaluator(flipEnabled = true, shakeEnabled = false)

    // Starting already face-down must NOT falsely trigger
    assertNull(evaluator.onSample(0f, 0f, -9.8f, 1000L))
    assertNull(evaluator.onSample(0f, 0f, -9.8f, 1500L))

    // Phone held face-up, then flipped face-down and held for >= 280ms
    assertNull(evaluator.onSample(0f, 0f, 9.5f, 2000L))
    assertNull(evaluator.onSample(0f, 0f, -8.5f, 2100L))
    assertNull(evaluator.onSample(0f, 0f, -8.8f, 2300L))
    assertEquals(
      MotionLockReason.FLIP_FACE_DOWN,
      evaluator.onSample(0f, 0f, -9.1f, 2400L),
    )
  }

  @Test
  fun motionLockDetectsShakeWithTwoBriskPeaks() {
    val evaluator = MotionLockEvaluator(flipEnabled = false, shakeEnabled = true)

    // Normal gravity does not trigger
    assertNull(evaluator.onSample(0f, 0f, 9.8f, 1000L))
    // First ~2.5g peak
    assertNull(evaluator.onSample(25f, 0f, 0f, 1200L))
    // Second ~2.5g peak within 650ms window after >= 120ms debounce triggers lock
    assertEquals(
      MotionLockReason.SHAKE,
      evaluator.onSample(-25f, 0f, 0f, 1400L),
    )
  }

  @Test
  fun displayThemeCyclesAllFourThemesAndRestoresById() {
    assertEquals(RetroDisplayTheme.AMBER_CRT, RetroDisplayTheme.VFD_GREEN.next())
    assertEquals(RetroDisplayTheme.CYAN_VFD, RetroDisplayTheme.AMBER_CRT.next())
    assertEquals(RetroDisplayTheme.RETRO_LCD, RetroDisplayTheme.CYAN_VFD.next())
    assertEquals(RetroDisplayTheme.VFD_GREEN, RetroDisplayTheme.RETRO_LCD.next())

    RetroDisplayTheme.entries.forEach { theme ->
      assertEquals(theme, RetroDisplayTheme.fromId(theme.id))
    }
    assertEquals(RetroDisplayTheme.VFD_GREEN, RetroDisplayTheme.fromId(999))
  }
}
