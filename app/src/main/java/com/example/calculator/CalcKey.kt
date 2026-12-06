package com.example.calculator

enum class CalcOperator(val symbol: String, val key: CalcKey) {
  ADD("+", CalcKey.ADD),
  SUBTRACT("−", CalcKey.SUBTRACT),
  MULTIPLY("×", CalcKey.MULTIPLY),
  DIVIDE("÷", CalcKey.DIVIDE),
}

enum class AngleMode(val label: String) {
  DEG("Deg"),
  RAD("Rad");

  fun toggle(): AngleMode = if (this == DEG) RAD else DEG
}

enum class KeyVariant {
  NUMBER,
  OPERATOR,
  CLEAR,
  EQUALS,
  SCIENTIFIC,
  SCIENTIFIC_ACTIVE,
}

enum class CalcKey(
  val label: String,
  val testTag: String,
  val variant: KeyVariant,
  val frequencyHz: Double,
  val toneDurationSec: Double = 0.32,
) {
  CLEAR("AC", "key_clear", KeyVariant.CLEAR, 220.00),
  BACKSPACE("DEL", "key_backspace", KeyVariant.CLEAR, 246.94),
  PERCENT("%", "key_percent", KeyVariant.OPERATOR, 1318.51),
  DIVIDE("÷", "key_divide", KeyVariant.OPERATOR, 1174.66),

  SEVEN("7", "key_7", KeyVariant.NUMBER, 659.25),
  EIGHT("8", "key_8", KeyVariant.NUMBER, 698.46),
  NINE("9", "key_9", KeyVariant.NUMBER, 783.99),
  MULTIPLY("×", "key_multiply", KeyVariant.OPERATOR, 1046.50),

  FOUR("4", "key_4", KeyVariant.NUMBER, 493.88),
  FIVE("5", "key_5", KeyVariant.NUMBER, 523.25),
  SIX("6", "key_6", KeyVariant.NUMBER, 587.33),
  SUBTRACT("−", "key_subtract", KeyVariant.OPERATOR, 987.77),

  ONE("1", "key_1", KeyVariant.NUMBER, 349.23),
  TWO("2", "key_2", KeyVariant.NUMBER, 392.00),
  THREE("3", "key_3", KeyVariant.NUMBER, 440.00),
  ADD("+", "key_add", KeyVariant.OPERATOR, 880.00),

  SIGN("+/−", "key_sign", KeyVariant.NUMBER, 329.63),
  PARENS("( )", "key_parens", KeyVariant.NUMBER, 311.13),
  ZERO("0", "key_0", KeyVariant.NUMBER, 261.63),
  DECIMAL(".", "key_decimal", KeyVariant.NUMBER, 293.66),
  EQUALS("=", "key_equals", KeyVariant.EQUALS, 1567.98, toneDurationSec = 0.45),

  // Scientific keys (Primary & Secondary 2nd page)
  SECOND_TOGGLE("⇄", "key_sci_second", KeyVariant.SCIENTIFIC, 554.37),
  ANGLE_MODE("Rad", "key_sci_angle", KeyVariant.SCIENTIFIC, 622.25),
  SQRT("√", "key_sci_sqrt", KeyVariant.SCIENTIFIC, 739.99),
  ABS("|x|", "key_sci_abs", KeyVariant.SCIENTIFIC, 830.61),
  SIN("sin", "key_sci_sin", KeyVariant.SCIENTIFIC, 466.16),
  COS("cos", "key_sci_cos", KeyVariant.SCIENTIFIC, 523.25),
  TAN("tan", "key_sci_tan", KeyVariant.SCIENTIFIC, 587.33),
  PI("π", "key_sci_pi", KeyVariant.SCIENTIFIC, 659.25),
  LN("ln", "key_sci_ln", KeyVariant.SCIENTIFIC, 415.30),
  LOG("log", "key_sci_log", KeyVariant.SCIENTIFIC, 440.00),
  RECIPROCAL("1/x", "key_sci_reciprocal", KeyVariant.SCIENTIFIC, 493.88),
  EULER("e", "key_sci_euler", KeyVariant.SCIENTIFIC, 554.37),
  EXP_E("eˣ", "key_sci_exp_e", KeyVariant.SCIENTIFIC, 369.99),
  SQUARE("x²", "key_sci_square", KeyVariant.SCIENTIFIC, 392.00),
  POWER("xʸ", "key_sci_power", KeyVariant.SCIENTIFIC, 440.00),

  // Secondary (⇄) scientific functions
  ASIN("sin⁻¹", "key_sci_asin", KeyVariant.SCIENTIFIC, 466.16),
  ACOS("cos⁻¹", "key_sci_acos", KeyVariant.SCIENTIFIC, 523.25),
  ATAN("tan⁻¹", "key_sci_atan", KeyVariant.SCIENTIFIC, 587.33),
  SINH("sinh", "key_sci_sinh", KeyVariant.SCIENTIFIC, 415.30),
  COSH("cosh", "key_sci_cosh", KeyVariant.SCIENTIFIC, 440.00),
  TANH("tanh", "key_sci_tanh", KeyVariant.SCIENTIFIC, 493.88),
  CUBE_ROOT("∛", "key_sci_cbrt", KeyVariant.SCIENTIFIC, 739.99),
  FACTORIAL("x!", "key_sci_factorial", KeyVariant.SCIENTIFIC, 830.61),
  TWO_POW("2ˣ", "key_sci_two_pow", KeyVariant.SCIENTIFIC, 369.99),
  CUBE("x³", "key_sci_cube", KeyVariant.SCIENTIFIC, 392.00),
  TEN_POW("10ˣ", "key_sci_ten_pow", KeyVariant.SCIENTIFIC, 440.00),

  // Converter navigation keys (also reuse synthesizer tones)
  NAV_UP("↑", "key_conv_up", KeyVariant.EQUALS, 783.99),
  NAV_DOWN("↓", "key_conv_down", KeyVariant.EQUALS, 523.25),

  ERROR("ERR", "key_error", KeyVariant.CLEAR, 130.81, toneDurationSec = 0.50),
}
