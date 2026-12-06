package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.calculator.HardwareTransitionPhase
import com.example.calculator.HardwareTransitionState
import com.example.ui.theme.OrbitronFontFamily
import com.example.ui.theme.Rasio80Theme
import com.example.ui.theme.ShareTechMonoFontFamily
import kotlinx.coroutines.delay

private val SplashMidnightBg = Color(0xFF1B1C3A)
private val CoverCharcoalTop = Color(0xFF272A36)
private val CoverCharcoalBottom = Color(0xFF14161E)
private val CoverRimHighlight = Color(0xFF45495C)
private val CoverRimDark = Color(0xFF0A0B10)
private val HingeMetalDark = Color(0xFF12131A)
private val HingeMetalSheen = Color(0xFF3E4254)
private val ClaspSilverTop = Color(0xFF9EA4B8)
private val ClaspSilverBottom = Color(0xFF53586A)

private val SnapOpenEasing = CubicBezierEasing(0.16f, 1.0f, 0.30f, 1.0f)
private val SnapShutEasing = CubicBezierEasing(0.45f, 0.0f, 0.20f, 1.0f)

private const val COLD_OPEN_DURATION_MS = 780
private const val QUICK_RESUME_DURATION_MS = 460
private const val CLOSE_SWING_DURATION_MS = 320
private const val CLOSE_HOLD_MS = 95L

/**
 * Wraps the calculator shell with an authentic 1980s hinged pocket-calculator hardware
 * snap-open (on launch/resume) and snap-shut (on closing) visual-only 3D animation.
 */
@Composable
fun PocketHardwareShell(
  transitionState: HardwareTransitionState,
  onOpenComplete: (Long) -> Unit,
  onCloseComplete: () -> Unit,
  modifier: Modifier = Modifier,
  content: @Composable () -> Unit,
) {
  val density = LocalDensity.current.density
  val colors = Rasio80Theme.colors

  // 0f = sealed pocket hardware cover closed, 1f = fully snapped open showing live calculator
  val openness =
    remember(transitionState.phase, transitionState.runId) {
      Animatable(
        when (transitionState.phase) {
          HardwareTransitionPhase.OPENING -> 0f
          HardwareTransitionPhase.IDLE -> 1f
          HardwareTransitionPhase.CLOSING -> 1f
        }
      )
    }

  // Brief tactile latch pulse when snapping open or snapping shut
  val latchPulse = remember(transitionState.phase, transitionState.runId) { Animatable(0f) }

  LaunchedEffect(transitionState.phase, transitionState.runId) {
    when (transitionState.phase) {
      HardwareTransitionPhase.OPENING -> {
        val totalMs =
          if (transitionState.isQuickResume) QUICK_RESUME_DURATION_MS else COLD_OPEN_DURATION_MS
        val pulseMs = (totalMs * 0.20f).toInt()
        val swingMs = totalMs - pulseMs

        // Crisp latch unlock + VFD icon ignition beat
        latchPulse.snapTo(0f)
        latchPulse.animateTo(1f, animationSpec = tween(durationMillis = pulseMs, easing = FastOutSlowInEasing))

        // 3D hinged clamshell snaps open smoothly
        openness.animateTo(
          targetValue = 1f,
          animationSpec = tween(durationMillis = swingMs, easing = SnapOpenEasing),
        )
        onOpenComplete(transitionState.runId)
      }

      HardwareTransitionPhase.CLOSING -> {
        latchPulse.snapTo(0f)
        // Clamshell snaps decisively shut over the calculator into the sealed app icon
        openness.animateTo(
          targetValue = 0f,
          animationSpec = tween(durationMillis = CLOSE_SWING_DURATION_MS, easing = SnapShutEasing),
        )
        // Tactile latch click settle pulse on the sealed emblem
        latchPulse.animateTo(1f, animationSpec = tween(durationMillis = 65, easing = FastOutSlowInEasing))
        delay(CLOSE_HOLD_MS)
        onCloseComplete()
      }

      HardwareTransitionPhase.IDLE -> {
        openness.snapTo(1f)
        latchPulse.snapTo(0f)
      }
    }
  }

  val openFrac = openness.value.coerceIn(0f, 1f)
  val pulseFrac = latchPulse.value.coerceIn(0f, 1f)
  val isOverlayVisible = transitionState.phase != HardwareTransitionPhase.IDLE

  val calcScale = if (isOverlayVisible) 0.90f + (0.10f * openFrac) else 1f
  val calcAlpha = if (isOverlayVisible) (0.25f + 0.75f * openFrac).coerceIn(0f, 1f) else 1f

  Box(
    modifier =
      modifier
        .fillMaxSize()
        .background(if (isOverlayVisible) SplashMidnightBg else Color.Transparent),
  ) {
    // Live Calculator Deck Layer
    Box(
      modifier =
        Modifier
          .fillMaxSize()
          .graphicsLayer {
            scaleX = calcScale
            scaleY = calcScale
            alpha = calcAlpha
          },
    ) {
      content()
    }

    if (isOverlayVisible) {
      // Subtle 80s phosphor VFD wake-up / power-down sweep right behind the swinging lid
      val phosphorFlashAlpha =
        when (transitionState.phase) {
          HardwareTransitionPhase.OPENING -> {
            if (openFrac in 0.45f..0.98f) {
              val t = (openFrac - 0.45f) / 0.53f
              ((1f - t) * 0.24f).coerceIn(0f, 0.24f)
            } else {
              0f
            }
          }
          HardwareTransitionPhase.CLOSING -> ((1f - openFrac) * 0.14f).coerceIn(0f, 0.14f)
          HardwareTransitionPhase.IDLE -> 0f
        }

      if (phosphorFlashAlpha > 0.005f) {
        Canvas(modifier = Modifier.fillMaxSize()) {
          val bandY = size.height * (0.28f - 0.16f * openFrac)
          drawRect(
            brush =
              Brush.verticalGradient(
                colors =
                  listOf(
                    Color.Transparent,
                    colors.vfdGlowGreen.copy(alpha = phosphorFlashAlpha),
                    Color.Transparent,
                  ),
                startY = (bandY - size.height * 0.18f).coerceAtLeast(0f),
                endY = (bandY + size.height * 0.18f).coerceAtMost(size.height),
              )
          )
        }
      }

      // Midnight stage backdrop that dissolves cleanly once the cover swings past halfway
      val stageAlpha = (1f - (openFrac * 1.28f)).coerceIn(0f, 1f)
      if (stageAlpha > 0.01f) {
        Box(
          modifier =
            Modifier
              .fillMaxSize()
              .background(SplashMidnightBg.copy(alpha = stageAlpha)),
        )
      }

      // 3D Left-Hinged Pocket Hardware Clamshell Cover
      val lidAngleY = -114f * openFrac
      val lidAlpha = (1f - ((openFrac - 0.68f) / 0.32f).coerceAtLeast(0f)).coerceIn(0f, 1f)
      val emblemBounceScale =
        when (transitionState.phase) {
          HardwareTransitionPhase.OPENING -> 0.94f + (0.08f * kotlin.math.sin(pulseFrac * Math.PI).toFloat())
          HardwareTransitionPhase.CLOSING -> 1f - (0.04f * kotlin.math.sin(pulseFrac * Math.PI).toFloat())
          HardwareTransitionPhase.IDLE -> 1f
        }
      val coverCd =
        stringResource(
          if (transitionState.phase == HardwareTransitionPhase.CLOSING) {
            R.string.cd_hardware_closing
          } else {
            R.string.cd_hardware_opening
          }
        )

      if (lidAlpha > 0.01f) {
        BoxWithConstraints(
          modifier =
            Modifier
              .fillMaxSize()
              .padding(horizontal = 24.dp, vertical = 48.dp)
              .testTag("pocket_hardware_transition_overlay")
              .semantics { contentDescription = coverCd },
          contentAlignment = Alignment.Center,
        ) {
          val lidWidth = min(maxWidth, 380.dp)
          val lidHeight = min(maxHeight, 560.dp)
          val lidShape = RoundedCornerShape(topStart = 10.dp, bottomStart = 10.dp, topEnd = 22.dp, bottomEnd = 22.dp)

          Box(
            modifier =
              Modifier
                .width(lidWidth)
                .height(lidHeight)
                .graphicsLayer {
                  rotationY = lidAngleY
                  cameraDistance = 14f * density
                  transformOrigin = TransformOrigin(pivotFractionX = 0f, pivotFractionY = 0.5f)
                  alpha = lidAlpha
                }
                .clip(lidShape)
                .background(
                  brush = Brush.verticalGradient(colors = listOf(CoverCharcoalTop, CoverCharcoalBottom))
                )
                .border(width = 2.dp, color = CoverRimHighlight, shape = lidShape)
                .drawBehind {
                  // Subtle recessed diagonal 80s anodized sheen across the pocket cover
                  drawRect(
                    brush =
                      Brush.linearGradient(
                        colors = listOf(Color(0x16FFFFFF), Color.Transparent, Color(0x28000000)),
                        start = Offset(0f, 0f),
                        end = Offset(size.width, size.height),
                      )
                  )
                },
          ) {
            Row(modifier = Modifier.fillMaxSize()) {
              // Left Mechanical Barrel Hinge Spine
              Box(
                modifier =
                  Modifier
                    .width(16.dp)
                    .fillMaxHeight()
                    .background(
                      brush =
                        Brush.horizontalGradient(
                          colors = listOf(CoverRimDark, HingeMetalSheen, HingeMetalDark)
                        )
                    )
                    .drawBehind {
                      val ribCount = 14
                      val step = size.height / (ribCount + 1)
                      for (i in 1..ribCount) {
                        val y = i * step
                        drawLine(
                          color = Color(0x44000000),
                          start = Offset(2.dp.toPx(), y),
                          end = Offset(size.width - 2.dp.toPx(), y),
                          strokeWidth = 1.5.dp.toPx(),
                        )
                      }
                    },
              )

              // Main Pocket Hardware Cover Faceplate
              Box(
                modifier = Modifier.weight(1f).fillMaxHeight().padding(horizontal = 22.dp, vertical = 26.dp),
              ) {
                Column(
                  modifier = Modifier.fillMaxSize(),
                  horizontalAlignment = Alignment.CenterHorizontally,
                  verticalArrangement = Arrangement.SpaceBetween,
                ) {
                  // Top 80s Rainbow Accent Bar & Micro Hardware Stamp
                  Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                  ) {
                    Row(
                      modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(50)),
                    ) {
                      Box(modifier = Modifier.weight(1f).fillMaxHeight().background(colors.stripeRed))
                      Box(modifier = Modifier.weight(1f).fillMaxHeight().background(colors.stripeOrange))
                      Box(modifier = Modifier.weight(1f).fillMaxHeight().background(colors.stripeYellow))
                      Box(modifier = Modifier.weight(1f).fillMaxHeight().background(colors.stripeCyan))
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                      text = stringResource(R.string.hardware_cover_series),
                      fontFamily = ShareTechMonoFontFamily,
                      fontSize = 11.sp,
                      letterSpacing = 2.2.sp,
                      color = Color(0xFF9EA5BC),
                    )
                  }

                  // Center App Icon Emblem Plaque with Subtle VFD Green Power Rim
                  val iconBoxSize = min(lidWidth * 0.50f, 168.dp)
                  val rimGlowAlpha =
                    if (transitionState.phase == HardwareTransitionPhase.OPENING) {
                      (0.25f + 0.65f * pulseFrac).coerceIn(0f, 0.9f)
                    } else {
                      (0.55f * (1f - pulseFrac * 0.7f)).coerceIn(0.15f, 0.6f)
                    }
                  Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(18.dp),
                  ) {
                    Box(
                      modifier =
                        Modifier
                          .size(iconBoxSize)
                          .graphicsLayer {
                            scaleX = emblemBounceScale
                            scaleY = emblemBounceScale
                          }
                          .clip(RoundedCornerShape(24.dp))
                          .background(SplashMidnightBg)
                          .border(
                            width = 2.5.dp,
                            color = colors.vfdGlowGreen.copy(alpha = rimGlowAlpha),
                            shape = RoundedCornerShape(24.dp),
                          )
                          .padding(6.dp),
                      contentAlignment = Alignment.Center,
                    ) {
                      Image(
                        painter = painterResource(id = R.drawable.ic_launcher_art),
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(18.dp)),
                      )
                    }

                    // Embossed RASIO-80* Metallic Nameplate
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                      Text(
                        text = stringResource(R.string.brand_title),
                        fontFamily = OrbitronFontFamily,
                        fontWeight = FontWeight.Black,
                        fontSize = 24.sp,
                        letterSpacing = 2.4.sp,
                        color = Color(0xFFEAE5D9),
                      )
                      Spacer(modifier = Modifier.height(4.dp))
                      Text(
                        text = stringResource(R.string.brand_subtitle),
                        fontFamily = ShareTechMonoFontFamily,
                        fontSize = 11.sp,
                        letterSpacing = 1.6.sp,
                        color = colors.vfdGlowGreen.copy(alpha = 0.82f),
                      )
                    }
                  }

                  // Bottom Embossed Model Badge
                  Box(
                    modifier =
                      Modifier
                        .clip(RoundedCornerShape(5.dp))
                        .background(CoverRimDark)
                        .border(width = 1.dp, color = CoverRimHighlight, shape = RoundedCornerShape(5.dp))
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                  ) {
                    Text(
                      text = stringResource(R.string.hardware_cover_model_stamp),
                      fontFamily = ShareTechMonoFontFamily,
                      fontSize = 10.sp,
                      letterSpacing = 1.8.sp,
                      color = Color(0xFFB5BACB),
                    )
                  }
                }
              }

              // Right-Edge Brushed Metallic Snap Clasp Tab
              Box(
                modifier = Modifier.width(12.dp).fillMaxHeight(),
                contentAlignment = Alignment.CenterEnd,
              ) {
                Box(
                  modifier =
                    Modifier
                      .width(10.dp)
                      .height(68.dp)
                      .clip(RoundedCornerShape(topStart = 5.dp, bottomStart = 5.dp))
                      .background(
                        brush = Brush.verticalGradient(colors = listOf(ClaspSilverTop, ClaspSilverBottom))
                      )
                      .drawBehind {
                        drawRect(
                          color = Color(0x55000000),
                          topLeft = Offset(2.dp.toPx(), size.height * 0.42f),
                          size = Size(size.width - 4.dp.toPx(), 2.dp.toPx()),
                        )
                        drawRect(
                          color = Color(0x55000000),
                          topLeft = Offset(2.dp.toPx(), size.height * 0.56f),
                          size = Size(size.width - 4.dp.toPx(), 2.dp.toPx()),
                        )
                      },
                )
              }
            }
          }
        }
      }
    }
  }
}
