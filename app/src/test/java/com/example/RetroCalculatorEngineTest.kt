package com.example

import com.example.calculator.CalcKey
import com.example.calculator.CalculatorState
import com.example.calculator.RetroCalculatorEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RetroCalculatorEngineTest {
  private fun runSequence(vararg keys: CalcKey): CalculatorState {
    var state = CalculatorState()
    for (key in keys) {
      state = RetroCalculatorEngine.pressKey(state, key).state
    }
    return state
  }

  @Test
  fun basicArithmeticAndFloatingPointRounding() {
    // 0.1 + 0.2 should equal 0.3 cleanly
    val state =
      runSequence(
        CalcKey.ZERO,
        CalcKey.DECIMAL,
        CalcKey.ONE,
        CalcKey.ADD,
        CalcKey.ZERO,
        CalcKey.DECIMAL,
        CalcKey.TWO,
        CalcKey.EQUALS,
      )
    assertEquals("0.3", state.formattedDisplay)
  }

  @Test
  fun chainedOperationsAndHistoryDisplay() {
    val mid = runSequence(CalcKey.SEVEN, CalcKey.ADD, CalcKey.THREE, CalcKey.MULTIPLY)
    assertEquals("10", mid.formattedDisplay)
    assertEquals("10 ×", mid.historyText)

    val end = RetroCalculatorEngine.pressKey(mid, CalcKey.FOUR).state
    val result = RetroCalculatorEngine.pressKey(end, CalcKey.EQUALS).state
    assertEquals("40", result.formattedDisplay)
    assertEquals("", result.historyText)
  }

  @Test
  fun classic80sPercentWithPendingAddition() {
    // 200 + 10% = 220
    val afterPercent =
      runSequence(
        CalcKey.TWO,
        CalcKey.ZERO,
        CalcKey.ZERO,
        CalcKey.ADD,
        CalcKey.ONE,
        CalcKey.ZERO,
        CalcKey.PERCENT,
      )
    assertEquals("20", afterPercent.formattedDisplay)

    val finalState = RetroCalculatorEngine.pressKey(afterPercent, CalcKey.EQUALS).state
    assertEquals("220", finalState.formattedDisplay)
  }

  @Test
  fun divideByZeroShowsErrorAndRecoversOnDigitPress() {
    val errState = runSequence(CalcKey.NINE, CalcKey.DIVIDE, CalcKey.ZERO, CalcKey.EQUALS)
    assertTrue(errState.hasError)
    assertEquals("DIV BY 0", errState.formattedDisplay)

    val recovered = RetroCalculatorEngine.pressKey(errState, CalcKey.FIVE).state
    assertFalse(recovered.hasError)
    assertEquals("5", recovered.formattedDisplay)
  }

  @Test
  fun preservesTrailingDecimalAndZerosWhileTyping() {
    val trailingDot = runSequence(CalcKey.ONE, CalcKey.TWO, CalcKey.THREE, CalcKey.FOUR, CalcKey.DECIMAL)
    assertEquals("1,234.", trailingDot.formattedDisplay)

    val trailingZeros =
      RetroCalculatorEngine.pressKey(
        RetroCalculatorEngine.pressKey(trailingDot, CalcKey.ZERO).state,
        CalcKey.ZERO,
      ).state
    assertEquals("1,234.00", trailingZeros.formattedDisplay)
  }

  @Test
  fun backspaceAndSignToggleWorkCorrectly() {
    val signed = runSequence(CalcKey.FOUR, CalcKey.TWO, CalcKey.SIGN)
    assertEquals("-42", signed.formattedDisplay)

    val afterDel = RetroCalculatorEngine.pressKey(signed, CalcKey.BACKSPACE).state
    assertEquals("-4", afterDel.formattedDisplay)

    val backToZero = RetroCalculatorEngine.pressKey(afterDel, CalcKey.BACKSPACE).state
    assertEquals("0", backToZero.formattedDisplay)
  }

  @Test
  fun lastCalculatedResultPersistsAcrossClearAndCanBeRecalled() {
    val result = runSequence(CalcKey.ONE, CalcKey.TWO, CalcKey.ADD, CalcKey.EIGHT, CalcKey.EQUALS)
    assertEquals("20", result.formattedDisplay)
    assertEquals("20", result.formattedLastResult)

    val cleared = RetroCalculatorEngine.pressKey(result, CalcKey.CLEAR).state
    assertEquals("0", cleared.formattedDisplay)
    assertEquals("20", cleared.formattedLastResult)

    val recalled = RetroCalculatorEngine.recallLastResult(cleared).state
    assertEquals("20", recalled.formattedDisplay)
  }

  @Test
  fun zeroDividedByZeroShowsCustomMessage() {
    val state = runSequence(CalcKey.ZERO, CalcKey.DIVIDE, CalcKey.ZERO, CalcKey.EQUALS)
    assertTrue(state.hasError)
    assertEquals("ARE YOU GAY?", state.formattedDisplay)
  }

  @Test
  fun rishiBirthdayCodesShowHappyBirthdayRishiAndOwnersDob() {
    val fullDob =
      runSequence(
        CalcKey.ZERO,
        CalcKey.SEVEN,
        CalcKey.ZERO,
        CalcKey.FOUR,
        CalcKey.TWO,
        CalcKey.ZERO,
        CalcKey.ZERO,
        CalcKey.ONE,
      )
    assertFalse(fullDob.hasError)
    assertEquals("HAPPY BIRTHDAY RISHI", fullDob.formattedDisplay)
    assertEquals("OWNER'S DOB", fullDob.historyText)

    val shortDob =
      runSequence(
        CalcKey.SEVEN,
        CalcKey.FOUR,
        CalcKey.TWO,
        CalcKey.ZERO,
        CalcKey.ZERO,
        CalcKey.ONE,
      )
    assertFalse(shortDob.hasError)
    assertEquals("HAPPY BIRTHDAY RISHI", shortDob.formattedDisplay)
    assertEquals("OWNER'S DOB", shortDob.historyText)

    // Typing a new digit recovers cleanly
    val recovered = RetroCalculatorEngine.pressKey(shortDob, CalcKey.FIVE).state
    assertEquals("5", recovered.formattedDisplay)
    assertEquals("", recovered.historyText)
  }

  @Test
  fun shreyaBirthdayCodeShowsHappyBirthdayShreya() {
    val shreyaDob =
      runSequence(
        CalcKey.TWO,
        CalcKey.SEVEN,
        CalcKey.ZERO,
        CalcKey.EIGHT,
        CalcKey.TWO,
        CalcKey.ZERO,
        CalcKey.ZERO,
        CalcKey.FIVE,
      )
    assertFalse(shreyaDob.hasError)
    assertEquals("HAPPY BIRTHDAY SHREYA", shreyaDob.formattedDisplay)
  }

  @Test
  fun twelveSevensImmediatelyShowsThalaForReasonMsd7() {
    val elevenSevens = runSequence(*Array(11) { CalcKey.SEVEN })
    assertFalse(elevenSevens.isCelebration)
    assertEquals("77,777,777,777", elevenSevens.formattedDisplay)

    val twelveSevens = RetroCalculatorEngine.pressKey(elevenSevens, CalcKey.SEVEN).state
    assertFalse(twelveSevens.hasError)
    assertTrue(twelveSevens.isCelebration)
    assertEquals("Thala For A Reason #MSD7#", twelveSevens.formattedDisplay)

    // Calculator stays usable immediately underneath the tribute
    val nextCalc =
      RetroCalculatorEngine.pressKey(
        RetroCalculatorEngine.pressKey(
          RetroCalculatorEngine.pressKey(
            RetroCalculatorEngine.pressKey(twelveSevens, CalcKey.TWO).state,
            CalcKey.ADD,
          ).state,
          CalcKey.FIVE,
        ).state,
        CalcKey.EQUALS,
      ).state
    assertEquals("7", nextCalc.formattedDisplay)

    // AC clears cleanly
    val cleared = RetroCalculatorEngine.pressKey(twelveSevens, CalcKey.CLEAR).state
    assertFalse(cleared.isCelebration)
    assertEquals("0", cleared.formattedDisplay)
  }
}
