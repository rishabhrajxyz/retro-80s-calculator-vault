package com.example.converter

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale
import kotlin.math.abs
import kotlin.math.round

enum class ConverterCategory(val label: String) {
  AREA("Area"),
  LENGTH("Length"),
  TEMPERATURE("Temperature"),
  VOLUME("Volume"),
  MASS("Mass"),
  DATA("Data"),
  SPEED("Speed"),
  TIME("Time"),
  TIP("Tip"),
}

data class MeasurementUnit(
  val id: String,
  val name: String,
  val symbol: String,
  /** Conversion factor to category's base SI unit (unused for Temperature). */
  val toBaseFactor: Double = 1.0,
)

enum class ConverterField {
  TOP,
  BOTTOM,
}

enum class TipField {
  BILL,
  TIP_PERCENT,
  SPLIT_PEOPLE,
}

data class ConvertedUnitRow(
  val unit: MeasurementUnit,
  val formattedValue: String,
)

data class UnitConverterState(
  val category: ConverterCategory = ConverterCategory.AREA,
  val fromUnit: MeasurementUnit = UnitCatalog.defaultPair(ConverterCategory.AREA).first,
  val toUnit: MeasurementUnit = UnitCatalog.defaultPair(ConverterCategory.AREA).second,
  val activeField: ConverterField = ConverterField.TOP,
  val topInput: String = "1",
  val bottomInput: String = UnitConverterEngine.formatConverted(
    UnitConverterEngine.convert(
      1.0,
      UnitCatalog.defaultPair(ConverterCategory.AREA).first,
      UnitCatalog.defaultPair(ConverterCategory.AREA).second,
      ConverterCategory.AREA,
    )
  ),
  // Tip calculator fields
  val activeTipField: TipField = TipField.BILL,
  val billInput: String = "100",
  val tipPercentInput: String = "15",
  val splitPeopleInput: String = "2",
) {
  val activeUnitList: List<MeasurementUnit>
    get() = UnitCatalog.unitsFor(category)

  val allOtherUnitConversions: List<ConvertedUnitRow>
    get() {
      if (category == ConverterCategory.TIP) return emptyList()
      val (sourceUnit, sourceValue) =
        if (activeField == ConverterField.TOP) {
          fromUnit to (topInput.replace(",", "").toDoubleOrNull() ?: 0.0)
        } else {
          toUnit to (bottomInput.replace(",", "").toDoubleOrNull() ?: 0.0)
        }
      return activeUnitList
        .filter { it.id != fromUnit.id && it.id != toUnit.id }
        .map { unit ->
          val converted = UnitConverterEngine.convert(sourceValue, sourceUnit, unit, category)
          ConvertedUnitRow(unit = unit, formattedValue = UnitConverterEngine.formatConverted(converted))
        }
    }

  val tipAmountFormatted: String
    get() {
      val bill = billInput.toDoubleOrNull() ?: 0.0
      val tipPct = tipPercentInput.toDoubleOrNull() ?: 0.0
      return UnitConverterEngine.formatCurrency(bill * tipPct / 100.0)
    }

  val totalWithTipFormatted: String
    get() {
      val bill = billInput.toDoubleOrNull() ?: 0.0
      val tipPct = tipPercentInput.toDoubleOrNull() ?: 0.0
      return UnitConverterEngine.formatCurrency(bill + (bill * tipPct / 100.0))
    }

  val perPersonFormatted: String
    get() {
      val bill = billInput.toDoubleOrNull() ?: 0.0
      val tipPct = tipPercentInput.toDoubleOrNull() ?: 0.0
      val people = (splitPeopleInput.toIntOrNull() ?: 1).coerceAtLeast(1)
      return UnitConverterEngine.formatCurrency((bill + (bill * tipPct / 100.0)) / people)
    }
}

object UnitCatalog {
  private val areaUnits =
    listOf(
      MeasurementUnit("ac", "Acres", "ac", 4046.8564224),
      MeasurementUnit("m2", "Square metres", "m²", 1.0),
      MeasurementUnit("a", "Ares", "a", 100.0),
      MeasurementUnit("ha", "Hectares", "ha", 10_000.0),
      MeasurementUnit("cm2", "Square centimetres", "cm²", 0.0001),
      MeasurementUnit("ft2", "Square feet", "ft²", 0.09290304),
      MeasurementUnit("in2", "Square inches", "in²", 0.00064516),
      MeasurementUnit("km2", "Square kilometres", "km²", 1_000_000.0),
      MeasurementUnit("mi2", "Square miles", "mi²", 2_589_988.110336),
      MeasurementUnit("yd2", "Square yards", "yd²", 0.83612736),
    )

  private val lengthUnits =
    listOf(
      MeasurementUnit("m", "Metres", "m", 1.0),
      MeasurementUnit("ft", "Feet", "ft", 0.3048),
      MeasurementUnit("mm", "Millimetres", "mm", 0.001),
      MeasurementUnit("cm", "Centimetres", "cm", 0.01),
      MeasurementUnit("km", "Kilometres", "km", 1000.0),
      MeasurementUnit("in", "Inches", "in", 0.0254),
      MeasurementUnit("yd", "Yards", "yd", 0.9144),
      MeasurementUnit("mi", "Miles", "mi", 1609.344),
      MeasurementUnit("nmi", "Nautical miles", "nmi", 1852.0),
    )

  private val temperatureUnits =
    listOf(
      MeasurementUnit("c", "Celsius", "°C"),
      MeasurementUnit("f", "Fahrenheit", "°F"),
      MeasurementUnit("k", "Kelvin", "K"),
    )

  private val volumeUnits =
    listOf(
      MeasurementUnit("l", "Litres", "L", 1.0),
      MeasurementUnit("gal", "Gallons (US)", "gal", 3.785411784),
      MeasurementUnit("ml", "Millilitres", "mL", 0.001),
      MeasurementUnit("m3", "Cubic metres", "m³", 1000.0),
      MeasurementUnit("floz", "Fluid ounces (US)", "fl oz", 0.0295735295625),
      MeasurementUnit("cup", "Cups (US)", "cup", 0.2365882365),
      MeasurementUnit("pt", "Pints (US)", "pt", 0.473176473),
      MeasurementUnit("qt", "Quarts (US)", "qt", 0.946352946),
      MeasurementUnit("ft3", "Cubic feet", "ft³", 28.316846592),
    )

  private val massUnits =
    listOf(
      MeasurementUnit("kg", "Kilograms", "kg", 1.0),
      MeasurementUnit("lb", "Pounds", "lb", 0.45359237),
      MeasurementUnit("mg", "Milligrams", "mg", 0.000001),
      MeasurementUnit("g", "Grams", "g", 0.001),
      MeasurementUnit("t", "Metric tonnes", "t", 1000.0),
      MeasurementUnit("oz", "Ounces", "oz", 0.028349523125),
      MeasurementUnit("st", "Stones", "st", 6.35029318),
    )

  private val dataUnits =
    listOf(
      MeasurementUnit("gb", "Gigabytes", "GB", 1_000_000_000.0),
      MeasurementUnit("mb", "Megabytes", "MB", 1_000_000.0),
      MeasurementUnit("bit", "Bits", "b", 0.125),
      MeasurementUnit("byte", "Bytes", "B", 1.0),
      MeasurementUnit("kb", "Kilobytes", "KB", 1_000.0),
      MeasurementUnit("tb", "Terabytes", "TB", 1_000_000_000_000.0),
      MeasurementUnit("kib", "Kibibytes", "KiB", 1024.0),
      MeasurementUnit("mib", "Mebibytes", "MiB", 1_048_576.0),
      MeasurementUnit("gib", "Gibibytes", "GiB", 1_073_741_824.0),
    )

  private val speedUnits =
    listOf(
      MeasurementUnit("kmh", "Kilometres/hour", "km/h", 1.0 / 3.6),
      MeasurementUnit("mph", "Miles/hour", "mph", 0.44704),
      MeasurementUnit("ms", "Metres/second", "m/s", 1.0),
      MeasurementUnit("fts", "Feet/second", "ft/s", 0.3048),
      MeasurementUnit("kn", "Knots", "kn", 1852.0 / 3600.0),
      MeasurementUnit("mach", "Mach", "M", 340.29),
    )

  private val timeUnits =
    listOf(
      MeasurementUnit("hr", "Hours", "h", 3600.0),
      MeasurementUnit("min", "Minutes", "min", 60.0),
      MeasurementUnit("ms", "Milliseconds", "ms", 0.001),
      MeasurementUnit("s", "Seconds", "s", 1.0),
      MeasurementUnit("d", "Days", "d", 86_400.0),
      MeasurementUnit("wk", "Weeks", "wk", 604_800.0),
      MeasurementUnit("yr", "Years", "yr", 31_557_600.0),
    )

  fun unitsFor(category: ConverterCategory): List<MeasurementUnit> =
    when (category) {
      ConverterCategory.AREA -> areaUnits
      ConverterCategory.LENGTH -> lengthUnits
      ConverterCategory.TEMPERATURE -> temperatureUnits
      ConverterCategory.VOLUME -> volumeUnits
      ConverterCategory.MASS -> massUnits
      ConverterCategory.DATA -> dataUnits
      ConverterCategory.SPEED -> speedUnits
      ConverterCategory.TIME -> timeUnits
      ConverterCategory.TIP -> emptyList()
    }

  fun defaultPair(category: ConverterCategory): Pair<MeasurementUnit, MeasurementUnit> {
    val list = unitsFor(category)
    return if (list.size >= 2) list[0] to list[1] else areaUnits[0] to areaUnits[1]
  }
}

object UnitConverterEngine {
  private val usSymbols = DecimalFormatSymbols(Locale.US)
  private val decimalFormatter = DecimalFormat("#,##0.#########", usSymbols)
  private val currencyFormatter = DecimalFormat("#,##0.00", usSymbols)

  fun convert(
    value: Double,
    from: MeasurementUnit,
    to: MeasurementUnit,
    category: ConverterCategory,
  ): Double {
    if (from.id == to.id) return value
    if (category == ConverterCategory.TEMPERATURE) {
      return convertTemperature(value, from.id, to.id)
    }
    val base = value * from.toBaseFactor
    return base / to.toBaseFactor
  }

  private fun convertTemperature(value: Double, fromId: String, toId: String): Double {
    val celsius =
      when (fromId) {
        "c" -> value
        "f" -> (value - 32.0) * 5.0 / 9.0
        "k" -> value - 273.15
        else -> value
      }
    return when (toId) {
      "c" -> celsius
      "f" -> celsius * 9.0 / 5.0 + 32.0
      "k" -> celsius + 273.15
      else -> celsius
    }
  }

  fun selectCategory(state: UnitConverterState, category: ConverterCategory): UnitConverterState {
    if (category == ConverterCategory.TIP) {
      return state.copy(category = category, activeTipField = TipField.BILL)
    }
    val (from, to) = UnitCatalog.defaultPair(category)
    val defaultVal = if (category == ConverterCategory.TEMPERATURE) "0" else "1"
    val converted = convert(defaultVal.toDouble(), from, to, category)
    return state.copy(
      category = category,
      fromUnit = from,
      toUnit = to,
      activeField = ConverterField.TOP,
      topInput = defaultVal,
      bottomInput = formatConverted(converted),
    )
  }

  fun selectFromUnit(state: UnitConverterState, unit: MeasurementUnit): UnitConverterState {
    val (nextFrom, nextTo) =
      if (unit.id == state.toUnit.id) unit to state.fromUnit else unit to state.toUnit
    return recompute(state.copy(fromUnit = nextFrom, toUnit = nextTo))
  }

  fun selectToUnit(state: UnitConverterState, unit: MeasurementUnit): UnitConverterState {
    val (nextFrom, nextTo) =
      if (unit.id == state.fromUnit.id) state.toUnit to unit else state.fromUnit to unit
    return recompute(state.copy(fromUnit = nextFrom, toUnit = nextTo))
  }

  fun moveFocusUp(state: UnitConverterState): UnitConverterState {
    if (state.category == ConverterCategory.TIP) {
      val next =
        when (state.activeTipField) {
          TipField.BILL -> TipField.SPLIT_PEOPLE
          TipField.TIP_PERCENT -> TipField.BILL
          TipField.SPLIT_PEOPLE -> TipField.TIP_PERCENT
        }
      return state.copy(activeTipField = next)
    }
    return state.copy(activeField = ConverterField.TOP)
  }

  fun moveFocusDown(state: UnitConverterState): UnitConverterState {
    if (state.category == ConverterCategory.TIP) {
      val next =
        when (state.activeTipField) {
          TipField.BILL -> TipField.TIP_PERCENT
          TipField.TIP_PERCENT -> TipField.SPLIT_PEOPLE
          TipField.SPLIT_PEOPLE -> TipField.BILL
        }
      return state.copy(activeTipField = next)
    }
    return state.copy(activeField = ConverterField.BOTTOM)
  }

  fun inputDigit(state: UnitConverterState, digit: String): UnitConverterState {
    if (state.category == ConverterCategory.TIP) {
      return updateTipField(state) { current ->
        if (state.activeTipField == TipField.SPLIT_PEOPLE && digit == ".") return@updateTipField current
        appendDigitString(current, digit, maxDigits = if (state.activeTipField == TipField.SPLIT_PEOPLE) 3 else 9)
      }
    }
    return updateActiveUnitInput(state) { current -> appendDigitString(current, digit, maxDigits = 12) }
  }

  fun clearActive(state: UnitConverterState): UnitConverterState {
    if (state.category == ConverterCategory.TIP) {
      return updateTipField(state) { if (state.activeTipField == TipField.SPLIT_PEOPLE) "1" else "0" }
    }
    return updateActiveUnitInput(state) { "0" }
  }

  fun backspace(state: UnitConverterState): UnitConverterState {
    if (state.category == ConverterCategory.TIP) {
      return updateTipField(state) { current ->
        val trimmed = if (current.length > 1) current.dropLast(1) else "0"
        if (state.activeTipField == TipField.SPLIT_PEOPLE && trimmed == "0") "1" else trimmed
      }
    }
    return updateActiveUnitInput(state) { current ->
      if (current.length > 1) {
        val trimmed = current.dropLast(1)
        if (trimmed == "-") "0" else trimmed
      } else {
        "0"
      }
    }
  }

  fun toggleSign(state: UnitConverterState): UnitConverterState {
    if (state.category == ConverterCategory.TIP) return state
    return updateActiveUnitInput(state) { current ->
      if (current == "0") current
      else if (current.startsWith("-")) current.drop(1)
      else "-$current"
    }
  }

  private fun updateTipField(
    state: UnitConverterState,
    transform: (String) -> String,
  ): UnitConverterState =
    when (state.activeTipField) {
      TipField.BILL -> state.copy(billInput = transform(state.billInput))
      TipField.TIP_PERCENT -> state.copy(tipPercentInput = transform(state.tipPercentInput))
      TipField.SPLIT_PEOPLE -> state.copy(splitPeopleInput = transform(state.splitPeopleInput))
    }

  private fun updateActiveUnitInput(
    state: UnitConverterState,
    transform: (String) -> String,
  ): UnitConverterState {
    val updated =
      if (state.activeField == ConverterField.TOP) {
        val raw = state.topInput.replace(",", "")
        state.copy(topInput = transform(raw))
      } else {
        val raw = state.bottomInput.replace(",", "")
        state.copy(bottomInput = transform(raw))
      }
    return recompute(updated)
  }

  private fun recompute(state: UnitConverterState): UnitConverterState {
    if (state.category == ConverterCategory.TIP) return state
    return if (state.activeField == ConverterField.TOP) {
      val src = state.topInput.replace(",", "").toDoubleOrNull() ?: 0.0
      val res = convert(src, state.fromUnit, state.toUnit, state.category)
      state.copy(bottomInput = formatConverted(res))
    } else {
      val src = state.bottomInput.replace(",", "").toDoubleOrNull() ?: 0.0
      val res = convert(src, state.toUnit, state.fromUnit, state.category)
      state.copy(topInput = formatConverted(res))
    }
  }

  private fun appendDigitString(current: String, digit: String, maxDigits: Int): String {
    if (digit == ".") {
      return if (current.contains('.')) current else "$current."
    }
    val digitCount = current.count { it.isDigit() }
    if (digitCount >= maxDigits) return current
    return if (current == "0") digit else current + digit
  }

  fun formatConverted(value: Double): String {
    if (value.isNaN() || value.isInfinite()) return "0"
    val clean = if (abs(value) < 1e-12) 0.0 else roundToSignificant(value)
    if (clean == 0.0 || clean == -0.0) return "0"
    if (abs(clean) >= 1e12 || (abs(clean) > 0.0 && abs(clean) < 1e-6)) {
      return String.format(Locale.US, "%.5E", clean).replace("E+0", "E+").replace("E-0", "E-")
    }
    return synchronized(decimalFormatter) { decimalFormatter.format(clean) }
  }

  fun formatCurrency(value: Double): String {
    val clean = if (value.isNaN() || value.isInfinite()) 0.0 else value
    return synchronized(currencyFormatter) { currencyFormatter.format(clean) }
  }

  private fun roundToSignificant(value: Double): Double {
    val scaled = value * 1e9
    if (abs(scaled) > Long.MAX_VALUE.toDouble() / 2.0) return value
    return round(scaled) / 1e9
  }
}
