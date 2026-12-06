package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.calculator.PulseWaveMode
import com.example.ui.theme.Rasio80Theme
import kotlin.math.abs

/**
 * Continuously scrolling 1980s CRT oscilloscope / ECG pulse monitor embedded in the header
 * pulse slot (portrait phones and tablets):
 * - IDLE_BLUE: Smooth cyan-blue double-peak pulse (default / idle / non-add-subtract)
 * - ADD_GREEN: Neon phosphor-green ECG QRS heartbeat complex (active while adding)
 * - SUBTRACT_RED: Vivid crimson rapid sawtooth wave (active while subtracting)
 * - Powered OFF (linked to BEEP: OFF): Dark unlit CRT glass with faint reticle grid and paused trace
 */
@Composable
fun RetroPulseOscilloscopeBox(
  pulseMode: PulseWaveMode,
  modifier: Modifier = Modifier,
  isPoweredOn: Boolean = true,
  width: Dp = 112.dp,
  height: Dp = 32.dp,
) {
  val colors = Rasio80Theme.colors
  val shape = RoundedCornerShape(6.dp)

  val targetBg =
    if (!isPoweredOn) {
      colors.bezelBg
    } else {
      when (pulseMode) {
        PulseWaveMode.IDLE_BLUE -> colors.pulseBlueBg
        PulseWaveMode.ADD_GREEN -> colors.pulseGreenBg
        PulseWaveMode.SUBTRACT_RED -> colors.pulseRedBg
      }
    }
  val targetCore =
    when (pulseMode) {
      PulseWaveMode.IDLE_BLUE -> colors.pulseBlueCore
      PulseWaveMode.ADD_GREEN -> colors.pulseGreenCore
      PulseWaveMode.SUBTRACT_RED -> colors.pulseRedCore
    }
  val targetGlow =
    when (pulseMode) {
      PulseWaveMode.IDLE_BLUE -> colors.pulseBlueGlow
      PulseWaveMode.ADD_GREEN -> colors.pulseGreenGlow
      PulseWaveMode.SUBTRACT_RED -> colors.pulseRedGlow
    }

  val bgColor by animateColorAsState(targetBg, tween(240), label = "pulse_bg")
  val coreColor by animateColorAsState(targetCore, tween(240), label = "pulse_core")
  val glowColor by animateColorAsState(targetGlow, tween(240), label = "pulse_glow")
  val traceAlpha by
    animateFloatAsState(
      targetValue = if (isPoweredOn) 1f else 0f,
      animationSpec = tween(durationMillis = 220),
      label = "pulse_power_alpha",
    )

  // Only run infinite 60fps wave & sweep animations while powered on or fading out
  val shouldAnimate = isPoweredOn || traceAlpha > 0.01f
  val scrollPhase: Float
  val sweepXFraction: Float
  if (shouldAnimate) {
    val infiniteTransition = rememberInfiniteTransition(label = "crt_oscilloscope")
    val animatedScroll by
      infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec =
          infiniteRepeatable(
            animation = tween(durationMillis = 1400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
          ),
        label = "wave_scroll_phase",
      )
    val animatedSweep by
      infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec =
          infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
          ),
        label = "crt_sweep_head",
      )
    scrollPhase = animatedScroll
    sweepXFraction = animatedSweep
  } else {
    scrollPhase = 0f
    sweepXFraction = 0f
  }

  val accessibilityDesc =
    if (!isPoweredOn) {
      stringResource(R.string.cd_pulse_monitor_off)
    } else {
      when (pulseMode) {
        PulseWaveMode.IDLE_BLUE -> stringResource(R.string.cd_pulse_monitor_blue)
        PulseWaveMode.ADD_GREEN -> stringResource(R.string.cd_pulse_monitor_green)
        PulseWaveMode.SUBTRACT_RED -> stringResource(R.string.cd_pulse_monitor_red)
      }
    }

  Box(
    modifier =
      modifier
        .width(width)
        .height(height)
        .testTag("pulse_oscilloscope_box")
        .semantics { contentDescription = accessibilityDesc }
        .clip(shape)
        .background(bgColor)
        .border(width = 1.2.dp, color = colors.solarBorder, shape = shape),
  ) {
    Canvas(modifier = Modifier.fillMaxSize()) {
      val w = size.width
      val h = size.height

      // 1. Subtle CRT Oscilloscope Reticle Grid (dims to faint etched glass lines when powered off)
      val gridCols = 7
      val gridRows = 3
      val colStep = w / gridCols
      val rowStep = h / gridRows
      val gridStroke = 0.7.dp.toPx()
      val gridColor =
        colors.pulseGridLine.copy(
          alpha = colors.pulseGridLine.alpha * (0.38f + 0.62f * traceAlpha),
        )

      for (c in 1 until gridCols) {
        val x = c * colStep
        drawLine(
          color = gridColor,
          start = Offset(x, 0f),
          end = Offset(x, h),
          strokeWidth = gridStroke,
        )
      }
      for (r in 1 until gridRows) {
        val y = r * rowStep
        drawLine(
          color = gridColor,
          start = Offset(0f, y),
          end = Offset(w, y),
          strokeWidth = gridStroke,
        )
      }

      // 2. Live Neon Waveform + Sweep Head (drawn only while powered on / fading out)
      if (traceAlpha > 0.01f) {
        val sampleCount = 96
        val path = Path()
        val baselineY =
          when (pulseMode) {
            PulseWaveMode.IDLE_BLUE -> h * 0.76f
            PulseWaveMode.ADD_GREEN -> h * 0.56f
            PulseWaveMode.SUBTRACT_RED -> h * 0.78f
          }
        val amplitude = h * 0.62f

        var leadPoint = Offset(0f, baselineY)
        val leadIndex = (sweepXFraction * (sampleCount - 1)).toInt().coerceIn(0, sampleCount - 1)

        for (i in 0 until sampleCount) {
          val normX = i.toFloat() / (sampleCount - 1)
          val x = normX * w
          val sampleVal = sampleWaveform(pulseMode, normX, scrollPhase)
          val y = (baselineY - sampleVal * amplitude).coerceIn(h * 0.10f, h * 0.90f)
          if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
          if (i == leadIndex) leadPoint = Offset(x, y)
        }

        // Soft outer neon bloom halo
        drawPath(
          path = path,
          color = glowColor.copy(alpha = 0.34f * traceAlpha),
          style =
            Stroke(
              width = 4.2.dp.toPx(),
              cap = StrokeCap.Round,
              join = StrokeJoin.Round,
            ),
        )

        // Mid phosphor glow
        drawPath(
          path = path,
          color = glowColor.copy(alpha = 0.65f * traceAlpha),
          style =
            Stroke(
              width = 2.2.dp.toPx(),
              cap = StrokeCap.Round,
              join = StrokeJoin.Round,
            ),
        )

        // Crisp bright neon core trace
        drawPath(
          path = path,
          color = coreColor.copy(alpha = traceAlpha),
          style =
            Stroke(
              width = 1.25.dp.toPx(),
              cap = StrokeCap.Round,
              join = StrokeJoin.Round,
            ),
        )

        // Glowing CRT trace head dot riding smoothly along the live waveform
        drawCircle(
          color = glowColor.copy(alpha = 0.45f * traceAlpha),
          radius = 4.5.dp.toPx(),
          center = leadPoint,
        )
        drawCircle(
          color = Color.White.copy(alpha = 0.92f * traceAlpha),
          radius = 1.6.dp.toPx(),
          center = leadPoint,
        )
      } else {
        // Subtle unlit CRT glass reflection sheen when powered off
        drawRect(
          brush =
            Brush.linearGradient(
              colors = listOf(Color(0x14FFFFFF), Color.Transparent, Color(0x0AFFFFFF)),
              start = Offset(0f, 0f),
              end = Offset(w, h),
            ),
          size = Size(w, h),
        )
      }

      // 3. Recessed top bezel overhang shadow
      drawRect(
        brush =
          Brush.verticalGradient(
            colors = listOf(Color(0x99000000), Color.Transparent),
            startY = 0f,
            endY = 6.dp.toPx(),
          ),
        size = Size(w, 6.dp.toPx()),
      )
    }
  }
}

/**
 * Evaluates normalized waveform height for each of the 3 distinct reference ECG/oscilloscope styles.
 */
private fun sampleWaveform(mode: PulseWaveMode, normX: Float, scrollPhase: Float): Float {
  return when (mode) {
    PulseWaveMode.IDLE_BLUE -> {
      // Rhythmic double-peak cardiac pulse (tall spike -> smaller secondary notch -> flat rest)
      val cycles = 2.6f
      val u = ((normX * cycles + scrollPhase) % 1f + 1f) % 1f
      when {
        u < 0.08f -> u / 0.08f * 0.95f
        u < 0.16f -> (1f - (u - 0.08f) / 0.08f) * 0.95f
        u < 0.24f -> (u - 0.16f) / 0.08f * 0.36f
        u < 0.32f -> (1f - (u - 0.24f) / 0.08f) * 0.36f
        else -> 0f
      }
    }

    PulseWaveMode.ADD_GREEN -> {
      // Authentic green QRS heartbeat complex (small P bump -> Q dip -> sharp R spike -> S dip -> T recovery)
      val cycles = 2.2f
      val u = ((normX * cycles + scrollPhase * 1.25f) % 1f + 1f) % 1f
      when {
        u < 0.08f -> (u / 0.08f) * 0.16f
        u < 0.14f -> (1f - (u - 0.08f) / 0.06f) * 0.16f
        u < 0.19f -> -((u - 0.14f) / 0.05f) * 0.30f
        u < 0.25f -> -0.30f + ((u - 0.19f) / 0.06f) * 1.05f
        u < 0.32f -> 0.75f - ((u - 0.25f) / 0.07f) * 1.25f
        u < 0.39f -> -0.50f + ((u - 0.32f) / 0.07f) * 0.50f
        u < 0.48f -> ((u - 0.39f) / 0.09f) * 0.22f
        u < 0.56f -> (1f - (u - 0.48f) / 0.08f) * 0.22f
        else -> 0f
      }
    }

    PulseWaveMode.SUBTRACT_RED -> {
      // Rapid sharp crimson triangle/sawtooth tachycardia peaks across the full window
      val cycles = 5.5f
      val u = ((normX * cycles + scrollPhase * 1.8f) % 1f + 1f) % 1f
      val tri = 1f - abs(u * 2f - 1f)
      tri * 0.92f
    }
  }
}
