package com.example.ui.components

import android.view.HapticFeedbackConstants
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.audio.RetroSoundEffect
import com.example.calculator.AngleMode
import com.example.calculator.CalcOperator
import com.example.ui.theme.Rasio80Theme
import com.example.ui.theme.RetroDisplayTheme
import com.example.ui.theme.Vt323FontFamily
import com.example.ui.theme.performRetroHaptic

@Composable
fun VfdDisplay(
  formattedValue: String,
  historyText: String,
  lastCalculatedResult: String?,
  activeOperator: CalcOperator?,
  hasError: Boolean,
  activeSoundEffect: RetroSoundEffect,
  onRecallLastResult: () -> Unit,
  onCycleSoundEffect: () -> Unit,
  modifier: Modifier = Modifier,
  displayTheme: RetroDisplayTheme = RetroDisplayTheme.VFD_GREEN,
  onCycleDisplayTheme: () -> Unit = {},
  angleMode: AngleMode? = null,
  screenHeight: Dp = 112.dp,
  isTablet: Boolean = false,
) {
  val colors = Rasio80Theme.colors
  val hapticsEnabled = Rasio80Theme.hapticsEnabled
  val view = LocalView.current
  val bezelShape = RoundedCornerShape(if (isTablet) 18.dp else 14.dp)
  val screenShape = RoundedCornerShape(if (isTablet) 10.dp else 8.dp)

  val errorPulseTransition = rememberInfiniteTransition(label = "error_pulse")
  val errorAlpha by
    errorPulseTransition.animateFloat(
      initialValue = 1f,
      targetValue = 0.28f,
      animationSpec =
        infiniteRepeatable(
          animation = tween(durationMillis = 520),
          repeatMode = RepeatMode.Reverse,
        ),
      label = "error_alpha",
    )

  val opBadgeAlpha by
    animateFloatAsState(
      targetValue = if (activeOperator != null) 1f else 0f,
      animationSpec = tween(durationMillis = 150),
      label = "op_badge_alpha",
    )

  val displayDescription = stringResource(R.string.cd_display_readout, formattedValue)

  Column(
    modifier =
      modifier
        .fillMaxWidth()
        .clip(bezelShape)
        .background(colors.bezelBg)
        .border(width = 2.dp, color = colors.bezelBorder, shape = bezelShape)
        .padding(
          horizontal = if (isTablet) 18.dp else 14.dp,
          vertical = if (isTablet) 14.dp else 12.dp,
        ),
  ) {
    // Bezel Status Header: Active 80s/90s SFX Mode + 80s Display Theme switcher + READY/ERR
    val sfxBadgeCd = stringResource(R.string.cd_cycle_sound_effect, activeSoundEffect.displayName)
    val themeBadgeCd = stringResource(R.string.cd_cycle_display_theme, displayTheme.displayName)
    Row(
      modifier = Modifier.fillMaxWidth().padding(start = 2.dp, end = 2.dp, bottom = 6.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Box(
          modifier =
            Modifier
              .clip(RoundedCornerShape(4.dp))
              .border(width = 1.dp, color = colors.bezelBorder, shape = RoundedCornerShape(4.dp))
              .testTag("sfx_mode_button")
              .semantics { contentDescription = sfxBadgeCd }
              .clickable(
                role = Role.Button,
                onClick = {
                  view.performRetroHaptic(hapticsEnabled, HapticFeedbackConstants.KEYBOARD_TAP)
                  onCycleSoundEffect()
                },
              )
              .padding(horizontal = 6.dp, vertical = 2.dp),
        ) {
          Text(
            text =
              stringResource(
                R.string.sfx_badge_label,
                activeSoundEffect.id + 1,
                activeSoundEffect.displayName,
              ),
            style = MaterialTheme.typography.labelSmall,
            color = colors.modelBadgeText,
          )
        }

        Row(
          modifier =
            Modifier
              .clip(RoundedCornerShape(4.dp))
              .border(width = 1.dp, color = colors.vfdBadgeBorder, shape = RoundedCornerShape(4.dp))
              .testTag("display_theme_button")
              .semantics { contentDescription = themeBadgeCd }
              .clickable(
                role = Role.Button,
                onClick = {
                  view.performRetroHaptic(hapticsEnabled, HapticFeedbackConstants.KEYBOARD_TAP)
                  onCycleDisplayTheme()
                },
              )
              .padding(horizontal = 6.dp, vertical = 2.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          Box(
            modifier =
              Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(displayTheme.previewDot),
          )
          Text(
            text = stringResource(R.string.display_theme_badge, displayTheme.shortLabel),
            style = MaterialTheme.typography.labelSmall,
            color = colors.bezelLabel,
          )
        }
      }
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        if (angleMode != null) {
          Text(
            text = angleMode.name,
            style = MaterialTheme.typography.labelSmall,
            color = colors.vfdGlowGreen,
            modifier =
              Modifier
                .clip(RoundedCornerShape(3.dp))
                .border(width = 1.dp, color = colors.vfdBadgeBorder, shape = RoundedCornerShape(3.dp))
                .padding(horizontal = 5.dp, vertical = 1.dp)
                .testTag("angle_mode_indicator"),
          )
        }
        Text(
          text = stringResource(if (hasError) R.string.status_err else R.string.status_ready),
          style = MaterialTheme.typography.labelSmall,
          color = if (hasError) colors.statusError else colors.statusReady,
          modifier =
            Modifier
              .testTag("status_indicator")
              .alpha(if (hasError) errorAlpha else 1f),
        )
      }
    }

    // Glowing Green VFD Screen Window
    Box(
      modifier =
        Modifier
          .fillMaxWidth()
          .height(screenHeight)
          .clip(screenShape)
          .background(
            brush =
              Brush.radialGradient(
                colors = listOf(colors.vfdCenter, colors.vfdEdge),
              )
          )
          .border(width = 1.dp, color = colors.vfdRimGlow, shape = screenShape)
          .semantics { contentDescription = displayDescription },
    ) {
      // Subtle unlit ghosted VFD segments behind the live digits
      Box(
        modifier =
          Modifier
            .fillMaxSize()
            .padding(
              horizontal = if (isTablet) 18.dp else 14.dp,
              vertical = if (isTablet) 12.dp else 10.dp,
            ),
        contentAlignment = Alignment.BottomEnd,
      ) {
        Text(
          text = if (isTablet) "8888888888888888" else "888888888888",
          style =
            TextStyle(
              fontFamily = Vt323FontFamily,
              fontSize = computeMainFontSize(formattedValue, isTablet),
              letterSpacing = 2.sp,
              color = colors.vfdDimSegment,
            ),
          maxLines = 1,
          softWrap = false,
        )
      }

      // Live VFD Readout Content
      Column(
        modifier =
          Modifier
            .fillMaxSize()
            .padding(
              horizontal = if (isTablet) 18.dp else 14.dp,
              vertical = if (isTablet) 12.dp else 10.dp,
            ),
        verticalArrangement = Arrangement.SpaceBetween,
        horizontalAlignment = Alignment.End,
      ) {
        // Top row: Active Operator & Pending History on left, Last Calculated Result in upper-right corner
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(
            modifier = Modifier.weight(1f, fill = false),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Box(
              modifier =
                Modifier
                  .alpha(opBadgeAlpha)
                  .border(
                    width = 1.dp,
                    color = colors.vfdBadgeBorder,
                    shape = RoundedCornerShape(4.dp),
                  )
                  .padding(horizontal = 6.dp, vertical = 1.dp),
              contentAlignment = Alignment.Center,
            ) {
              Text(
                text = activeOperator?.symbol ?: "OP",
                style =
                  TextStyle(
                    fontFamily = Vt323FontFamily,
                    fontSize = if (isTablet) 19.sp else 15.sp,
                    color = colors.vfdGlowGreen,
                    shadow = Shadow(color = colors.vfdTextBloom, blurRadius = 8f),
                  ),
                modifier = Modifier.testTag("operator_badge"),
              )
            }

            if (historyText.isNotEmpty()) {
              Text(
                text = historyText,
                style =
                  TextStyle(
                    fontFamily = Vt323FontFamily,
                    fontSize = if (isTablet) 24.sp else 19.sp,
                    letterSpacing = 1.sp,
                    color = colors.vfdGlowGreen.copy(alpha = 0.72f),
                    shadow = Shadow(color = colors.vfdTextBloom, blurRadius = 8f),
                  ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.testTag("history_display"),
              )
            }
          }

          if (lastCalculatedResult != null) {
            val recallCd = stringResource(R.string.cd_recall_last_result, lastCalculatedResult)
            Text(
              text = stringResource(R.string.vfd_last_result, lastCalculatedResult),
              style =
                TextStyle(
                  fontFamily = Vt323FontFamily,
                  fontSize = if (isTablet) 25.sp else 20.sp,
                  letterSpacing = 1.sp,
                  color = colors.vfdGlowGreen.copy(alpha = 0.88f),
                  shadow = Shadow(color = colors.vfdTextBloom, blurRadius = 8f),
                ),
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              textAlign = TextAlign.End,
              modifier =
                Modifier
                  .padding(start = 10.dp)
                  .clip(RoundedCornerShape(4.dp))
                  .testTag("last_result_display")
                  .semantics { contentDescription = recallCd }
                  .clickable(
                    role = Role.Button,
                    onClick = {
                      view.performRetroHaptic(hapticsEnabled, HapticFeedbackConstants.KEYBOARD_TAP)
                      onRecallLastResult()
                    },
                  )
                  .padding(horizontal = 4.dp, vertical = 1.dp),
            )
          }
        }

        // Main Digital Readout
        val mainFontSize = computeMainFontSize(formattedValue, isTablet)
        Text(
          text = formattedValue,
          style =
            TextStyle(
              fontFamily = Vt323FontFamily,
              fontSize = mainFontSize,
              lineHeight = mainFontSize,
              letterSpacing =
                when {
                  formattedValue.length > 20 -> 0.4.sp
                  formattedValue.length > 16 -> 0.8.sp
                  else -> 2.sp
                },
              color = colors.vfdGlowGreen,
              shadow = Shadow(color = colors.vfdTextBloom, blurRadius = if (isTablet) 16f else 14f),
            ),
          maxLines = 1,
          softWrap = false,
          overflow = TextOverflow.Ellipsis,
          textAlign = TextAlign.End,
          modifier = Modifier.fillMaxWidth().testTag("main_display"),
        )
      }

      // Authentic CRT / VFD Scanlines & Recessed Glass Shadow Overlay
      Canvas(modifier = Modifier.fillMaxSize()) {
        val stepPx = 4.dp.toPx()
        val lineHeightPx = 2.dp.toPx()
        var y = stepPx * 0.5f
        while (y < size.height) {
          drawRect(
            color = colors.vfdScanline,
            topLeft = Offset(0f, y),
            size = Size(size.width, lineHeightPx),
          )
          y += stepPx
        }

        // Top inset shadow from bezel overhang
        drawRect(
          brush =
            Brush.verticalGradient(
              colors = listOf(colors.vfdInnerShadow, Color.Transparent),
              startY = 0f,
              endY = 14.dp.toPx(),
            ),
          size = Size(size.width, 14.dp.toPx()),
        )

        // Subtle inner edge vignette stroke
        val cornerPx = 8.dp.toPx()
        drawRoundRect(
          color = Color(0x55000000),
          cornerRadius = CornerRadius(cornerPx, cornerPx),
          style = Stroke(width = 3.dp.toPx()),
        )
      }
    }
  }
}

private fun computeMainFontSize(displayText: String, isTablet: Boolean) =
  if (isTablet) {
    when {
      displayText.length <= 12 -> 72.sp
      displayText.length <= 16 -> 58.sp
      displayText.length <= 20 -> 44.sp
      displayText.length <= 24 -> 36.sp
      else -> 30.sp
    }
  } else {
    when {
      displayText.length <= 10 -> 54.sp
      displayText.length <= 13 -> 44.sp
      displayText.length <= 16 -> 34.sp
      displayText.length <= 19 -> 28.sp
      displayText.length <= 21 -> 24.sp
      displayText.length <= 23 -> 21.sp
      else -> 19.sp
    }
  }
