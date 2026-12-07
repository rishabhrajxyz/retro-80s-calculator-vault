package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

@Immutable
data class KeyCapColors(
  val faceTop: Color,
  val faceBottom: Color,
  val skirt: Color,
  val text: Color,
  val topHighlight: Color,
  val border: Color,
)

@Immutable
data class RetroColors(
  val deskDark: Color,
  val deskGlow: Color,
  val deskGridLine: Color,
  val casingLight: Color,
  val casingMain: Color,
  val casingDark: Color,
  val casingBorder: Color,
  val casingHighlight: Color,
  val casingShadow: Color,
  val brandInk: Color,
  val brandSubtle: Color,
  val modelBadgeBg: Color,
  val modelBadgeText: Color,
  val toggleBg: Color,
  val toggleBorder: Color,
  val toggleText: Color,
  val ledOn: Color,
  val ledOnGlow: Color,
  val ledOff: Color,
  val solarCellDark: Color,
  val solarCellDivider: Color,
  val solarBorder: Color,
  val solarHighlight: Color,
  val stripeRed: Color,
  val stripeOrange: Color,
  val stripeYellow: Color,
  val stripeCyan: Color,
  val bezelBg: Color,
  val bezelBorder: Color,
  val bezelLabel: Color,
  val statusReady: Color,
  val statusError: Color,
  val vfdCenter: Color,
  val vfdEdge: Color,
  val vfdGlowGreen: Color,
  val vfdTextBloom: Color,
  val vfdDimSegment: Color,
  val vfdBadgeBorder: Color,
  val vfdScanline: Color,
  val vfdInnerShadow: Color,
  val vfdRimGlow: Color,
  val speakerSlotDark: Color,
  val speakerSlotHighlight: Color,
  val numberKey: KeyCapColors,
  val operatorKey: KeyCapColors,
  val clearKey: KeyCapColors,
  val equalsKey: KeyCapColors,
  val scientificKey: KeyCapColors,
  val scientificActiveKey: KeyCapColors,
  val pulseGridLine: Color,
  val pulseBlueBg: Color,
  val pulseBlueCore: Color,
  val pulseBlueGlow: Color,
  val pulseGreenBg: Color,
  val pulseGreenCore: Color,
  val pulseGreenGlow: Color,
  val pulseRedBg: Color,
  val pulseRedCore: Color,
  val pulseRedGlow: Color,
)

val DefaultRetroColors =
  RetroColors(
    deskDark = Color(0xFF16151A),
    deskGlow = Color(0xFF2C2838),
    deskGridLine = Color(0x08FFFFFF),
    casingLight = Color(0xFFE4DFD3),
    casingMain = Color(0xFFD5CFC0),
    casingDark = Color(0xFFB5AE9E),
    casingBorder = Color(0xFF8C8576),
    casingHighlight = Color(0xCCFFFFFF),
    casingShadow = Color(0x40000000),
    brandInk = Color(0xFF292524),
    brandSubtle = Color(0xFF57534E),
    modelBadgeBg = Color(0xFF292524),
    modelBadgeText = Color(0xFFFBBF24),
    toggleBg = Color(0xCCD6D3D1),
    toggleBorder = Color(0xFFA8A29E),
    toggleText = Color(0xFF44403C),
    ledOn = Color(0xFF10B981),
    ledOnGlow = Color(0x8810B981),
    ledOff = Color(0xFF78716C),
    solarCellDark = Color(0xFF2A1D1D),
    solarCellDivider = Color(0xFF473532),
    solarBorder = Color(0xFF57534E),
    solarHighlight = Color(0x80FFFFFF),
    stripeRed = Color(0xFFFF2A55),
    stripeOrange = Color(0xFFFF7B00),
    stripeYellow = Color(0xFFFFD500),
    stripeCyan = Color(0xFF00D2FF),
    bezelBg = Color(0xFF232528),
    bezelBorder = Color(0xFF57534E),
    bezelLabel = Color(0xFFA8A29E),
    statusReady = Color(0xFF34D399),
    statusError = Color(0xFFF43F5E),
    vfdCenter = Color(0xFF132B1C),
    vfdEdge = Color(0xFF07110B),
    vfdGlowGreen = Color(0xFF39FF14),
    vfdTextBloom = Color(0xA639FF14),
    vfdDimSegment = Color(0x1239FF14),
    vfdBadgeBorder = Color(0x6610B981),
    vfdScanline = Color(0x38000000),
    vfdInnerShadow = Color(0xD9000000),
    vfdRimGlow = Color(0x5939FF14),
    speakerSlotDark = Color(0xFF2B2925),
    speakerSlotHighlight = Color(0x99FFFFFF),
    numberKey =
      KeyCapColors(
        faceTop = Color(0xFFF7F5F0),
        faceBottom = Color(0xFFE2DDD2),
        skirt = Color(0xFF8E887A),
        text = Color(0xFF1F2124),
        topHighlight = Color(0xFFFFFFFF),
        border = Color(0xA6000000),
      ),
    operatorKey =
      KeyCapColors(
        faceTop = Color(0xFF4B5057),
        faceBottom = Color(0xFF32363B),
        skirt = Color(0xFF1B1D20),
        text = Color(0xFFF4F1EA),
        topHighlight = Color(0x40FFFFFF),
        border = Color(0xA6000000),
      ),
    clearKey =
      KeyCapColors(
        faceTop = Color(0xFFE85D35),
        faceBottom = Color(0xFFC4411D),
        skirt = Color(0xFF7A230B),
        text = Color(0xFFFFFFFF),
        topHighlight = Color(0x66FFFFFF),
        border = Color(0xA6000000),
      ),
    equalsKey =
      KeyCapColors(
        faceTop = Color(0xFFF5B82E),
        faceBottom = Color(0xFFD49415),
        skirt = Color(0xFF805606),
        text = Color(0xFF1A1814),
        topHighlight = Color(0x8CFFFFFF),
        border = Color(0xA6000000),
      ),
    scientificKey =
      KeyCapColors(
        faceTop = Color(0xFF394456),
        faceBottom = Color(0xFF262E3C),
        skirt = Color(0xFF141821),
        text = Color(0xFFECEAE4),
        topHighlight = Color(0x45FFFFFF),
        border = Color(0xB3000000),
      ),
    scientificActiveKey =
      KeyCapColors(
        faceTop = Color(0xFF0F766E),
        faceBottom = Color(0xFF115E59),
        skirt = Color(0xFF0A3A37),
        text = Color(0xFF39FF14),
        topHighlight = Color(0x66FFFFFF),
        border = Color(0xB3000000),
      ),
    pulseGridLine = Color(0x2E39FF14),
    pulseBlueBg = Color(0xFF050E18),
    pulseBlueCore = Color(0xFF4AF2FF),
    pulseBlueGlow = Color(0xFF0099FF),
    pulseGreenBg = Color(0xFF041408),
    pulseGreenCore = Color(0xFF39FF14),
    pulseGreenGlow = Color(0xFF00E676),
    pulseRedBg = Color(0xFF190609),
    pulseRedCore = Color(0xFFFF4D6D),
    pulseRedGlow = Color(0xFFFF1744),
  )

enum class RetroDisplayTheme(
  val id: Int,
  val shortLabel: String,
  val displayName: String,
  val previewDot: Color,
) {
  VFD_GREEN(
    id = 0,
    shortLabel = "VFD",
    displayName = "80s Green VFD",
    previewDot = Color(0xFF39FF14),
  ),
  AMBER_CRT(
    id = 1,
    shortLabel = "AMBER",
    displayName = "Amber CRT",
    previewDot = Color(0xFFFFB000),
  ),
  CYAN_VFD(
    id = 2,
    shortLabel = "CYAN",
    displayName = "Cyber Cyan VFD",
    previewDot = Color(0xFF00F0FF),
  ),
  RETRO_LCD(
    id = 3,
    shortLabel = "LCD",
    displayName = "Vintage Olive LCD",
    previewDot = Color(0xFF9CAF72),
  );

  fun next(): RetroDisplayTheme = entries[(ordinal + 1) % entries.size]

  companion object {
    fun fromId(id: Int): RetroDisplayTheme = entries.firstOrNull { it.id == id } ?: VFD_GREEN
  }
}

val AmberCrtRetroColors =
  DefaultRetroColors.copy(
    statusReady = Color(0xFFFFC145),
    vfdCenter = Color(0xFF281906),
    vfdEdge = Color(0xFF0E0801),
    vfdGlowGreen = Color(0xFFFFB000),
    vfdTextBloom = Color(0xA6FF9800),
    vfdDimSegment = Color(0x16FFB000),
    vfdBadgeBorder = Color(0x77FFB000),
    vfdRimGlow = Color(0x66FFB000),
    scientificActiveKey =
      DefaultRetroColors.scientificActiveKey.copy(
        faceTop = Color(0xFF78350F),
        faceBottom = Color(0xFF5C280B),
        skirt = Color(0xFF381705),
        text = Color(0xFFFFCA3A),
      ),
  )

val CyanVfdRetroColors =
  DefaultRetroColors.copy(
    statusReady = Color(0xFF38BDF8),
    vfdCenter = Color(0xFF082730),
    vfdEdge = Color(0xFF030F14),
    vfdGlowGreen = Color(0xFF00F0FF),
    vfdTextBloom = Color(0xA600D8FF),
    vfdDimSegment = Color(0x1400F0FF),
    vfdBadgeBorder = Color(0x6600E5FF),
    vfdRimGlow = Color(0x6600F0FF),
    scientificActiveKey =
      DefaultRetroColors.scientificActiveKey.copy(
        faceTop = Color(0xFF0E4F6E),
        faceBottom = Color(0xFF0A3950),
        skirt = Color(0xFF062130),
        text = Color(0xFF00F0FF),
      ),
  )

val VintageLcdRetroColors =
  DefaultRetroColors.copy(
    statusReady = Color(0xFF84CC16),
    vfdCenter = Color(0xFFAAB984),
    vfdEdge = Color(0xFF8C9C67),
    vfdGlowGreen = Color(0xFF1A2413),
    vfdTextBloom = Color(0x22000000),
    vfdDimSegment = Color(0x1C1A2413),
    vfdBadgeBorder = Color(0x881A2413),
    vfdScanline = Color(0x12000000),
    vfdInnerShadow = Color(0x55000000),
    vfdRimGlow = Color(0x665B6940),
    scientificActiveKey =
      DefaultRetroColors.scientificActiveKey.copy(
        faceTop = Color(0xFF4D5D36),
        faceBottom = Color(0xFF3A4728),
        skirt = Color(0xFF232B17),
        text = Color(0xFFD9F0A3),
      ),
  )

fun retroColorsFor(theme: RetroDisplayTheme): RetroColors =
  when (theme) {
    RetroDisplayTheme.VFD_GREEN -> DefaultRetroColors
    RetroDisplayTheme.AMBER_CRT -> AmberCrtRetroColors
    RetroDisplayTheme.CYAN_VFD -> CyanVfdRetroColors
    RetroDisplayTheme.RETRO_LCD -> VintageLcdRetroColors
  }

