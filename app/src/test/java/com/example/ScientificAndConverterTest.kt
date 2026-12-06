package com.example

import com.example.calculator.AngleMode
import com.example.calculator.CalcKey
import com.example.calculator.CalculatorState
import com.example.calculator.RetroCalculatorEngine
import com.example.converter.ConverterCategory
import com.example.converter.ConverterField
import com.example.converter.TipField
import com.example.converter.UnitCatalog
import com.example.converter.UnitConverterEngine
import com.example.converter.UnitConverterState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ScientificAndConverterTest {
  private fun runCalc(vararg keys: CalcKey): CalculatorState {
    var state = CalculatorState()
    for (key in keys) {
      state = RetroCalculatorEngine.pressKey(state, key).state
    }
    return state
  }

  @Test
  fun scientificTrigInDegAndRadAndParens() {
    // sin(30) in DEG = 0.5
    val sinDeg = runCalc(CalcKey.SIN, CalcKey.THREE, CalcKey.ZERO, CalcKey.PARENS, CalcKey.EQUALS)
    assertEquals("0.5", sinDeg.formattedDisplay)
    assertEquals(1, sinDeg.sessionHistory.size)
    assertEquals("sin(30)", sinDeg.sessionHistory.first().expression)

    // Switch to RAD and compute cos(π) = -1
    val cosRad =
      runCalc(
        CalcKey.ANGLE_MODE, // switches DEG -> RAD
        CalcKey.COS,
        CalcKey.PI,
        CalcKey.PARENS,
        CalcKey.EQUALS,
      )
    assertEquals(AngleMode.RAD, cosRad.angleMode)
    assertEquals("-1", cosRad.formattedDisplay)
  }

  @Test
  fun scientificPowersRootsLogsAndFactorial() {
    // (2 + 3) ^ 2 = 25
    val powResult =
      runCalc(
        CalcKey.PARENS,
        CalcKey.TWO,
        CalcKey.ADD,
        CalcKey.THREE,
        CalcKey.PARENS,
        CalcKey.SQUARE,
        CalcKey.EQUALS,
      )
    assertEquals("25", powResult.formattedDisplay)

    // √(16) + log(100) = 6
    val rootLog =
      runCalc(
        CalcKey.SQRT,
        CalcKey.ONE,
        CalcKey.SIX,
        CalcKey.PARENS,
        CalcKey.ADD,
        CalcKey.LOG,
        CalcKey.ONE,
        CalcKey.ZERO,
        CalcKey.ZERO,
        CalcKey.PARENS,
        CalcKey.EQUALS,
      )
    assertEquals("6", rootLog.formattedDisplay)

    // 5! = 120
    val fact = runCalc(CalcKey.FIVE, CalcKey.FACTORIAL, CalcKey.EQUALS)
    assertEquals("120", fact.formattedDisplay)
  }

  @Test
  fun sessionHistoryRecallAndClearWork() {
    val afterCalc = runCalc(CalcKey.EIGHT, CalcKey.MULTIPLY, CalcKey.SEVEN, CalcKey.EQUALS)
    assertEquals(1, afterCalc.sessionHistory.size)
    assertEquals("56", afterCalc.sessionHistory.first().formattedResult)

    val clearedCalc = RetroCalculatorEngine.pressKey(afterCalc, CalcKey.CLEAR).state
    assertEquals("0", clearedCalc.formattedDisplay)
    assertEquals(1, clearedCalc.sessionHistory.size)

    val recalled = RetroCalculatorEngine.recallHistoryEntry(clearedCalc, clearedCalc.sessionHistory.first()).state
    assertEquals("56", recalled.formattedDisplay)

    val wiped = RetroCalculatorEngine.clearHistory(recalled)
    assertTrue(wiped.sessionHistory.isEmpty())
  }

  @Test
  fun unitConverterAreaMatchesScreenshotValues() {
    // Default is Area: 1 Acre -> 4,046.8564224 m²
    val state = UnitConverterState()
    assertEquals("1", state.topInput)
    assertEquals("4,046.8564224", state.bottomInput)

    // Check other rows include Square feet = 43,560
    val sqFeetRow = state.allOtherUnitConversions.first { it.unit.id == "ft2" }
    assertEquals("43,560", sqFeetRow.formattedValue)
  }

  @Test
  fun unitConverterTemperatureAndBidirectionalFocus() {
    var state = UnitConverterEngine.selectCategory(UnitConverterState(), ConverterCategory.TEMPERATURE)
    // Default 0°C -> 32°F
    assertEquals("0", state.topInput)
    assertEquals("32", state.bottomInput)

    // Enter 100°C -> 212°F
    state = UnitConverterEngine.inputDigit(state, "1")
    state = UnitConverterEngine.inputDigit(state, "0")
    state = UnitConverterEngine.inputDigit(state, "0")
    assertEquals("212", state.bottomInput)

    // Move focus down to Fahrenheit and enter 32 -> 0°C
    state = UnitConverterEngine.moveFocusDown(state)
    assertEquals(ConverterField.BOTTOM, state.activeField)
    state = UnitConverterEngine.clearActive(state)
    state = UnitConverterEngine.inputDigit(state, "3")
    state = UnitConverterEngine.inputDigit(state, "2")
    assertEquals("0", state.topInput)
  }

  @Test
  fun unitConverterAllNineCategoriesAndTipCalculatorWork() {
    // Verify all 8 measurement categories have >= 3 units
    for (cat in ConverterCategory.entries) {
      if (cat != ConverterCategory.TIP) {
        assertTrue(UnitCatalog.unitsFor(cat).size >= 3)
      }
    }

    // Verify Tip calculator math: Bill 200, Tip 15%, Split 4 -> Tip 30.00, Total 230.00, Per person 57.50
    var tip = UnitConverterEngine.selectCategory(UnitConverterState(), ConverterCategory.TIP)
    tip = UnitConverterEngine.clearActive(tip)
    tip = UnitConverterEngine.inputDigit(tip, "2")
    tip = UnitConverterEngine.inputDigit(tip, "0")
    tip = UnitConverterEngine.inputDigit(tip, "0")
    tip = tip.copy(activeTipField = TipField.SPLIT_PEOPLE)
    tip = UnitConverterEngine.clearActive(tip)
    tip = UnitConverterEngine.backspace(tip)
    tip = tip.copy(splitPeopleInput = "4")

    assertEquals("30.00", tip.tipAmountFormatted)
    assertEquals("230.00", tip.totalWithTipFormatted)
    assertEquals("57.50", tip.perPersonFormatted)
    assertFalse(tip.category != ConverterCategory.TIP)
  }
}
