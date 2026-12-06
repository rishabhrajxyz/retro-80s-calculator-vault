package com.example.calculator

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale
import kotlin.math.abs
import kotlin.math.round

data class HistoryEntry(
  val id: Long,
  val expression: String,
  val formattedResult: String,
  val rawResult: String,
)

data class CalculatorState(
  val currentValue: String = "0",
  val previousValue: Double? = null,
  val operator: CalcOperator? = null,
  val waitingForNewValue: Boolean = false,
  val hasError: Boolean = false,
  val isCelebration: Boolean = false,
  val specialBanner: String? = null,
  val lastResult: String? = null,
  val scientificExpression: String = "",
  val angleMode: AngleMode = AngleMode.DEG,
  val isSecondFunctions: Boolean = false,
  val sessionHistory: List<HistoryEntry> = emptyList(),
) {
  val isInScientificExpression: Boolean
    get() = scientificExpression.isNotEmpty()

  val formattedDisplay: String
    get() =
      if (scientificExpression.isNotEmpty()) {
        scientificExpression
      } else {
        RetroCalculatorEngine.formatNumber(currentValue)
      }

  val formattedLastResult: String?
    get() = lastResult?.let { RetroCalculatorEngine.formatNumber(it) }

  val historyText: String
    get() {
      if (!specialBanner.isNullOrEmpty()) return specialBanner
      if (scientificExpression.isNotEmpty()) return ""
      val op = operator
      val prev = previousValue
      return if (op != null && prev != null) {
        "${RetroCalculatorEngine.formatNumber(RetroCalculatorEngine.doubleToCleanString(prev))} ${op.symbol}"
      } else {
        ""
      }
    }
}

data class EngineStepResult(
  val state: CalculatorState,
  val soundKey: CalcKey?,
)

object RetroCalculatorEngine {
  private const val MAX_DIGITS = 12
  private const val MAX_HISTORY_ENTRIES = 50
  private var historyIdCounter = 1L

  private const val DIV_BY_ZERO_MSG = "DIV BY 0"
  private const val ZERO_DIV_ZERO_MSG = "ARE YOU GAY?"
  private const val DOMAIN_ERR_MSG = "DOMAIN ERR"
  private const val SYNTAX_ERR_MSG = "SYNTAX ERR"
  private const val RISHI_BIRTHDAY_MSG = "HAPPY BIRTHDAY RISHI"
  private const val OWNER_DOB_BANNER = "OWNER'S DOB"
  private const val SHREYA_BIRTHDAY_MSG = "HAPPY BIRTHDAY SHREYA"
  const val THALA_TRIGGER_DIGITS = "777777777777"
  const val THALA_MSG = "Thala For A Reason #MSD7#"

  private val usSymbols = DecimalFormatSymbols(Locale.US)
  private val integerFormatter = DecimalFormat("#,##0", usSymbols)
  private val standardFormatter = DecimalFormat("#,##0.########", usSymbols)

  fun pressKey(state: CalculatorState, key: CalcKey): EngineStepResult {
    // Mode toggles work in any state
    if (key == CalcKey.SECOND_TOGGLE) {
      return EngineStepResult(
        state = state.copy(isSecondFunctions = !state.isSecondFunctions),
        soundKey = key,
      )
    }
    if (key == CalcKey.ANGLE_MODE) {
      return EngineStepResult(
        state = state.copy(angleMode = state.angleMode.toggle()),
        soundKey = key,
      )
    }

    if (key == CalcKey.CLEAR) {
      return EngineStepResult(
        state =
          CalculatorState(
            lastResult = state.lastResult,
            angleMode = state.angleMode,
            isSecondFunctions = state.isSecondFunctions,
            sessionHistory = state.sessionHistory,
          ),
        soundKey = CalcKey.CLEAR,
      )
    }

    // Route to scientific expression mode if already building an expression or pressing a scientific key
    if (state.isInScientificExpression || isScientificTriggerKey(key)) {
      return pressScientificKey(state, key)
    }

    return when (key) {
      CalcKey.ZERO -> inputDigit(state, "0", key)
      CalcKey.ONE -> inputDigit(state, "1", key)
      CalcKey.TWO -> inputDigit(state, "2", key)
      CalcKey.THREE -> inputDigit(state, "3", key)
      CalcKey.FOUR -> inputDigit(state, "4", key)
      CalcKey.FIVE -> inputDigit(state, "5", key)
      CalcKey.SIX -> inputDigit(state, "6", key)
      CalcKey.SEVEN -> inputDigit(state, "7", key)
      CalcKey.EIGHT -> inputDigit(state, "8", key)
      CalcKey.NINE -> inputDigit(state, "9", key)
      CalcKey.DECIMAL -> inputDigit(state, ".", key)
      CalcKey.ADD -> chooseOperator(state, CalcOperator.ADD)
      CalcKey.SUBTRACT -> chooseOperator(state, CalcOperator.SUBTRACT)
      CalcKey.MULTIPLY -> chooseOperator(state, CalcOperator.MULTIPLY)
      CalcKey.DIVIDE -> chooseOperator(state, CalcOperator.DIVIDE)
      CalcKey.EQUALS -> calculateEquals(state)
      CalcKey.BACKSPACE -> backspace(state)
      CalcKey.SIGN -> toggleSign(state)
      CalcKey.PERCENT -> applyPercent(state)
      else -> EngineStepResult(state, CalcKey.ERROR)
    }
  }

  private fun isScientificTriggerKey(key: CalcKey): Boolean =
    key in
      setOf(
        CalcKey.PARENS,
        CalcKey.SQRT,
        CalcKey.ABS,
        CalcKey.SIN,
        CalcKey.COS,
        CalcKey.TAN,
        CalcKey.PI,
        CalcKey.LN,
        CalcKey.LOG,
        CalcKey.RECIPROCAL,
        CalcKey.EULER,
        CalcKey.EXP_E,
        CalcKey.SQUARE,
        CalcKey.POWER,
        CalcKey.ASIN,
        CalcKey.ACOS,
        CalcKey.ATAN,
        CalcKey.SINH,
        CalcKey.COSH,
        CalcKey.TANH,
        CalcKey.CUBE_ROOT,
        CalcKey.FACTORIAL,
        CalcKey.TWO_POW,
        CalcKey.CUBE,
        CalcKey.TEN_POW,
      )

  fun recallLastResult(state: CalculatorState): EngineStepResult {
    val last = state.lastResult ?: return EngineStepResult(state, null)
    val working = cleanTransientFlags(state)
    return if (working.isInScientificExpression) {
      EngineStepResult(
        state = working.copy(scientificExpression = working.scientificExpression + last),
        soundKey = CalcKey.EQUALS,
      )
    } else {
      EngineStepResult(
        state =
          working.copy(
            currentValue = last,
            waitingForNewValue = false,
            hasError = false,
            isCelebration = false,
            specialBanner = null,
          ),
        soundKey = CalcKey.EQUALS,
      )
    }
  }

  fun recallHistoryEntry(state: CalculatorState, entry: HistoryEntry): EngineStepResult {
    val working = cleanTransientFlags(state)
    return EngineStepResult(
      state =
        working.copy(
          currentValue = entry.rawResult,
          scientificExpression = "",
          previousValue = null,
          operator = null,
          waitingForNewValue = false,
          hasError = false,
          isCelebration = false,
          specialBanner = null,
        ),
      soundKey = CalcKey.EQUALS,
    )
  }

  fun clearHistory(state: CalculatorState): CalculatorState =
    state.copy(sessionHistory = emptyList())

  private fun pressScientificKey(state: CalculatorState, key: CalcKey): EngineStepResult {
    val working =
      if (state.hasError || state.isCelebration) {
        CalculatorState(
          lastResult = state.lastResult,
          angleMode = state.angleMode,
          isSecondFunctions = state.isSecondFunctions,
          sessionHistory = state.sessionHistory,
        )
      } else {
        state
      }

    // Seed scientific expression from any existing classic state
    var expr =
      if (working.scientificExpression.isNotEmpty()) {
        working.scientificExpression
      } else {
        buildInitialScientificExpr(working)
      }

    if (key == CalcKey.EQUALS) {
      if (expr.isEmpty()) return EngineStepResult(working, CalcKey.EQUALS)
      return evaluateScientificExpression(working, expr)
    }

    if (key == CalcKey.BACKSPACE) {
      if (expr.isEmpty()) {
        return EngineStepResult(
          working.copy(currentValue = "0", scientificExpression = ""),
          CalcKey.BACKSPACE,
        )
      }
      val trimmed = dropLastScientificToken(expr)
      return EngineStepResult(
        state =
          working.copy(
            scientificExpression = trimmed,
            currentValue = if (trimmed.isEmpty()) "0" else working.currentValue,
            previousValue = null,
            operator = null,
          ),
        soundKey = CalcKey.BACKSPACE,
      )
    }

    if (key == CalcKey.SIGN) {
      val toggled = toggleScientificSign(expr)
      return EngineStepResult(
        state = working.copy(scientificExpression = toggled, previousValue = null, operator = null),
        soundKey = CalcKey.SIGN,
      )
    }

    val nextExpr =
      when (key) {
        CalcKey.ZERO, CalcKey.ONE, CalcKey.TWO, CalcKey.THREE, CalcKey.FOUR,
        CalcKey.FIVE, CalcKey.SIX, CalcKey.SEVEN, CalcKey.EIGHT, CalcKey.NINE -> {
          val digit = key.label
          if (expr == "0") digit else expr + digit
        }
        CalcKey.DECIMAL -> appendDecimalToExpr(expr)
        CalcKey.ADD -> appendBinaryOp(expr, "+")
        CalcKey.SUBTRACT -> appendBinaryOp(expr, "−")
        CalcKey.MULTIPLY -> appendBinaryOp(expr, "×")
        CalcKey.DIVIDE -> appendBinaryOp(expr, "÷")
        CalcKey.PERCENT -> if (expr.isEmpty()) "0%" else "$expr%"
        CalcKey.PARENS -> appendSmartParens(expr)
        CalcKey.PI -> if (expr == "0") "π" else "${expr}π"
        CalcKey.EULER -> if (expr == "0") "e" else "${expr}e"
        CalcKey.SQRT -> appendPrefixFunc(expr, "√(")
        CalcKey.CUBE_ROOT -> appendPrefixFunc(expr, "∛(")
        CalcKey.ABS -> appendPrefixFunc(expr, "abs(")
        CalcKey.SIN -> appendPrefixFunc(expr, "sin(")
        CalcKey.COS -> appendPrefixFunc(expr, "cos(")
        CalcKey.TAN -> appendPrefixFunc(expr, "tan(")
        CalcKey.ASIN -> appendPrefixFunc(expr, "sin⁻¹(")
        CalcKey.ACOS -> appendPrefixFunc(expr, "cos⁻¹(")
        CalcKey.ATAN -> appendPrefixFunc(expr, "tan⁻¹(")
        CalcKey.SINH -> appendPrefixFunc(expr, "sinh(")
        CalcKey.COSH -> appendPrefixFunc(expr, "cosh(")
        CalcKey.TANH -> appendPrefixFunc(expr, "tanh(")
        CalcKey.LN -> appendPrefixFunc(expr, "ln(")
        CalcKey.LOG -> appendPrefixFunc(expr, "log(")
        CalcKey.EXP_E -> appendPrefixFunc(expr, "e^(")
        CalcKey.TWO_POW -> appendPrefixFunc(expr, "2^(")
        CalcKey.TEN_POW -> appendPrefixFunc(expr, "10^(")
        CalcKey.RECIPROCAL ->
          if (expr.isEmpty() || expr == "0") "1÷(" else "1÷($expr)"
        CalcKey.SQUARE -> if (expr.isEmpty()) "0^2" else "${expr}^2"
        CalcKey.CUBE -> if (expr.isEmpty()) "0^3" else "${expr}^3"
        CalcKey.POWER -> if (expr.isEmpty()) "0^" else appendBinaryOp(expr, "^")
        CalcKey.FACTORIAL -> if (expr.isEmpty()) "0!" else "${expr}!"
        else -> expr
      }

    if (nextExpr == THALA_TRIGGER_DIGITS) {
      return triggerCelebration(
        message = THALA_MSG,
        banner = null,
        state = working,
      )
    }

    return EngineStepResult(
      state =
        working.copy(
          scientificExpression = nextExpr,
          previousValue = null,
          operator = null,
          waitingForNewValue = false,
          hasError = false,
          isCelebration = false,
          specialBanner = null,
        ),
      soundKey = key,
    )
  }

  private fun buildInitialScientificExpr(state: CalculatorState): String {
    val op = state.operator
    val prev = state.previousValue
    return when {
      op != null && prev != null -> {
        val left = doubleToCleanString(prev)
        if (state.waitingForNewValue) "$left${op.symbol}" else "$left${op.symbol}${state.currentValue}"
      }
      state.currentValue != "0" && !state.waitingForNewValue -> state.currentValue
      state.currentValue != "0" && state.waitingForNewValue -> state.currentValue
      else -> ""
    }
  }

  private fun appendPrefixFunc(expr: String, token: String): String =
    if (expr.isEmpty() || expr == "0") token else expr + token

  private fun appendBinaryOp(expr: String, opSymbol: String): String {
    if (expr.isEmpty()) return if (opSymbol == "−") "−" else "0$opSymbol"
    val last = expr.last()
    return if (last in charArrayOf('+', '−', '×', '÷', '^')) {
      expr.dropLast(1) + opSymbol
    } else {
      expr + opSymbol
    }
  }

  private fun appendDecimalToExpr(expr: String): String {
    if (expr.isEmpty()) return "0."
    // Check current trailing number segment for an existing decimal
    var i = expr.length - 1
    while (i >= 0 && (expr[i].isDigit() || expr[i] == '.')) {
      if (expr[i] == '.') return expr
      i--
    }
    val last = expr.last()
    return if (last.isDigit()) "$expr." else "${expr}0."
  }

  private fun appendSmartParens(expr: String): String {
    if (expr.isEmpty() || expr == "0") return "("
    val openCount = expr.count { it == '(' } - expr.count { it == ')' }
    val last = expr.last()
    val canClose =
      openCount > 0 &&
        (last.isDigit() || last == ')' || last == 'π' || last == 'e' || last == '%' || last == '!')
    return if (canClose) "$expr)" else "$expr("
  }

  private fun toggleScientificSign(expr: String): String {
    if (expr.isEmpty() || expr == "0") return "−"
    return if (expr.startsWith("−") && expr.length > 1) {
      expr.drop(1)
    } else if (expr.startsWith("-") && expr.length > 1) {
      expr.drop(1)
    } else if (expr == "−" || expr == "-") {
      ""
    } else {
      "−($expr)"
    }
  }

  private fun dropLastScientificToken(expr: String): String {
    val multiTokens =
      listOf(
        "sin⁻¹(", "cos⁻¹(", "tan⁻¹(",
        "sinh(", "cosh(", "tanh(",
        "sin(", "cos(", "tan(",
        "abs(", "log(", "ln(",
        "10^(", "2^(", "e^(",
        "√(", "∛(",
      )
    for (token in multiTokens) {
      if (expr.endsWith(token)) return expr.dropLast(token.length)
    }
    return expr.dropLast(1)
  }

  private fun evaluateScientificExpression(
    state: CalculatorState,
    expression: String,
  ): EngineStepResult {
    return when (val eval = ScientificExpressionEvaluator.evaluate(expression, state.angleMode)) {
      is EvalResult.Error -> triggerError(eval.message, state)
      is EvalResult.Success -> {
        val cleanResult = doubleToCleanString(eval.value)
        val formattedRes = formatNumber(cleanResult)
        val updatedHistory = prependHistory(state.sessionHistory, expression, formattedRes, cleanResult)

        val celebration = matchBirthdayEasterEgg(cleanResult)
        if (celebration != null) {
          return triggerCelebration(
            message = celebration.first,
            banner = celebration.second,
            state = state.copy(lastResult = cleanResult, sessionHistory = updatedHistory),
          )
        }

        EngineStepResult(
          state =
            state.copy(
              currentValue = cleanResult,
              scientificExpression = "",
              previousValue = null,
              operator = null,
              waitingForNewValue = true,
              hasError = false,
              isCelebration = false,
              specialBanner = null,
              lastResult = cleanResult,
              sessionHistory = updatedHistory,
            ),
          soundKey = CalcKey.EQUALS,
        )
      }
    }
  }

  private fun inputDigit(state: CalculatorState, digit: String, key: CalcKey): EngineStepResult {
    val working = cleanTransientFlags(state)

    val nextValue =
      if (working.waitingForNewValue) {
        if (digit == ".") "0." else digit
      } else {
        if (digit == ".") {
          if (working.currentValue.contains('.')) {
            return EngineStepResult(working, null)
          }
          working.currentValue + "."
        } else {
          val rawDigits = working.currentValue.count { it.isDigit() }
          if (rawDigits >= MAX_DIGITS) {
            return EngineStepResult(working, null)
          }
          if (working.currentValue == "0") digit else working.currentValue + digit
        }
      }

    val celebration = matchBirthdayEasterEgg(nextValue)
    if (celebration != null && working.operator == null) {
      return triggerCelebration(
        message = celebration.first,
        banner = celebration.second,
        state = working,
      )
    }

    return EngineStepResult(
      state = working.copy(currentValue = nextValue, waitingForNewValue = false),
      soundKey = key,
    )
  }

  private fun chooseOperator(state: CalculatorState, nextOp: CalcOperator): EngineStepResult {
    if (state.hasError || state.isCelebration) return EngineStepResult(state, null)

    val inputValue = state.currentValue.toDoubleOrNull() ?: return EngineStepResult(state, null)

    if (state.operator != null && state.waitingForNewValue) {
      return EngineStepResult(state = state.copy(operator = nextOp), soundKey = nextOp.key)
    }

    return if (state.previousValue == null) {
      EngineStepResult(
        state =
          state.copy(
            previousValue = inputValue,
            operator = nextOp,
            waitingForNewValue = true,
          ),
        soundKey = nextOp.key,
      )
    } else if (state.operator != null) {
      val result = performCalculation(state.previousValue, inputValue, state.operator)
      if (result == null) {
        val errorMsg =
          if (state.operator == CalcOperator.DIVIDE && state.previousValue == 0.0 && inputValue == 0.0) {
            ZERO_DIV_ZERO_MSG
          } else {
            DIV_BY_ZERO_MSG
          }
        triggerError(errorMsg, state)
      } else {
        val cleanResult = doubleToCleanString(result)
        val exprLabel =
          "${formatNumber(doubleToCleanString(state.previousValue))} ${state.operator.symbol} ${formatNumber(state.currentValue)}"
        val updatedHistory =
          prependHistory(state.sessionHistory, exprLabel, formatNumber(cleanResult), cleanResult)
        EngineStepResult(
          state =
            state.copy(
              currentValue = cleanResult,
              previousValue = result,
              operator = nextOp,
              waitingForNewValue = true,
              lastResult = cleanResult,
              sessionHistory = updatedHistory,
            ),
          soundKey = nextOp.key,
        )
      }
    } else {
      EngineStepResult(
        state = state.copy(operator = nextOp, waitingForNewValue = true),
        soundKey = nextOp.key,
      )
    }
  }

  private fun calculateEquals(state: CalculatorState): EngineStepResult {
    if (state.hasError || state.isCelebration) {
      return EngineStepResult(state, CalcKey.EQUALS)
    }
    if (state.operator == null || state.previousValue == null) {
      val celebration = matchBirthdayEasterEgg(state.currentValue)
      if (celebration != null) {
        return triggerCelebration(
          message = celebration.first,
          banner = celebration.second,
          state = state,
        )
      }
      return EngineStepResult(state, CalcKey.EQUALS)
    }

    val inputValue = state.currentValue.toDoubleOrNull() ?: return EngineStepResult(state, CalcKey.EQUALS)
    val result = performCalculation(state.previousValue, inputValue, state.operator)
    if (result == null) {
      val errorMsg =
        if (state.operator == CalcOperator.DIVIDE && state.previousValue == 0.0 && inputValue == 0.0) {
          ZERO_DIV_ZERO_MSG
        } else {
          DIV_BY_ZERO_MSG
        }
      return triggerError(errorMsg, state)
    }
    val cleanResult = doubleToCleanString(result)
    val exprLabel =
      "${formatNumber(doubleToCleanString(state.previousValue))} ${state.operator.symbol} ${formatNumber(state.currentValue)}"
    val updatedHistory =
      prependHistory(state.sessionHistory, exprLabel, formatNumber(cleanResult), cleanResult)

    val celebration = matchBirthdayEasterEgg(cleanResult)
    if (celebration != null) {
      return triggerCelebration(
        message = celebration.first,
        banner = celebration.second,
        state = state.copy(lastResult = cleanResult, sessionHistory = updatedHistory),
      )
    }

    return EngineStepResult(
      state =
        state.copy(
          currentValue = cleanResult,
          previousValue = null,
          operator = null,
          waitingForNewValue = true,
          hasError = false,
          isCelebration = false,
          specialBanner = null,
          lastResult = cleanResult,
          sessionHistory = updatedHistory,
        ),
      soundKey = CalcKey.EQUALS,
    )
  }

  private fun backspace(state: CalculatorState): EngineStepResult {
    if (state.hasError || state.isCelebration) {
      return EngineStepResult(
        CalculatorState(
          lastResult = state.lastResult,
          angleMode = state.angleMode,
          isSecondFunctions = state.isSecondFunctions,
          sessionHistory = state.sessionHistory,
        ),
        CalcKey.CLEAR,
      )
    }
    if (state.waitingForNewValue) {
      return EngineStepResult(state, null)
    }

    val nextValue =
      if (state.currentValue.length > 1) {
        val trimmed = state.currentValue.dropLast(1)
        if (trimmed == "-") "0" else trimmed
      } else {
        "0"
      }

    return EngineStepResult(
      state = state.copy(currentValue = nextValue),
      soundKey = CalcKey.BACKSPACE,
    )
  }

  private fun toggleSign(state: CalculatorState): EngineStepResult {
    if (state.hasError || state.isCelebration || state.currentValue == "0") {
      return EngineStepResult(state, null)
    }
    val nextValue =
      if (state.currentValue.startsWith("-")) {
        state.currentValue.drop(1)
      } else {
        "-${state.currentValue}"
      }
    return EngineStepResult(
      state = state.copy(currentValue = nextValue),
      soundKey = CalcKey.SIGN,
    )
  }

  private fun applyPercent(state: CalculatorState): EngineStepResult {
    if (state.hasError || state.isCelebration) return EngineStepResult(state, null)
    val value = state.currentValue.toDoubleOrNull() ?: return EngineStepResult(state, null)

    val rawResult =
      if (state.operator != null && state.previousValue != null) {
        when (state.operator) {
          CalcOperator.ADD, CalcOperator.SUBTRACT -> (state.previousValue * value) / 100.0
          CalcOperator.MULTIPLY, CalcOperator.DIVIDE -> value / 100.0
        }
      } else {
        value / 100.0
      }

    val rounded = roundFloatingNoise(rawResult)
    return EngineStepResult(
      state =
        state.copy(
          currentValue = doubleToCleanString(rounded),
          waitingForNewValue = false,
        ),
      soundKey = CalcKey.PERCENT,
    )
  }

  private fun cleanTransientFlags(state: CalculatorState): CalculatorState =
    if (state.hasError || state.isCelebration) {
      CalculatorState(
        lastResult = state.lastResult,
        angleMode = state.angleMode,
        isSecondFunctions = state.isSecondFunctions,
        sessionHistory = state.sessionHistory,
      )
    } else {
      state
    }

  private fun prependHistory(
    existing: List<HistoryEntry>,
    expression: String,
    formattedResult: String,
    rawResult: String,
  ): List<HistoryEntry> {
    val entry =
      HistoryEntry(
        id = historyIdCounter++,
        expression = expression,
        formattedResult = formattedResult,
        rawResult = rawResult,
      )
    return (listOf(entry) + existing).take(MAX_HISTORY_ENTRIES)
  }

  private fun triggerError(message: String, state: CalculatorState): EngineStepResult {
    return EngineStepResult(
      state =
        CalculatorState(
          currentValue = message,
          previousValue = null,
          operator = null,
          waitingForNewValue = true,
          hasError = true,
          lastResult = state.lastResult,
          angleMode = state.angleMode,
          isSecondFunctions = state.isSecondFunctions,
          sessionHistory = state.sessionHistory,
        ),
      soundKey = CalcKey.ERROR,
    )
  }

  private fun triggerCelebration(
    message: String,
    banner: String?,
    state: CalculatorState,
  ): EngineStepResult {
    return EngineStepResult(
      state =
        CalculatorState(
          currentValue = message,
          previousValue = null,
          operator = null,
          waitingForNewValue = true,
          hasError = false,
          isCelebration = true,
          specialBanner = banner,
          lastResult = state.lastResult,
          angleMode = state.angleMode,
          isSecondFunctions = state.isSecondFunctions,
          sessionHistory = state.sessionHistory,
        ),
      soundKey = CalcKey.EQUALS,
    )
  }

  private fun performCalculation(first: Double, second: Double, op: CalcOperator): Double? {
    val raw =
      when (op) {
        CalcOperator.ADD -> first + second
        CalcOperator.SUBTRACT -> first - second
        CalcOperator.MULTIPLY -> first * second
        CalcOperator.DIVIDE -> {
          if (second == 0.0) return null
          first / second
        }
      }
    if (raw.isNaN() || raw.isInfinite()) return null
    return roundFloatingNoise(raw)
  }

  private fun roundFloatingNoise(value: Double): Double {
    val scaled = value * 1e10
    if (abs(scaled) > Long.MAX_VALUE.toDouble() / 2.0) return value
    val rounded = round(scaled) / 1e10
    return if (rounded == -0.0) 0.0 else rounded
  }

  fun doubleToCleanString(value: Double): String {
    if (value == -0.0 || value == 0.0) return "0"
    if (abs(value) >= 1e12 || (abs(value) > 0.0 && abs(value) < 1e-7)) {
      return String.format(Locale.US, "%.5E", value)
    }
    val asLong = value.toLong()
    if (value == asLong.toDouble() && abs(value) < 1e12) {
      return asLong.toString()
    }
    return value.toBigDecimal().stripTrailingZeros().toPlainString()
  }

  private fun matchBirthdayEasterEgg(value: String): Pair<String, String?>? =
    when (value) {
      "07042001", "7042001", "742001" -> RISHI_BIRTHDAY_MSG to OWNER_DOB_BANNER
      "27082005" -> SHREYA_BIRTHDAY_MSG to null
      THALA_TRIGGER_DIGITS -> THALA_MSG to null
      else -> null
    }

  fun formatNumber(numStr: String): String {
    if (
      numStr == "ERROR" ||
        numStr == DIV_BY_ZERO_MSG ||
        numStr == ZERO_DIV_ZERO_MSG ||
        numStr == DOMAIN_ERR_MSG ||
        numStr == SYNTAX_ERR_MSG ||
        numStr == RISHI_BIRTHDAY_MSG ||
        numStr == SHREYA_BIRTHDAY_MSG ||
        numStr == THALA_MSG
    ) {
      return numStr
    }
    if (numStr == "-" || numStr == "-0") return numStr

    if (numStr.contains('E', ignoreCase = true)) {
      val parsed = numStr.toDoubleOrNull() ?: return "0"
      return formatScientific(parsed)
    }

    if (numStr.endsWith(".")) {
      val intPart = numStr.dropLast(1)
      if (intPart == "-0") return "-0."
      val intNum = intPart.toDoubleOrNull() ?: return "0."
      return synchronized(integerFormatter) { integerFormatter.format(intNum) } + "."
    }

    if (numStr.includesDecimal()) {
      val parts = numStr.split('.', limit = 2)
      val intPart = parts[0]
      val decPart = parts[1]
      val formattedInt =
        if (intPart == "-0") {
          "-0"
        } else {
          val intNum = intPart.toDoubleOrNull() ?: 0.0
          synchronized(integerFormatter) { integerFormatter.format(intNum) }
        }
      return "$formattedInt.$decPart"
    }

    val num = numStr.toDoubleOrNull() ?: return "0"
    if (abs(num) >= 1e12 || (abs(num) > 0.0 && abs(num) < 1e-7)) {
      return formatScientific(num)
    }
    return synchronized(standardFormatter) { standardFormatter.format(num) }
  }

  private fun formatScientific(num: Double): String {
    val formatted = String.format(Locale.US, "%.5E", num)
    return formatted.replace("E+0", "E+").replace("E-0", "E-")
  }

  private fun String.includesDecimal(): Boolean = indexOf('.') >= 0
}
