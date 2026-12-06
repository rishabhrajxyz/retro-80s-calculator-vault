package com.example.ui.components

import android.os.SystemClock
import androidx.annotation.DrawableRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import com.example.R
import com.example.calculator.ThalaTributeState

private data class ThalaPhotoSpec(
  @DrawableRes val resId: Int,
  val aspectRatio: Float,
)

private val THALA_PHOTOS: List<ThalaPhotoSpec> =
  listOf(
    ThalaPhotoSpec(R.drawable.thala_pic_1, 506f / 900f),
    ThalaPhotoSpec(R.drawable.thala_pic_2, 506f / 900f),
    ThalaPhotoSpec(R.drawable.thala_pic_3, 736f / 490f),
    ThalaPhotoSpec(R.drawable.thala_pic_4, 506f / 900f),
    ThalaPhotoSpec(R.drawable.thala_pic_5, 900f / 507f),
    ThalaPhotoSpec(R.drawable.thala_pic_6, 539f / 900f),
    ThalaPhotoSpec(R.drawable.thala_pic_7, 474f / 820f),
    ThalaPhotoSpec(R.drawable.thala_pic_8, 900f / 506f),
  )

// Single-pass 23s schedule across 8 photos:
// Each photo glides bottom-to-top over 14.5% (~3.34s) of the 23s track,
// staggered every 12.21% (~2.81s) so all 8 appear one by one, strictly once,
// and the 8th photo exits cleanly right at 23.0s.
private const val PHOTO_WINDOW_SPAN = 0.145f
private const val PHOTO_PEAK_ALPHA = 0.45f
private const val PHOTO_FADE_IN_FRACTION = 0.12f
private const val PHOTO_FADE_OUT_FRACTION = 0.14f

/**
 * Passive, touch-transparent overlay that sweeps all 8 MS Dhoni tribute photos
 * one by one from the bottom of the screen to the top over the 23-second soundtrack.
 * Consumes zero pointer events so the calculator stays 100% usable underneath.
 */
@Composable
fun ThalaTributeOverlay(
  tributeState: ThalaTributeState,
  modifier: Modifier = Modifier,
) {
  if (!tributeState.isActive) return

  val progress = remember(tributeState.runId) { Animatable(0f) }

  LaunchedEffect(tributeState.runId, tributeState.durationMs) {
    val totalMs = tributeState.durationMs.coerceAtLeast(1_000L)
    val elapsedMs =
      if (tributeState.startedAtElapsedMs > 0L) {
        (SystemClock.elapsedRealtime() - tributeState.startedAtElapsedMs).coerceIn(0L, totalMs)
      } else {
        0L
      }
    val initialFraction = elapsedMs.toFloat() / totalMs.toFloat()
    val remainingMs = (totalMs - elapsedMs).toInt().coerceAtLeast(0)
    progress.snapTo(initialFraction)
    if (remainingMs > 0) {
      progress.animateTo(
        targetValue = 1f,
        animationSpec = tween(durationMillis = remainingMs, easing = LinearEasing),
      )
    }
  }

  val masterProgress = progress.value
  val photoCount = THALA_PHOTOS.size
  val stride = (1f - PHOTO_WINDOW_SPAN) / (photoCount - 1).coerceAtLeast(1).toFloat()

  BoxWithConstraints(
    modifier =
      modifier
        .fillMaxSize()
        .clipToBounds()
        .testTag("thala_tribute_overlay"),
    contentAlignment = Alignment.TopCenter,
  ) {
    val density = LocalDensity.current
    val containerHeightPx = with(density) { maxHeight.toPx() }
    val maxPhotoWidth = maxWidth * 0.96f
    val maxPhotoHeight = maxHeight * 0.80f

    THALA_PHOTOS.forEachIndexed { index, spec ->
      val windowStart = index * stride
      val windowEnd = windowStart + PHOTO_WINDOW_SPAN

      if (masterProgress in windowStart..windowEnd) {
        val localProgress = ((masterProgress - windowStart) / PHOTO_WINDOW_SPAN).coerceIn(0f, 1f)

        val fittedWidth = min(maxPhotoWidth, maxPhotoHeight * spec.aspectRatio)
        val fittedHeight = fittedWidth / spec.aspectRatio
        val photoHeightPx = with(density) { fittedHeight.toPx() }

        val startY = containerHeightPx
        val endY = -photoHeightPx
        val currentY = startY + (endY - startY) * localProgress

        val alphaEnvelope =
          when {
            localProgress < PHOTO_FADE_IN_FRACTION -> localProgress / PHOTO_FADE_IN_FRACTION
            localProgress > 1f - PHOTO_FADE_OUT_FRACTION ->
              (1f - localProgress) / PHOTO_FADE_OUT_FRACTION
            else -> 1f
          }.coerceIn(0f, 1f)

        Image(
          painter = painterResource(id = spec.resId),
          contentDescription = stringResource(R.string.cd_thala_tribute_photo, index + 1),
          contentScale = ContentScale.Fit,
          modifier =
            Modifier
              .width(fittedWidth)
              .height(fittedHeight)
              .graphicsLayer {
                translationY = currentY
                alpha = alphaEnvelope * PHOTO_PEAK_ALPHA
              }
              .clip(RoundedCornerShape(16.dp))
              .testTag("thala_tribute_photo_${index + 1}"),
        )
      }
    }
  }
}
