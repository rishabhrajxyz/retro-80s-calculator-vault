package com.example.ui

import android.view.HapticFeedbackConstants
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.calculator.CalcKey
import com.example.calculator.CalculatorUiState
import com.example.ui.components.RetroClockIcon
import com.example.ui.components.RetroPulseOscilloscopeBox
import com.example.ui.components.RetroRulerIcon
import com.example.ui.components.RetroSciIcon
import com.example.ui.components.VfdDisplay
import com.example.ui.layout.KeyScale
import com.example.ui.layout.RetroWindowMetrics
import com.example.ui.theme.OrbitronFontFamily
import com.example.ui.theme.Rasio80Theme
import com.example.ui.theme.ShareTechMonoFontFamily
import com.example.ui.theme.performRetroHaptic

/**
 * Full-width tablet calculator deck used across both tablet portrait
 * (Medium/Expanded width + Expanded height) and tablet landscape (Expanded width + Medium height).
 * Starts cleanly in Standard 4x5 mode and switches to side-by-side Scientific + Standard via the SCI toggle.
 */
@Composable
internal fun TabletCalculatorBody(
  uiState: CalculatorUiState,
  metrics: RetroWindowMetrics,
  onKeyPress: (CalcKey) -> Unit,
  onToggleSound: () -> Unit,
  onToggleHaptics: () -> Unit,
  onCycleDisplayTheme: () -> Unit,
  onCycleSoundEffect: () -> Unit,
  onRecallLastResult: () -> Unit,
  onOpenHistory: () -> Unit,
  onOpenConverter: () -> Unit,
  onToggleScientificMode: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val isExpandedWidth = metrics.isExpandedTablet
  val isTabletPortrait = metrics.isTabletPortrait
  val isScientific = uiState.isScientificMode
  val sciRows =
    if (uiState.calculator.isSecondFunctions) SCIENTIFIC_SECONDARY_ROWS else SCIENTIFIC_PRIMARY_ROWS

  val vfdHeight =
    when {
      isTabletPortrait && metrics.maxHeight >= 1100.dp -> 172.dp
      isTabletPortrait -> 152.dp
      metrics.maxHeight >= 760.dp -> 140.dp
      else -> 122.dp
    }

  val sectionGap = if (isTabletPortrait) 14.dp else 10.dp
  val panelGap = if (isExpandedWidth) 20.dp else 14.dp
  val rowGap = if (isTabletPortrait) 14.dp else 10.dp
  val colGap = if (isExpandedWidth) 13.dp else 10.dp

  Column(
    modifier = modifier.testTag("tablet_calculator_body"),
    verticalArrangement = Arrangement.spacedBy(sectionGap),
  ) {
    TabletBrandHeaderRow(
      uiState = uiState,
      isExpandedWidth = isExpandedWidth,
      onToggleSound = onToggleSound,
      onToggleHaptics = onToggleHaptics,
      onOpenHistory = onOpenHistory,
      onOpenConverter = onOpenConverter,
      onToggleScientificMode = onToggleScientificMode,
    )

    RetroRainbowStripe(height = if (isTabletPortrait) 7.dp else 6.dp)

    VfdDisplay(
      formattedValue = uiState.calculator.formattedDisplay,
      historyText = uiState.calculator.historyText,
      lastCalculatedResult = uiState.calculator.formattedLastResult,
      activeOperator = uiState.calculator.operator,
      hasError = uiState.calculator.hasError,
      activeSoundEffect = uiState.soundEffect,
      displayTheme = uiState.displayTheme,
      angleMode = if (isScientific) uiState.calculator.angleMode else null,
      onRecallLastResult = onRecallLastResult,
      onCycleSoundEffect = onCycleSoundEffect,
      onCycleDisplayTheme = onCycleDisplayTheme,
      screenHeight = vfdHeight,
      isTablet = true,
    )

    AnimatedContent(
      targetState = isScientific,
      transitionSpec = {
        fadeIn(animationSpec = tween(180)) togetherWith fadeOut(animationSpec = tween(140))
      },
      modifier = Modifier.fillMaxWidth().weight(1f),
      label = "tablet_keypad_mode",
    ) { scientificActive ->
      if (scientificActive) {
        // Full-width side-by-side 4x4 Scientific + 4x5 Standard keypad in both tablet orientations
        Row(
          modifier = Modifier.fillMaxSize(),
          horizontalArrangement = Arrangement.spacedBy(panelGap),
        ) {
          ScientificKeypadGrid(
            rows = sciRows,
            angleMode = uiState.calculator.angleMode,
            isSecondActive = uiState.calculator.isSecondFunctions,
            hardwarePressedKey = uiState.hardwarePressedKey,
            onKeyPress = onKeyPress,
            keyScale = KeyScale.TABLET,
            rowSpacing = rowGap,
            columnSpacing = colGap,
            modifier = Modifier.weight(1f).fillMaxHeight(),
          )

          KeypadGrid(
            rows = SCIENTIFIC_STANDARD_ROWS,
            hardwarePressedKey = uiState.hardwarePressedKey,
            onKeyPress = onKeyPress,
            keyScale = KeyScale.TABLET,
            rowSpacing = if (isTabletPortrait) 12.dp else 9.dp,
            columnSpacing = colGap,
            modifier = Modifier.weight(1.06f).fillMaxHeight(),
          )
        }
      } else {
        // Clean full-width Standard 4x5 keypad on tablets
        KeypadGrid(
          rows = PORTRAIT_KEYPAD_ROWS,
          hardwarePressedKey = uiState.hardwarePressedKey,
          onKeyPress = onKeyPress,
          keyScale = KeyScale.TABLET,
          rowSpacing = if (isTabletPortrait) 14.dp else 11.dp,
          columnSpacing = if (isExpandedWidth) 16.dp else 12.dp,
          modifier = Modifier.fillMaxSize(),
        )
      }
    }

    HardwareFooterRow()
  }
}

@Composable
private fun TabletBrandHeaderRow(
  uiState: CalculatorUiState,
  isExpandedWidth: Boolean,
  onToggleSound: () -> Unit,
  onToggleHaptics: () -> Unit,
  onOpenHistory: () -> Unit,
  onOpenConverter: () -> Unit,
  onToggleScientificMode: () -> Unit,
) {
  val colors = Rasio80Theme.colors
  val hapticsEnabled = Rasio80Theme.hapticsEnabled
  val view = LocalView.current
  val uriHandler = LocalUriHandler.current
  val instagramUrl = stringResource(R.string.brand_instagram_url)
  val instagramLinkCd = stringResource(R.string.cd_brand_instagram_link)
  val historyCd = stringResource(R.string.cd_open_history)
  val converterCd = stringResource(R.string.cd_open_converter)
  val sciCd =
    stringResource(
      if (uiState.isScientificMode) R.string.cd_toggle_scientific_on else R.string.cd_toggle_scientific_off
    )
  val soundToggleCd =
    stringResource(if (uiState.soundEnabled) R.string.cd_toggle_sound_on else R.string.cd_toggle_sound_off)
  val hapticToggleCd =
    stringResource(if (uiState.hapticsEnabled) R.string.cd_toggle_haptics_on else R.string.cd_toggle_haptics_off)

  Row(
    modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    // Left Brand Identity: RASIO-80* + SL-007 + subtle Owner Hint + ELECTRONIC CALCULATOR
    Column(
      modifier = Modifier.weight(1f).padding(end = 12.dp),
    ) {
      val brandInteraction = remember { MutableInteractionSource() }
      val brandHovered by brandInteraction.collectIsHoveredAsState()
      Column(
        modifier =
          Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(6.dp))
            .background(if (brandHovered) colors.brandInk.copy(alpha = 0.05f) else Color.Transparent)
            .testTag("brand_title_link")
            .semantics { contentDescription = instagramLinkCd }
            .hoverable(interactionSource = brandInteraction)
            .clickable(
              interactionSource = brandInteraction,
              indication = null,
              role = Role.Button,
              onClick = {
                view.performRetroHaptic(hapticsEnabled, HapticFeedbackConstants.KEYBOARD_TAP)
                runCatching { uriHandler.openUri(instagramUrl) }
              },
            )
            .padding(vertical = 2.dp),
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Text(
            text = stringResource(R.string.brand_title),
            fontFamily = OrbitronFontFamily,
            fontWeight = FontWeight.Black,
            fontSize = if (isExpandedWidth) 26.sp else 23.sp,
            letterSpacing = 1.4.sp,
            color = colors.brandInk,
          )
          Box(
            modifier =
              Modifier
                .clip(RoundedCornerShape(4.dp))
                .background(colors.modelBadgeBg)
                .padding(horizontal = 7.dp, vertical = 2.dp),
          ) {
            Text(
              text = stringResource(R.string.brand_model),
              style = MaterialTheme.typography.labelSmall,
              color = colors.modelBadgeText,
            )
          }
        }
        Spacer(modifier = Modifier.height(1.dp))
        Text(
          text = stringResource(R.string.brand_owner_hint),
          fontFamily = ShareTechMonoFontFamily,
          fontWeight = FontWeight.Normal,
          fontSize = 9.sp,
          lineHeight = 11.sp,
          letterSpacing = 0.35.sp,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          color = colors.brandSubtle.copy(alpha = 0.45f),
          modifier = Modifier.testTag("owner_hint_text"),
        )
      }
      Spacer(modifier = Modifier.height(2.dp))
      Text(
        text = stringResource(R.string.brand_subtitle),
        style = MaterialTheme.typography.labelMedium,
        color = colors.brandSubtle,
      )
    }

    // Right Telemetry & Action Controls: Live CRT Pulse Box + History + SCI + Units + Beep Switch
    val historyLabel =
      if (uiState.calculator.sessionHistory.isNotEmpty()) {
        "HISTORY (${uiState.calculator.sessionHistory.size})"
      } else {
        "HISTORY"
      }

    if (isExpandedWidth) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        RetroPulseOscilloscopeBox(
          pulseMode = uiState.pulseMode,
          isPoweredOn = uiState.soundEnabled,
          width = 140.dp,
          height = 38.dp,
        )
        TabletHeaderChip(
          label = historyLabel,
          contentDesc = historyCd,
          tag = "history_button",
          onClick = {
            view.performRetroHaptic(hapticsEnabled, HapticFeedbackConstants.KEYBOARD_TAP)
            onOpenHistory()
          },
          icon = { RetroClockIcon(tint = colors.brandInk, modifier = Modifier.size(16.dp)) },
        )
        TabletHeaderChip(
          label = stringResource(R.string.mode_sci_label),
          contentDesc = sciCd,
          tag = "scientific_mode_toggle",
          active = uiState.isScientificMode,
          role = Role.Switch,
          onClick = {
            view.performRetroHaptic(hapticsEnabled, HapticFeedbackConstants.KEYBOARD_TAP)
            onToggleScientificMode()
          },
          icon = {
            RetroSciIcon(
              tint = if (uiState.isScientificMode) colors.vfdGlowGreen else colors.brandInk,
              modifier = Modifier.size(15.dp),
            )
          },
        )
        TabletHeaderChip(
          label = "UNITS",
          contentDesc = converterCd,
          tag = "unit_converter_button",
          onClick = {
            view.performRetroHaptic(hapticsEnabled, HapticFeedbackConstants.KEYBOARD_TAP)
            onOpenConverter()
          },
          icon = { RetroRulerIcon(tint = colors.brandInk, modifier = Modifier.size(16.dp)) },
        )
        TabletLedSwitch(
          enabled = uiState.hapticsEnabled,
          labelOn = stringResource(R.string.haptic_on),
          labelOff = stringResource(R.string.haptic_off),
          contentDesc = hapticToggleCd,
          tag = "haptic_toggle_button",
          onToggle = {
            if (!uiState.hapticsEnabled) {
              view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
            }
            onToggleHaptics()
          },
        )
        TabletLedSwitch(
          enabled = uiState.soundEnabled,
          labelOn = stringResource(R.string.beep_on),
          labelOff = stringResource(R.string.beep_off),
          contentDesc = soundToggleCd,
          tag = "sound_toggle_button",
          onToggle = {
            view.performRetroHaptic(hapticsEnabled, HapticFeedbackConstants.KEYBOARD_TAP)
            onToggleSound()
          },
        )
      }
    } else {
      // Medium tablet portrait (600dp..839dp): stack live pulse wave neatly above utility controls
      Column(
        horizontalAlignment = Alignment.End,
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          RetroPulseOscilloscopeBox(
            pulseMode = uiState.pulseMode,
            isPoweredOn = uiState.soundEnabled,
            width = 144.dp,
            height = 36.dp,
          )
          TabletLedSwitch(
            enabled = uiState.hapticsEnabled,
            labelOn = stringResource(R.string.haptic_on),
            labelOff = stringResource(R.string.haptic_off),
            contentDesc = hapticToggleCd,
            tag = "haptic_toggle_button",
            onToggle = {
              if (!uiState.hapticsEnabled) {
                view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
              }
              onToggleHaptics()
            },
          )
          TabletLedSwitch(
            enabled = uiState.soundEnabled,
            labelOn = stringResource(R.string.beep_on),
            labelOff = stringResource(R.string.beep_off),
            contentDesc = soundToggleCd,
            tag = "sound_toggle_button",
            onToggle = {
              view.performRetroHaptic(hapticsEnabled, HapticFeedbackConstants.KEYBOARD_TAP)
              onToggleSound()
            },
          )
        }
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          TabletHeaderChip(
            label = historyLabel,
            contentDesc = historyCd,
            tag = "history_button",
            onClick = {
              view.performRetroHaptic(hapticsEnabled, HapticFeedbackConstants.KEYBOARD_TAP)
              onOpenHistory()
            },
            icon = { RetroClockIcon(tint = colors.brandInk, modifier = Modifier.size(15.dp)) },
          )
          TabletHeaderChip(
            label = stringResource(R.string.mode_sci_label),
            contentDesc = sciCd,
            tag = "scientific_mode_toggle",
            active = uiState.isScientificMode,
            role = Role.Switch,
            onClick = {
              view.performRetroHaptic(hapticsEnabled, HapticFeedbackConstants.KEYBOARD_TAP)
              onToggleScientificMode()
            },
            icon = {
              RetroSciIcon(
                tint = if (uiState.isScientificMode) colors.vfdGlowGreen else colors.brandInk,
                modifier = Modifier.size(14.dp),
              )
            },
          )
          TabletHeaderChip(
            label = "UNITS",
            contentDesc = converterCd,
            tag = "unit_converter_button",
            onClick = {
              view.performRetroHaptic(hapticsEnabled, HapticFeedbackConstants.KEYBOARD_TAP)
              onOpenConverter()
            },
            icon = { RetroRulerIcon(tint = colors.brandInk, modifier = Modifier.size(15.dp)) },
          )
        }
      }
    }
  }
}

@Composable
private fun TabletHeaderChip(
  label: String,
  contentDesc: String,
  tag: String,
  onClick: () -> Unit,
  active: Boolean = false,
  role: Role = Role.Button,
  icon: @Composable () -> Unit,
) {
  val colors = Rasio80Theme.colors
  val shape = RoundedCornerShape(7.dp)
  val interactionSource = remember { MutableInteractionSource() }
  val isHovered by interactionSource.collectIsHoveredAsState()

  Box(
    modifier =
      Modifier
        .minimumInteractiveComponentSize()
        .testTag(tag)
        .semantics { contentDescription = contentDesc }
        .hoverable(interactionSource = interactionSource)
        .clickable(
          interactionSource = interactionSource,
          indication = null,
          role = role,
          onClick = onClick,
        ),
    contentAlignment = Alignment.Center,
  ) {
    Row(
      modifier =
        Modifier
          .clip(shape)
          .background(
            when {
              active -> colors.bezelBg
              isHovered -> colors.casingLight
              else -> colors.toggleBg
            }
          )
          .border(
            width = if (active || isHovered) 1.5.dp else 1.dp,
            color =
              when {
                active -> colors.vfdRimGlow
                isHovered -> colors.brandInk
                else -> colors.toggleBorder
              },
            shape = shape,
          )
          .padding(horizontal = 11.dp, vertical = 7.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      if (role == Role.Switch) {
        Box(
          modifier =
            Modifier
              .size(7.dp)
              .clip(CircleShape)
              .background(if (active) colors.vfdGlowGreen else colors.ledOff),
        )
      }
      icon()
      Text(
        text = label,
        style = MaterialTheme.typography.labelMedium,
        color = if (active) colors.vfdGlowGreen else colors.brandInk,
      )
    }
  }
}

@Composable
private fun TabletLedSwitch(
  enabled: Boolean,
  labelOn: String,
  labelOff: String,
  contentDesc: String,
  tag: String,
  onToggle: () -> Unit,
) {
  val colors = Rasio80Theme.colors
  val shape = RoundedCornerShape(7.dp)
  val interactionSource = remember { MutableInteractionSource() }
  val isHovered by interactionSource.collectIsHoveredAsState()

  Box(
    modifier =
      Modifier
        .minimumInteractiveComponentSize()
        .testTag(tag)
        .semantics { contentDescription = contentDesc }
        .hoverable(interactionSource = interactionSource)
        .clickable(
          interactionSource = interactionSource,
          indication = null,
          role = Role.Switch,
          onClick = onToggle,
        ),
    contentAlignment = Alignment.Center,
  ) {
    Row(
      modifier =
        Modifier
          .clip(shape)
          .background(if (isHovered) colors.casingLight else colors.toggleBg)
          .border(
            width = if (isHovered) 1.5.dp else 1.dp,
            color = if (isHovered) colors.brandInk else colors.toggleBorder,
            shape = shape,
          )
          .padding(horizontal = 10.dp, vertical = 7.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Box(
        modifier =
          Modifier
            .size(9.dp)
            .drawBehind {
              if (enabled) {
                drawCircle(color = colors.ledOnGlow, radius = size.minDimension * 0.9f)
              }
            }
            .clip(CircleShape)
            .background(if (enabled) colors.ledOn else colors.ledOff),
      )
      Text(
        text = if (enabled) labelOn else labelOff,
        style = MaterialTheme.typography.labelMedium,
        color = colors.toggleText,
      )
    }
  }
}
