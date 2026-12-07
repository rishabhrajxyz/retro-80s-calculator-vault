package com.example.ui.theme

import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf

private val RetroColorScheme =
  lightColorScheme(
    primary = DefaultRetroColors.equalsKey.faceTop,
    onPrimary = DefaultRetroColors.equalsKey.text,
    secondary = DefaultRetroColors.operatorKey.faceTop,
    onSecondary = DefaultRetroColors.operatorKey.text,
    tertiary = DefaultRetroColors.clearKey.faceTop,
    onTertiary = DefaultRetroColors.clearKey.text,
    background = DefaultRetroColors.casingMain,
    onBackground = DefaultRetroColors.brandInk,
    surface = DefaultRetroColors.casingLight,
    onSurface = DefaultRetroColors.brandInk,
    surfaceVariant = DefaultRetroColors.bezelBg,
    onSurfaceVariant = DefaultRetroColors.bezelLabel,
    error = DefaultRetroColors.statusError,
    outline = DefaultRetroColors.casingBorder,
  )

val LocalRetroColors = staticCompositionLocalOf { DefaultRetroColors }
val LocalHapticsEnabled = staticCompositionLocalOf { true }

fun View.performRetroHaptic(
  enabled: Boolean,
  feedbackConstant: Int = HapticFeedbackConstants.KEYBOARD_TAP,
) {
  if (enabled) {
    performHapticFeedback(feedbackConstant)
  }
}

object Rasio80Theme {
  val colors: RetroColors
    @Composable @ReadOnlyComposable get() = LocalRetroColors.current

  val hapticsEnabled: Boolean
    @Composable @ReadOnlyComposable get() = LocalHapticsEnabled.current
}

@Composable
fun Rasio80Theme(
  displayTheme: RetroDisplayTheme = RetroDisplayTheme.VFD_GREEN,
  hapticsEnabled: Boolean = true,
  content: @Composable () -> Unit,
) {
  val activeColors = retroColorsFor(displayTheme)
  CompositionLocalProvider(
    LocalRetroColors provides activeColors,
    LocalHapticsEnabled provides hapticsEnabled,
  ) {
    MaterialTheme(
      colorScheme = RetroColorScheme,
      typography = RetroTypography,
      content = content,
    )
  }
}
