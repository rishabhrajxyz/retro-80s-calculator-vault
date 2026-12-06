package com.example.calculator

import kotlin.math.PI
import kotlin.math.E
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan
import kotlin.math.cbrt
import kotlin.math.cos
import kotlin.math.cosh
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.round
import kotlin.math.sin
import kotlin.math.sinh
import kotlin.math.sqrt
import kotlin.math.tan
import kotlin.math.tanh

sealed class EvalResult {
  data class Success(val value: Double) : EvalResult()
  data class Error(val message: String) : EvalResult()
}

/**
 * Recursive-descent scientific expression parser and evaluator.
 * Supports +, −, ×, ÷, ^, unary −, postfix % and !, nested parentheses, implicit multiplication
 * (e.g. 2π, 3(4+5), 2sin(30)), trig in DEG/RAD, inverse/hyperbolic trig, ln, log, √, ∛, abs.
 */
object ScientificExpressionEvaluator {
  private class EvalFailure(val errorMessage: String) : RuntimeException(errorMessage)

  private sealed interface Token {
    data class Num(val value: Double) : Token
    data class Const(val symbol: String) : Token
    data class Func(val name: String) : Token
    data class Op(val symbol: Char) : Token // +, -, *, /, ^
    data object LParen : Token
    data object RParen : Token
    data object Percent : Token
    data object Factorial : Token
  }

  fun evaluate(rawExpression: String, angleMode: AngleMode): EvalResult {
    return try {
      val balanced = autoCloseParens(rawExpression.trim())
      if (balanced.isEmpty()) return EvalResult.Success(0.0)
      val tokens = insertImplicitMultiplication(tokenize(balanced))
      if (tokens.isEmpty()) return EvalResult.Success(0.0)
      val parser = Parser(tokens, angleMode)
      val rawValue = parser.parseExpression()
      if (!parser.isAtEnd()) throw EvalFailure("SYNTAX ERR")
      if (rawValue.isNaN() || rawValue.isInfinite()) throw EvalFailure("DOMAIN ERR")
      EvalResult.Success(cleanFloatingNoise(rawValue))
    } catch (e: EvalFailure) {
      EvalResult.Error(e.errorMessage)
    } catch (_: Throwable) {
      EvalResult.Error("SYNTAX ERR")
    }
  }

  private fun autoCloseParens(expr: String): String {
    var openCount = 0
    for (ch in expr) {
      if (ch == '(') openCount++
      else if (ch == ')') openCount = (openCount - 1).coerceAtLeast(0)
    }
    return if (openCount > 0) expr + ")".repeat(openCount) else expr
  }

  private fun tokenize(input: String): List<Token> {
    val tokens = mutableListOf<Token>()
    var i = 0
    val n = input.length

    while (i < n) {
      val ch = input[i]
      when {
        ch.isWhitespace() || ch == ',' -> i++
        ch.isDigit() || ch == '.' -> {
          val start = i
          var hasDot = ch == '.'
          i++
          while (i < n && (input[i].isDigit() || (!hasDot && input[i] == '.'))) {
            if (input[i] == '.') hasDot = true
            i++
          }
          // Support scientific notation like 1.5E+12 or 1.5E-5
          if (i < n && (input[i] == 'E' || input[i] == 'e')) {
            val expPos = i
            var j = i + 1
            if (j < n && (input[j] == '+' || input[j] == '-')) j++
            val digitStart = j
            while (j < n && input[j].isDigit()) j++
            if (j > digitStart) {
              i = j
            } else {
              i = expPos
            }
          }
          val numVal = input.substring(start, i).toDoubleOrNull() ?: throw EvalFailure("SYNTAX ERR")
          tokens.add(Token.Num(numVal))
        }
        ch == '+' -> {
          tokens.add(Token.Op('+'))
          i++
        }
        ch == '-' || ch == '−' -> {
          tokens.add(Token.Op('-'))
          i++
        }
        ch == '*' || ch == '×' -> {
          tokens.add(Token.Op('*'))
          i++
        }
        ch == '/' || ch == '÷' -> {
          tokens.add(Token.Op('/'))
          i++
        }
        ch == '^' -> {
          tokens.add(Token.Op('^'))
          i++
        }
        ch == '(' -> {
          tokens.add(Token.LParen)
          i++
        }
        ch == ')' -> {
          tokens.add(Token.RParen)
          i++
        }
        ch == '%' -> {
          tokens.add(Token.Percent)
          i++
        }
        ch == '!' -> {
          tokens.add(Token.Factorial)
          i++
        }
        ch == 'π' -> {
          tokens.add(Token.Const("π"))
          i++
        }
        ch == '√' -> {
          tokens.add(Token.Func("sqrt"))
          i++
        }
        ch == '∛' -> {
          tokens.add(Token.Func("cbrt"))
          i++
        }
        ch.isLetter() -> {
          val start = i
          while (i < n && (input[i].isLetter() || input[i] == '⁻' || input[i] == '¹')) i++
          val word = input.substring(start, i)
          when (word.lowercase()) {
            "e" -> tokens.add(Token.Const("e"))
            "pi" -> tokens.add(Token.Const("π"))
            "sin", "cos", "tan",
            "asin", "acos", "atan",
            "sin⁻¹", "cos⁻¹", "tan⁻¹",
            "sinh", "cosh", "tanh",
            "ln", "log", "abs", "sqrt", "cbrt" -> tokens.add(Token.Func(word.lowercase()))
            else -> throw EvalFailure("SYNTAX ERR")
          }
        }
        else -> throw EvalFailure("SYNTAX ERR")
      }
    }
    return tokens
  }

  private fun insertImplicitMultiplication(tokens: List<Token>): List<Token> {
    if (tokens.size < 2) return tokens
    val result = ArrayList<Token>(tokens.size + 4)
    for (idx in tokens.indices) {
      val curr = tokens[idx]
      if (idx > 0) {
        val prev = tokens[idx - 1]
        val prevEndsValue =
          prev is Token.Num ||
            prev is Token.Const ||
            prev is Token.RParen ||
            prev is Token.Percent ||
            prev is Token.Factorial
        val currStartsValue =
          curr is Token.Num ||
            curr is Token.Const ||
            curr is Token.Func ||
            curr is Token.LParen
        if (prevEndsValue && currStartsValue) {
          result.add(Token.Op('*'))
        }
      }
      result.add(curr)
    }
    return result
  }

  private class Parser(
    private val tokens: List<Token>,
    private val angleMode: AngleMode,
  ) {
    private var pos = 0

    fun isAtEnd(): Boolean = pos >= tokens.size

    private fun peek(): Token? = tokens.getOrNull(pos)

    private fun consume(): Token = tokens[pos++]

    // expression := term (('+' | '-') term)*
    fun parseExpression(): Double {
      var left = parseTerm()
      while (true) {
        val next = peek()
        if (next is Token.Op && (next.symbol == '+' || next.symbol == '-')) {
          consume()
          val right = parseTerm()
          left = if (next.symbol == '+') left + right else left - right
        } else {
          break
        }
      }
      return left
    }

    // term := unary (('*' | '/') unary)*
    private fun parseTerm(): Double {
      var left = parseUnary()
      while (true) {
        val next = peek()
        if (next is Token.Op && (next.symbol == '*' || next.symbol == '/')) {
          consume()
          val right = parseUnary()
          left =
            if (next.symbol == '*') {
              left * right
            } else {
              if (right == 0.0) {
                if (left == 0.0) throw EvalFailure("ARE YOU GAY?")
                else throw EvalFailure("DIV BY 0")
              }
              left / right
            }
        } else {
          break
        }
      }
      return left
    }

    // unary := ('+' | '-') unary | power
    private fun parseUnary(): Double {
      val next = peek()
      if (next is Token.Op && next.symbol == '+') {
        consume()
        return parseUnary()
      }
      if (next is Token.Op && next.symbol == '-') {
        consume()
        return -parseUnary()
      }
      return parsePower()
    }

    // power := postfix ('^' unary)?  (right-associative, supports 2^-3)
    private fun parsePower(): Double {
      val base = parsePostfix()
      val next = peek()
      if (next is Token.Op && next.symbol == '^') {
        consume()
        val exponent = parseUnary()
        val res = base.pow(exponent)
        if (res.isNaN() || res.isInfinite()) throw EvalFailure("DOMAIN ERR")
        return res
      }
      return base
    }

    // postfix := primary ('%' | '!')*
    private fun parsePostfix(): Double {
      var value = parsePrimary()
      while (true) {
        when (peek()) {
          Token.Percent -> {
            consume()
            value /= 100.0
          }
          Token.Factorial -> {
            consume()
            value = computeFactorial(value)
          }
          else -> break
        }
      }
      return value
    }

    private fun parsePrimary(): Double {
      val token = peek() ?: throw EvalFailure("SYNTAX ERR")
      return when (token) {
        is Token.Num -> {
          consume()
          token.value
        }
        is Token.Const -> {
          consume()
          if (token.symbol == "π") PI else E
        }
        is Token.Func -> {
          consume()
          val arg =
            if (peek() == Token.LParen) {
              consume()
              val inner = parseExpression()
              if (peek() == Token.RParen) consume()
              inner
            } else {
              parseUnary()
            }
          applyFunction(token.name, arg)
        }
        Token.LParen -> {
          consume()
          val inner = parseExpression()
          if (peek() == Token.RParen) consume()
          inner
        }
        else -> throw EvalFailure("SYNTAX ERR")
      }
    }

    private fun applyFunction(name: String, arg: Double): Double {
      val toRad: (Double) -> Double = { x -> if (angleMode == AngleMode.DEG) Math.toRadians(x) else x }
      val fromRad: (Double) -> Double = { x -> if (angleMode == AngleMode.DEG) Math.toDegrees(x) else x }

      val result =
        when (name) {
          "sin" -> sin(toRad(arg))
          "cos" -> cos(toRad(arg))
          "tan" -> {
            val rad = toRad(arg)
            if (abs(cos(rad)) < 1e-12) throw EvalFailure("DOMAIN ERR")
            tan(rad)
          }
          "asin", "sin⁻¹" -> {
            if (arg < -1.0 || arg > 1.0) throw EvalFailure("DOMAIN ERR")
            fromRad(asin(arg))
          }
          "acos", "cos⁻¹" -> {
            if (arg < -1.0 || arg > 1.0) throw EvalFailure("DOMAIN ERR")
            fromRad(acos(arg))
          }
          "atan", "tan⁻¹" -> fromRad(atan(arg))
          "sinh" -> sinh(arg)
          "cosh" -> cosh(arg)
          "tanh" -> tanh(arg)
          "ln" -> {
            if (arg <= 0.0) throw EvalFailure("DOMAIN ERR")
            ln(arg)
          }
          "log" -> {
            if (arg <= 0.0) throw EvalFailure("DOMAIN ERR")
            log10(arg)
          }
          "sqrt" -> {
            if (arg < 0.0) throw EvalFailure("DOMAIN ERR")
            sqrt(arg)
          }
          "cbrt" -> cbrt(arg)
          "abs" -> abs(arg)
          else -> throw EvalFailure("SYNTAX ERR")
        }

      if (result.isNaN() || result.isInfinite()) throw EvalFailure("DOMAIN ERR")
      return result
    }

    private fun computeFactorial(value: Double): Double {
      if (value < 0.0 || value > 170.0 || value != round(value)) {
        throw EvalFailure("DOMAIN ERR")
      }
      var acc = 1.0
      val limit = value.toInt()
      for (k in 2..limit) {
        acc *= k
      }
      return acc
    }
  }

  private fun cleanFloatingNoise(value: Double): Double {
    if (abs(value) < 1e-12) return 0.0
    val scaled = value * 1e10
    if (abs(scaled) > Long.MAX_VALUE.toDouble() / 2.0) return value
    val rounded = round(scaled) / 1e10
    return if (rounded == -0.0) 0.0 else rounded
  }
}
