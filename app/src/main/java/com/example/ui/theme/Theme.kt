package com.example.ui.theme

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

object Rasio80Theme {
  val colors: RetroColors
    @Composable @ReadOnlyComposable get() = LocalRetroColors.current
}

@Composable
fun Rasio80Theme(
  content: @Composable () -> Unit,
) {
  CompositionLocalProvider(LocalRetroColors provides DefaultRetroColors) {
    MaterialTheme(
      colorScheme = RetroColorScheme,
      typography = RetroTypography,
      content = content,
    )
  }
}
