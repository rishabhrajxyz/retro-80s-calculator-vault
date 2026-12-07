package com.example.ui.components

import android.view.HapticFeedbackConstants
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.Rasio80Theme
import com.example.ui.theme.performRetroHaptic

@Composable
fun RetroUtilityBar(
  historyCount: Int,
  isScientificMode: Boolean,
  onOpenHistory: () -> Unit,
  onToggleScientificMode: () -> Unit,
  onOpenConverter: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = Rasio80Theme.colors
  val hapticsEnabled = Rasio80Theme.hapticsEnabled
  val view = LocalView.current
  val historyCd = stringResource(R.string.cd_open_history)
  val converterCd = stringResource(R.string.cd_open_converter)
  val sciCd =
    stringResource(
      if (isScientificMode) R.string.cd_toggle_scientific_on else R.string.cd_toggle_scientific_off
    )
  val shape = RoundedCornerShape(6.dp)

  Row(
    modifier = modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    // History Clock Button
    Box(
      modifier =
        Modifier
          .minimumInteractiveComponentSize()
          .testTag("history_button")
          .semantics { contentDescription = historyCd }
          .clickable(
            role = Role.Button,
            onClick = {
              view.performRetroHaptic(hapticsEnabled, HapticFeedbackConstants.KEYBOARD_TAP)
              onOpenHistory()
            },
          ),
      contentAlignment = Alignment.CenterStart,
    ) {
      Row(
        modifier =
          Modifier
            .clip(shape)
            .background(colors.toggleBg)
            .border(width = 1.dp, color = colors.toggleBorder, shape = shape)
            .padding(horizontal = 9.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
      ) {
        RetroClockIcon(tint = colors.brandInk, modifier = Modifier.size(15.dp))
        Text(
          text = if (historyCount > 0) "HISTORY ($historyCount)" else "HISTORY",
          style = MaterialTheme.typography.labelSmall,
          color = colors.brandInk,
        )
      }
    }

    // Standard / Scientific Mode Toggle Button
    Box(
      modifier =
        Modifier
          .minimumInteractiveComponentSize()
          .testTag("scientific_mode_toggle")
          .semantics { contentDescription = sciCd }
          .clickable(
            role = Role.Switch,
            onClick = {
              view.performRetroHaptic(hapticsEnabled, HapticFeedbackConstants.KEYBOARD_TAP)
              onToggleScientificMode()
            },
          ),
      contentAlignment = Alignment.Center,
    ) {
      Row(
        modifier =
          Modifier
            .clip(shape)
            .background(if (isScientificMode) colors.bezelBg else colors.toggleBg)
            .border(
              width = 1.dp,
              color = if (isScientificMode) colors.vfdRimGlow else colors.toggleBorder,
              shape = shape,
            )
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
      ) {
        Box(
          modifier =
            Modifier
              .size(6.dp)
              .clip(CircleShape)
              .background(if (isScientificMode) colors.vfdGlowGreen else colors.ledOff),
        )
        RetroSciIcon(
          tint = if (isScientificMode) colors.vfdGlowGreen else colors.brandInk,
          modifier = Modifier.size(14.dp),
        )
        Text(
          text = stringResource(R.string.mode_sci_label),
          style = MaterialTheme.typography.labelSmall,
          color = if (isScientificMode) colors.vfdGlowGreen else colors.brandInk,
        )
      }
    }

    // Unit Converter Ruler Button
    Box(
      modifier =
        Modifier
          .minimumInteractiveComponentSize()
          .testTag("unit_converter_button")
          .semantics { contentDescription = converterCd }
          .clickable(
            role = Role.Button,
            onClick = {
              view.performRetroHaptic(hapticsEnabled, HapticFeedbackConstants.KEYBOARD_TAP)
              onOpenConverter()
            },
          ),
      contentAlignment = Alignment.CenterEnd,
    ) {
      Row(
        modifier =
          Modifier
            .clip(shape)
            .background(colors.toggleBg)
            .border(width = 1.dp, color = colors.toggleBorder, shape = shape)
            .padding(horizontal = 9.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
      ) {
        RetroRulerIcon(tint = colors.brandInk, modifier = Modifier.size(15.dp))
        Text(
          text = "UNITS",
          style = MaterialTheme.typography.labelSmall,
          color = colors.brandInk,
        )
      }
    }
  }
}

@Composable
fun RetroClockIcon(
  tint: Color,
  modifier: Modifier = Modifier,
) {
  Canvas(modifier = modifier) {
    val stroke = 1.8.dp.toPx()
    val radius = size.minDimension * 0.42f
    val center = Offset(size.width / 2f, size.height / 2f)
    drawCircle(color = tint, radius = radius, center = center, style = Stroke(width = stroke))
    // Clock hands
    drawLine(
      color = tint,
      start = center,
      end = Offset(center.x, center.y - radius * 0.58f),
      strokeWidth = stroke,
      cap = StrokeCap.Round,
    )
    drawLine(
      color = tint,
      start = center,
      end = Offset(center.x + radius * 0.48f, center.y + radius * 0.22f),
      strokeWidth = stroke,
      cap = StrokeCap.Round,
    )
  }
}

@Composable
fun RetroRulerIcon(
  tint: Color,
  modifier: Modifier = Modifier,
) {
  Canvas(modifier = modifier) {
    val stroke = 1.6.dp.toPx()
    rotate(degrees = -45f) {
      val rectW = size.width * 0.92f
      val rectH = size.height * 0.42f
      val left = (size.width - rectW) / 2f
      val top = (size.height - rectH) / 2f
      drawRoundRect(
        color = tint,
        topLeft = Offset(left, top),
        size = Size(rectW, rectH),
        cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx()),
        style = Stroke(width = stroke),
      )
      // Ruler tick marks
      val ticks = 3
      val step = rectW / (ticks + 1)
      for (i in 1..ticks) {
        val x = left + step * i
        val tickH = if (i == 2) rectH * 0.52f else rectH * 0.36f
        drawLine(
          color = tint,
          start = Offset(x, top),
          end = Offset(x, top + tickH),
          strokeWidth = 1.4.dp.toPx(),
          cap = StrokeCap.Round,
        )
      }
    }
  }
}

@Composable
fun RetroSciIcon(
  tint: Color,
  modifier: Modifier = Modifier,
) {
  Canvas(modifier = modifier) {
    val stroke = 1.7.dp.toPx()
    val w = size.width
    val h = size.height
    // Crisp geometric Pi (π) symbol representing Scientific mode
    drawLine(
      color = tint,
      start = Offset(w * 0.12f, h * 0.24f),
      end = Offset(w * 0.88f, h * 0.24f),
      strokeWidth = stroke,
      cap = StrokeCap.Round,
    )
    drawLine(
      color = tint,
      start = Offset(w * 0.34f, h * 0.24f),
      end = Offset(w * 0.30f, h * 0.82f),
      strokeWidth = stroke,
      cap = StrokeCap.Round,
    )
    drawLine(
      color = tint,
      start = Offset(w * 0.66f, h * 0.24f),
      end = Offset(w * 0.66f, h * 0.78f),
      strokeWidth = stroke,
      cap = StrokeCap.Round,
    )
    drawLine(
      color = tint,
      start = Offset(w * 0.66f, h * 0.78f),
      end = Offset(w * 0.80f, h * 0.82f),
      strokeWidth = stroke,
      cap = StrokeCap.Round,
    )
  }
}
