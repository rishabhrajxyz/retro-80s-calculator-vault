package com.example.vault.ui

import androidx.compose.ui.graphics.Color
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Clean modern dark privacy palette scoped strictly to the Hidden Vault UI.
 * Never affects the 1980s RASIO-80* calculator theme.
 */
object VaultPalette {
  val Background = Color(0xFF0B0E14)
  val Surface = Color(0xFF141923)
  val SurfaceElevated = Color(0xFF1C2331)
  val SurfaceHighlight = Color(0xFF232C3E)
  val Border = Color(0xFF283347)
  val Accent = Color(0xFF10B981)        // Emerald privacy accent
  val AccentSoft = Color(0x2210B981)
  val Secondary = Color(0xFF38BDF8)     // Crisp cyan secondary accent
  val Warning = Color(0xFFF59E0B)
  val WarningSoft = Color(0x24F59E0B)
  val Danger = Color(0xFFEF4444)
  val DangerSoft = Color(0x24EF4444)
  val TextPrimary = Color(0xFFF1F5F9)
  val TextSecondary = Color(0xFF94A3B8)
  val TextMuted = Color(0xFF64748B)
}

fun formatByteSize(bytes: Long): String {
  if (bytes < 1024L) return "$bytes B"
  val kb = bytes / 1024.0
  if (kb < 1024.0) return String.format(Locale.US, "%.1f KB", kb)
  val mb = kb / 1024.0
  if (mb < 1024.0) return String.format(Locale.US, "%.1f MB", mb)
  val gb = mb / 1024.0
  return String.format(Locale.US, "%.2f GB", gb)
}

fun formatTimestamp(ms: Long): String {
  val fmt = SimpleDateFormat("MMM d, yyyy", Locale.US)
  return fmt.format(Date(ms))
}
