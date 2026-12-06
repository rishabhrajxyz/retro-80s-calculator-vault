package com.example.ui.layout

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Container-based Material 3 Window Size Class width tiers.
 * Responds dynamically to tablets, foldables, multi-window split-screen, and ChromeOS resizing.
 */
enum class WindowWidthTier {
  /** Phones in portrait or narrow split-screen windows (< 600dp). */
  COMPACT,

  /** Tablets in portrait and unfolded foldables (600dp ..< 840dp). */
  MEDIUM,

  /** Tablets in landscape, large tablets, and desktop windows (>= 840dp). */
  EXPANDED,
}

/**
 * Container-based Material 3 Window Size Class height tiers.
 */
enum class WindowHeightTier {
  /** Phones in landscape (< 480dp). */
  COMPACT,

  /** Phones in portrait and tablets in landscape (480dp ..< 900dp). */
  MEDIUM,

  /** Tablets in portrait (>= 900dp). */
  EXPANDED,
}

/**
 * Visual proportion tier for 3D mechanical retro keycaps.
 */
enum class KeyScale {
  COMPACT,
  STANDARD,
  TABLET,
}

/**
 * High-level layout profile for the calculator screen.
 */
enum class CalculatorLayoutMode {
  PHONE_PORTRAIT,
  PHONE_LANDSCAPE,
  TABLET,
}

data class RetroWindowMetrics(
  val maxWidth: Dp,
  val maxHeight: Dp,
  val widthTier: WindowWidthTier,
  val heightTier: WindowHeightTier,
) {
  /** True for both tablet portrait (Medium/Expanded width + Expanded height) and tablet landscape. */
  val isTablet: Boolean
    get() = widthTier != WindowWidthTier.COMPACT && heightTier != WindowHeightTier.COMPACT

  /** True for wide landscape tablets and large desktop windows (>= 840dp wide, >= 480dp tall). */
  val isExpandedTablet: Boolean
    get() = widthTier == WindowWidthTier.EXPANDED && heightTier != WindowHeightTier.COMPACT

  /** True when held vertically on a tablet. */
  val isTabletPortrait: Boolean
    get() = isTablet && maxHeight > maxWidth

  /** True on phones in landscape where vertical height is tightly constrained (< 480dp). */
  val isCompactHeight: Boolean
    get() = heightTier == WindowHeightTier.COMPACT

  val calculatorLayoutMode: CalculatorLayoutMode
    get() =
      when {
        isTablet -> CalculatorLayoutMode.TABLET
        isCompactHeight || maxWidth >= 560.dp -> CalculatorLayoutMode.PHONE_LANDSCAPE
        else -> CalculatorLayoutMode.PHONE_PORTRAIT
      }

  val keyScale: KeyScale
    get() =
      when {
        isTablet -> KeyScale.TABLET
        isCompactHeight -> KeyScale.COMPACT
        else -> KeyScale.STANDARD
      }

  companion object {
    fun from(maxWidth: Dp, maxHeight: Dp): RetroWindowMetrics {
      val widthTier =
        when {
          maxWidth >= 840.dp -> WindowWidthTier.EXPANDED
          maxWidth >= 600.dp -> WindowWidthTier.MEDIUM
          else -> WindowWidthTier.COMPACT
        }
      val heightTier =
        when {
          maxHeight >= 900.dp -> WindowHeightTier.EXPANDED
          maxHeight >= 480.dp -> WindowHeightTier.MEDIUM
          else -> WindowHeightTier.COMPACT
        }
      return RetroWindowMetrics(
        maxWidth = maxWidth,
        maxHeight = maxHeight,
        widthTier = widthTier,
        heightTier = heightTier,
      )
    }
  }
}
