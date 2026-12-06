package com.example.vault

import com.example.calculator.CalcOperator
import com.example.calculator.CalculatorState
import com.example.calculator.RetroCalculatorEngine
import kotlin.math.abs

enum class VaultSectionIcon(val key: String) {
  PHOTOS("photos"),
  VIDEOS("videos"),
  DOCUMENTS("documents"),
  AUDIO("audio"),
  NOTES("notes"),
  OTHER("other"),
  CUSTOM("custom");

  companion object {
    fun fromKey(key: String?): VaultSectionIcon =
      entries.firstOrNull { it.key == key } ?: CUSTOM
  }
}

data class VaultSection(
  val id: String,
  val name: String,
  val iconType: VaultSectionIcon,
  val isDefault: Boolean,
  val order: Int,
)

data class VaultFileItem(
  val id: String,
  val sectionId: String,
  val name: String,
  val mimeType: String,
  val sizeBytes: Long,
  val createdAtMs: Long,
  val updatedAtMs: Long,
  val hasThumbnail: Boolean = false,
  val isNote: Boolean = false,
) {
  val isImage: Boolean
    get() = mimeType.startsWith("image/", ignoreCase = true)

  val isVideo: Boolean
    get() = mimeType.startsWith("video/", ignoreCase = true)

  val isAudio: Boolean
    get() = mimeType.startsWith("audio/", ignoreCase = true)

  val isPdf: Boolean
    get() = mimeType.equals("application/pdf", ignoreCase = true) ||
      name.endsWith(".pdf", ignoreCase = true)

  val isPlainTextDoc: Boolean
    get() = isNote ||
      mimeType.startsWith("text/", ignoreCase = true) ||
      mimeType.equals("application/json", ignoreCase = true) ||
      mimeType.equals("application/xml", ignoreCase = true) ||
      name.endsWith(".txt", ignoreCase = true) ||
      name.endsWith(".md", ignoreCase = true) ||
      name.endsWith(".json", ignoreCase = true) ||
      name.endsWith(".csv", ignoreCase = true) ||
      name.endsWith(".log", ignoreCase = true)
}

enum class VaultSortField(val label: String) {
  NAME("Name"),
  DATE("Date"),
  SIZE("Size"),
}

enum class VaultSortOrder {
  ASC,
  DESC,
}

enum class VaultAutoLockTimeout(val durationMs: Long, val label: String) {
  OFF(0L, "Off (App switch / Lock only)"),
  ONE_MIN(60_000L, "1 minute"),
  TWO_MIN(120_000L, "2 minutes"),
  FIVE_MIN(300_000L, "5 minutes"),
  TEN_MIN(600_000L, "10 minutes");

  companion object {
    fun fromDurationMs(ms: Long): VaultAutoLockTimeout =
      entries.firstOrNull { it.durationMs == ms } ?: OFF
  }
}

enum class VaultScreenPhase {
  HIDDEN,
  PASSCODE_GATE,
  UNLOCKED,
}

enum class VaultSubScreen {
  SECTIONS_GRID,
  SECTION_DETAIL,
  SETTINGS,
}

data class VaultStorageInfo(
  val vaultUsedBytes: Long = 0L,
  val deviceAvailableBytes: Long = 0L,
  val totalFiles: Int = 0,
  val storageWritable: Boolean = true,
  val storageWarning: String? = null,
)

data class VaultProgressState(
  val label: String,
  val current: Int,
  val total: Int,
) {
  val fraction: Float
    get() = if (total <= 0) 0f else (current.toFloat() / total.toFloat()).coerceIn(0f, 1f)
}

data class VaultTriggerConfig(
  val firstNumber: String = DEFAULT_FIRST_NUMBER,
  val operator: CalcOperator = CalcOperator.ADD,
  val secondNumber: String = DEFAULT_SECOND_NUMBER,
) {
  /**
   * Returns true ONLY when the pending calculator expression exactly matches
   * [firstNumber] [operator] [secondNumber]. Any other operator with the same numbers
   * (e.g. 25 - 357, 25 x 357, 25 / 357) returns false so it calculates normally.
   */
  fun matches(state: CalculatorState): Boolean {
    if (state.hasError || state.isCelebration) return false
    val expectedFirst = firstNumber.trim().toDoubleOrNull() ?: return false
    val expectedSecond = secondNumber.trim().toDoubleOrNull() ?: return false

    // Case 1: Standard mode (previousValue + operator + currentValue)
    if (state.scientificExpression.isEmpty()) {
      val prev = state.previousValue ?: return false
      val op = state.operator ?: return false
      if (state.waitingForNewValue) return false
      val curr = state.currentValue.toDoubleOrNull() ?: return false
      return op == operator &&
        numbersEqual(prev, expectedFirst) &&
        numbersEqual(curr, expectedSecond)
    }

    // Case 2: Simple binary expression entered in Scientific mode (e.g. "25+357")
    val expr = state.scientificExpression.replace(" ", "")
    val opChar = operator.symbol
    val opIndex = expr.indexOf(opChar)
    if (opIndex <= 0 || opIndex != expr.lastIndexOf(opChar)) return false
    val left = expr.substring(0, opIndex).toDoubleOrNull() ?: return false
    val right = expr.substring(opIndex + opChar.length).toDoubleOrNull() ?: return false
    return numbersEqual(left, expectedFirst) && numbersEqual(right, expectedSecond)
  }

  fun formattedPreview(): String =
    "${normalizeNumberDisplay(firstNumber)} ${operator.symbol} ${normalizeNumberDisplay(secondNumber)} ="

  private fun numbersEqual(a: Double, b: Double): Boolean = abs(a - b) < 1e-9

  private fun normalizeNumberDisplay(raw: String): String {
    val parsed = raw.trim().toDoubleOrNull() ?: return raw.trim()
    return RetroCalculatorEngine.doubleToCleanString(parsed)
  }

  companion object {
    const val DEFAULT_FIRST_NUMBER = "25"
    const val DEFAULT_SECOND_NUMBER = "357"

    fun operatorFromName(name: String?): CalcOperator =
      CalcOperator.entries.firstOrNull { it.name == name } ?: CalcOperator.ADD
  }
}

object VaultDefaults {
  const val DEFAULT_PASSCODE = "007"
  const val SECTION_PHOTOS = "sec_photos"
  const val SECTION_VIDEOS = "sec_videos"
  const val SECTION_DOCUMENTS = "sec_documents"
  const val SECTION_AUDIO = "sec_audio"
  const val SECTION_NOTES = "sec_notes"
  const val SECTION_OTHER = "sec_other"

  fun createDefaultSections(): List<VaultSection> =
    listOf(
      VaultSection(SECTION_PHOTOS, "Photos", VaultSectionIcon.PHOTOS, isDefault = true, order = 0),
      VaultSection(SECTION_VIDEOS, "Videos", VaultSectionIcon.VIDEOS, isDefault = true, order = 1),
      VaultSection(SECTION_DOCUMENTS, "Documents", VaultSectionIcon.DOCUMENTS, isDefault = true, order = 2),
      VaultSection(SECTION_AUDIO, "Audio", VaultSectionIcon.AUDIO, isDefault = true, order = 3),
      VaultSection(SECTION_NOTES, "Notes", VaultSectionIcon.NOTES, isDefault = true, order = 4),
      VaultSection(SECTION_OTHER, "Other files", VaultSectionIcon.OTHER, isDefault = true, order = 5),
    )
}
