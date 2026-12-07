package com.example.ui.components

import android.view.HapticFeedbackConstants
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.calculator.CalcKey
import com.example.calculator.KeyVariant
import com.example.ui.layout.KeyScale
import com.example.ui.theme.OrbitronFontFamily
import com.example.ui.theme.Rasio80Theme
import com.example.ui.theme.performRetroHaptic

@Composable
fun RetroKeyButton(
  calcKey: CalcKey,
  accessibilityLabel: String,
  isExternallyPressed: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  labelOverride: String? = null,
  variantOverride: KeyVariant? = null,
  minHeight: Dp = 52.dp,
  keyScale: KeyScale = KeyScale.STANDARD,
) {
  val colors = Rasio80Theme.colors
  val activeVariant = variantOverride ?: calcKey.variant
  val palette =
    when (activeVariant) {
      KeyVariant.NUMBER -> colors.numberKey
      KeyVariant.OPERATOR -> colors.operatorKey
      KeyVariant.CLEAR -> colors.clearKey
      KeyVariant.EQUALS -> colors.equalsKey
      KeyVariant.SCIENTIFIC -> colors.scientificKey
      KeyVariant.SCIENTIFIC_ACTIVE -> colors.scientificActiveKey
    }

  val view = LocalView.current
  val hapticsEnabled = Rasio80Theme.hapticsEnabled
  val interactionSource = remember { MutableInteractionSource() }
  val isFingerPressed by interactionSource.collectIsPressedAsState()
  val isHovered by interactionSource.collectIsHoveredAsState()
  val isPressed = isFingerPressed || isExternallyPressed

  val skirtDepth =
    when (keyScale) {
      KeyScale.COMPACT -> 3.dp
      KeyScale.STANDARD -> 4.dp
      KeyScale.TABLET -> 5.dp
    }
  val cornerRadius =
    when (keyScale) {
      KeyScale.COMPACT -> 6.dp
      KeyScale.STANDARD -> 7.dp
      KeyScale.TABLET -> 10.dp
    }

  val travelOffset by
    animateDpAsState(
      targetValue = if (isPressed) (skirtDepth - 0.5.dp) else 0.dp,
      animationSpec = tween(durationMillis = 55),
      label = "key_travel_${calcKey.name}",
    )

  val shape = RoundedCornerShape(cornerRadius)
  val displayText = labelOverride ?: calcKey.label

  Box(
    modifier =
      modifier
        .heightIn(min = minHeight)
        .testTag(calcKey.testTag)
        .semantics { contentDescription = accessibilityLabel },
  ) {
    // Lower 3D Keycap Skirt + Cast Drop Shadow
    Box(
      modifier =
        Modifier
          .fillMaxSize()
          .padding(top = skirtDepth)
          .shadow(
            elevation =
              when {
                isPressed -> 1.dp
                keyScale == KeyScale.TABLET -> 4.dp
                else -> 3.dp
              },
            shape = shape,
            clip = false,
          )
          .clip(shape)
          .background(palette.skirt)
          .border(width = 1.dp, color = palette.border, shape = shape),
    )

    // Upper Interactive Tactile Keycap Face
    Box(
      modifier =
        Modifier
          .fillMaxSize()
          .padding(bottom = skirtDepth)
          .offset(y = travelOffset)
          .clip(shape)
          .background(
            brush =
              Brush.verticalGradient(
                colors = listOf(palette.faceTop, palette.faceBottom),
              )
          )
          .drawBehind {
            drawLine(
              color = palette.topHighlight,
              start = Offset(2.dp.toPx(), 1.dp.toPx()),
              end = Offset(size.width - 2.dp.toPx(), 1.dp.toPx()),
              strokeWidth = if (keyScale == KeyScale.TABLET) 1.6.dp.toPx() else 1.2.dp.toPx(),
            )
            if (isHovered && !isPressed) {
              drawRect(color = Color.White.copy(alpha = 0.08f))
            }
          }
          .border(
            width = if (isHovered && !isPressed) 1.5.dp else 1.dp,
            color = if (isHovered && !isPressed) palette.topHighlight else palette.border,
            shape = shape,
          )
          .hoverable(interactionSource = interactionSource)
          .clickable(
            interactionSource = interactionSource,
            indication = ripple(bounded = true),
            role = Role.Button,
            onClick = {
              view.performRetroHaptic(hapticsEnabled, HapticFeedbackConstants.KEYBOARD_TAP)
              onClick()
            },
          ),
      contentAlignment = Alignment.Center,
    ) {
      Text(
        text = displayText,
        style =
          TextStyle(
            fontFamily = OrbitronFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = keyFontSize(calcKey, displayText, keyScale),
            color = palette.text,
          ),
        maxLines = 1,
      )
    }
  }
}

private fun keyFontSize(calcKey: CalcKey, label: String, keyScale: KeyScale): TextUnit {
  return when (keyScale) {
    KeyScale.COMPACT ->
      when {
        label.length >= 4 -> 12.sp
        label.length == 3 -> 13.sp
        calcKey == CalcKey.EQUALS -> 22.sp
        calcKey.variant == KeyVariant.OPERATOR -> 20.sp
        calcKey.variant == KeyVariant.SCIENTIFIC || calcKey.variant == KeyVariant.SCIENTIFIC_ACTIVE -> 15.sp
        else -> 18.sp
      }

    KeyScale.STANDARD ->
      when (calcKey) {
        CalcKey.CLEAR, CalcKey.BACKSPACE, CalcKey.SIGN, CalcKey.PARENS -> 17.sp
        CalcKey.PERCENT -> 21.sp
        CalcKey.EQUALS -> 28.sp
        CalcKey.DIVIDE, CalcKey.MULTIPLY, CalcKey.SUBTRACT, CalcKey.ADD -> 26.sp
        CalcKey.NAV_UP, CalcKey.NAV_DOWN -> 22.sp
        else -> if (label.length >= 3) 14.sp else 24.sp
      }

    KeyScale.TABLET ->
      when {
        label.length >= 4 -> 16.sp
        label.length == 3 -> 18.sp
        calcKey == CalcKey.EQUALS -> 32.sp
        calcKey.variant == KeyVariant.OPERATOR -> 30.sp
        calcKey == CalcKey.CLEAR || calcKey == CalcKey.BACKSPACE || calcKey == CalcKey.SIGN || calcKey == CalcKey.PARENS -> 21.sp
        calcKey == CalcKey.PERCENT -> 25.sp
        calcKey == CalcKey.NAV_UP || calcKey == CalcKey.NAV_DOWN -> 26.sp
        calcKey.variant == KeyVariant.SCIENTIFIC || calcKey.variant == KeyVariant.SCIENTIFIC_ACTIVE -> 21.sp
        else -> 28.sp
      }
  }
}
