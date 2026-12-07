package com.example.ui

import android.view.HapticFeedbackConstants
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.calculator.AngleMode
import com.example.calculator.CalcKey
import com.example.calculator.CalculatorUiState
import com.example.calculator.HistoryEntry
import com.example.calculator.KeyVariant
import com.example.calculator.PulseWaveMode
import com.example.ui.components.RetroClockIcon
import com.example.ui.components.RetroHistoryOverlay
import com.example.ui.components.RetroKeyButton
import com.example.ui.components.RetroPulseOscilloscopeBox
import com.example.ui.components.RetroRulerIcon
import com.example.ui.components.RetroSciIcon
import com.example.ui.components.RetroUtilityBar
import com.example.ui.components.VfdDisplay
import com.example.ui.layout.CalculatorLayoutMode
import com.example.ui.layout.KeyScale
import com.example.ui.layout.RetroWindowMetrics
import com.example.ui.theme.OrbitronFontFamily
import com.example.ui.theme.Rasio80Theme
import com.example.ui.theme.ShareTechMonoFontFamily
import com.example.ui.theme.performRetroHaptic

internal val PORTRAIT_KEYPAD_ROWS: List<List<CalcKey>> =
  listOf(
    listOf(CalcKey.CLEAR, CalcKey.BACKSPACE, CalcKey.PERCENT, CalcKey.DIVIDE),
    listOf(CalcKey.SEVEN, CalcKey.EIGHT, CalcKey.NINE, CalcKey.MULTIPLY),
    listOf(CalcKey.FOUR, CalcKey.FIVE, CalcKey.SIX, CalcKey.SUBTRACT),
    listOf(CalcKey.ONE, CalcKey.TWO, CalcKey.THREE, CalcKey.ADD),
    listOf(CalcKey.SIGN, CalcKey.ZERO, CalcKey.DECIMAL, CalcKey.EQUALS),
  )

internal val SCIENTIFIC_STANDARD_ROWS: List<List<CalcKey>> =
  listOf(
    listOf(CalcKey.CLEAR, CalcKey.BACKSPACE, CalcKey.PERCENT, CalcKey.DIVIDE),
    listOf(CalcKey.SEVEN, CalcKey.EIGHT, CalcKey.NINE, CalcKey.MULTIPLY),
    listOf(CalcKey.FOUR, CalcKey.FIVE, CalcKey.SIX, CalcKey.SUBTRACT),
    listOf(CalcKey.ONE, CalcKey.TWO, CalcKey.THREE, CalcKey.ADD),
    listOf(CalcKey.PARENS, CalcKey.ZERO, CalcKey.DECIMAL, CalcKey.EQUALS),
  )

internal val SCIENTIFIC_PRIMARY_ROWS: List<List<CalcKey>> =
  listOf(
    listOf(CalcKey.SECOND_TOGGLE, CalcKey.ANGLE_MODE, CalcKey.SQRT, CalcKey.ABS),
    listOf(CalcKey.SIN, CalcKey.COS, CalcKey.TAN, CalcKey.PI),
    listOf(CalcKey.LN, CalcKey.LOG, CalcKey.RECIPROCAL, CalcKey.EULER),
    listOf(CalcKey.EXP_E, CalcKey.SQUARE, CalcKey.POWER, CalcKey.SIGN),
  )

internal val SCIENTIFIC_SECONDARY_ROWS: List<List<CalcKey>> =
  listOf(
    listOf(CalcKey.SECOND_TOGGLE, CalcKey.ANGLE_MODE, CalcKey.CUBE_ROOT, CalcKey.FACTORIAL),
    listOf(CalcKey.ASIN, CalcKey.ACOS, CalcKey.ATAN, CalcKey.PI),
    listOf(CalcKey.SINH, CalcKey.COSH, CalcKey.TANH, CalcKey.EULER),
    listOf(CalcKey.TWO_POW, CalcKey.CUBE, CalcKey.TEN_POW, CalcKey.SIGN),
  )

@Composable
fun RetroCalculatorScreen(
  uiState: CalculatorUiState,
  onKeyPress: (CalcKey) -> Unit,
  onToggleSound: () -> Unit,
  onToggleHaptics: () -> Unit,
  onCycleDisplayTheme: () -> Unit,
  onCycleSoundEffect: () -> Unit,
  onRecallLastResult: () -> Unit,
  onOpenHistory: () -> Unit,
  onCloseHistory: () -> Unit,
  onSelectHistoryEntry: (HistoryEntry) -> Unit,
  onClearHistory: () -> Unit,
  onOpenConverter: () -> Unit,
  onToggleScientificMode: () -> Unit,
  modifier: Modifier = Modifier,
) {
  BoxWithConstraints(
    modifier = modifier.fillMaxSize(),
    contentAlignment = Alignment.Center,
  ) {
    val metrics = RetroWindowMetrics.from(maxWidth = maxWidth, maxHeight = maxHeight)

    CalculatorCasingSurface(
      roundedCorners = 0.dp,
      showOuterBorder = false,
      modifier = Modifier.fillMaxSize(),
    ) {
      when (metrics.calculatorLayoutMode) {
        CalculatorLayoutMode.TABLET -> {
          val horizontalPad = if (metrics.isExpandedTablet) 28.dp else 22.dp
          val verticalPad = if (metrics.isTabletPortrait) 18.dp else 14.dp
          TabletCalculatorBody(
            uiState = uiState,
            metrics = metrics,
            onKeyPress = onKeyPress,
            onToggleSound = onToggleSound,
            onToggleHaptics = onToggleHaptics,
            onCycleDisplayTheme = onCycleDisplayTheme,
            onCycleSoundEffect = onCycleSoundEffect,
            onRecallLastResult = onRecallLastResult,
            onOpenHistory = onOpenHistory,
            onOpenConverter = onOpenConverter,
            onToggleScientificMode = onToggleScientificMode,
            modifier =
              Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = horizontalPad, vertical = verticalPad),
          )
        }

        CalculatorLayoutMode.PHONE_LANDSCAPE -> {
          LandscapeScientificBody(
            uiState = uiState,
            compactHeight = metrics.isCompactHeight,
            onKeyPress = onKeyPress,
            onToggleSound = onToggleSound,
            onToggleHaptics = onToggleHaptics,
            onCycleDisplayTheme = onCycleDisplayTheme,
            onCycleSoundEffect = onCycleSoundEffect,
            onRecallLastResult = onRecallLastResult,
            onOpenHistory = onOpenHistory,
            onOpenConverter = onOpenConverter,
            onToggleScientificMode = onToggleScientificMode,
            modifier =
              Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 16.dp, vertical = if (metrics.isCompactHeight) 6.dp else 12.dp),
          )
        }

        CalculatorLayoutMode.PHONE_PORTRAIT -> {
          PortraitCalculatorBody(
            uiState = uiState,
            onKeyPress = onKeyPress,
            onToggleSound = onToggleSound,
            onToggleHaptics = onToggleHaptics,
            onCycleDisplayTheme = onCycleDisplayTheme,
            onCycleSoundEffect = onCycleSoundEffect,
            onRecallLastResult = onRecallLastResult,
            onOpenHistory = onOpenHistory,
            onOpenConverter = onOpenConverter,
            onToggleScientificMode = onToggleScientificMode,
            modifier =
              Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 20.dp, vertical = 12.dp),
          )
        }
      }
    }

    // Session History VFD Modal Overlay (scales up cleanly on tablets)
    AnimatedVisibility(
      visible = uiState.isHistoryOpen,
      enter = fadeIn(),
      exit = fadeOut(),
    ) {
      RetroHistoryOverlay(
        entries = uiState.calculator.sessionHistory,
        isTablet = metrics.isTablet,
        onSelectEntry = onSelectHistoryEntry,
        onClearHistory = onClearHistory,
        onDismiss = onCloseHistory,
      )
    }
  }
}

@Composable
private fun CalculatorCasingSurface(
  roundedCorners: Dp,
  showOuterBorder: Boolean,
  modifier: Modifier = Modifier,
  content: @Composable () -> Unit,
) {
  val colors = Rasio80Theme.colors
  val shape = RoundedCornerShape(roundedCorners)

  Box(
    modifier =
      modifier
        .clip(shape)
        .background(
          brush = Brush.linearGradient(colors = listOf(colors.casingLight, colors.casingMain))
        )
        .drawBehind {
          drawRect(
            brush =
              Brush.verticalGradient(
                colors = listOf(colors.casingHighlight, Color.Transparent),
                startY = 0f,
                endY = 6.dp.toPx(),
              ),
            size = Size(size.width, 6.dp.toPx()),
          )
          val bottomShadeHeight = 10.dp.toPx()
          drawRect(
            brush =
              Brush.verticalGradient(
                colors = listOf(Color.Transparent, colors.casingShadow),
                startY = size.height - bottomShadeHeight,
                endY = size.height,
              ),
            topLeft = Offset(0f, size.height - bottomShadeHeight),
            size = Size(size.width, bottomShadeHeight),
          )
        }
        .then(
          if (showOuterBorder) {
            Modifier.border(width = 2.dp, color = colors.casingBorder, shape = shape)
          } else {
            Modifier
          }
        ),
  ) {
    content()
  }
}

@Composable
private fun PortraitCalculatorBody(
  uiState: CalculatorUiState,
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
  val isScientific = uiState.isScientificMode
  val vfdHeight by
    animateDpAsState(
      targetValue = if (isScientific) 88.dp else 112.dp,
      animationSpec = tween(durationMillis = 200),
      label = "portrait_vfd_height",
    )
  val sciRows =
    if (uiState.calculator.isSecondFunctions) SCIENTIFIC_SECONDARY_ROWS else SCIENTIFIC_PRIMARY_ROWS

  Column(
    modifier = modifier,
    verticalArrangement = Arrangement.SpaceBetween,
  ) {
    Column(modifier = Modifier.fillMaxWidth()) {
      BrandHeaderRow(
        soundEnabled = uiState.soundEnabled,
        hapticsEnabled = uiState.hapticsEnabled,
        pulseMode = uiState.pulseMode,
        onToggleSound = onToggleSound,
        onToggleHaptics = onToggleHaptics,
      )
      Spacer(modifier = Modifier.height(if (isScientific) 6.dp else 8.dp))
      RetroRainbowStripe()
      Spacer(modifier = Modifier.height(4.dp))
      RetroUtilityBar(
        historyCount = uiState.calculator.sessionHistory.size,
        isScientificMode = isScientific,
        onOpenHistory = onOpenHistory,
        onToggleScientificMode = onToggleScientificMode,
        onOpenConverter = onOpenConverter,
      )
      Spacer(modifier = Modifier.height(4.dp))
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
      )
    }

    Spacer(modifier = Modifier.height(if (isScientific) 8.dp else 12.dp))

    AnimatedContent(
      targetState = isScientific,
      transitionSpec = {
        fadeIn(animationSpec = tween(180)) togetherWith fadeOut(animationSpec = tween(140))
      },
      modifier = Modifier.fillMaxWidth().weight(1f),
      label = "portrait_keypad_mode",
    ) { scientificActive ->
      if (scientificActive) {
        // Stack compact 4x4 scientific rows directly above the 4x5 standard keypad
        Column(
          modifier = Modifier.fillMaxSize(),
          verticalArrangement = Arrangement.spacedBy(7.dp),
        ) {
          ScientificKeypadGrid(
            rows = sciRows,
            angleMode = uiState.calculator.angleMode,
            isSecondActive = uiState.calculator.isSecondFunctions,
            hardwarePressedKey = uiState.hardwarePressedKey,
            onKeyPress = onKeyPress,
            keyScale = KeyScale.COMPACT,
            rowSpacing = 5.dp,
            columnSpacing = 7.dp,
            modifier = Modifier.fillMaxWidth().weight(0.76f),
          )
          KeypadGrid(
            rows = SCIENTIFIC_STANDARD_ROWS,
            hardwarePressedKey = uiState.hardwarePressedKey,
            onKeyPress = onKeyPress,
            keyScale = KeyScale.COMPACT,
            rowSpacing = 6.dp,
            columnSpacing = 8.dp,
            modifier = Modifier.fillMaxWidth().weight(1f),
          )
        }
      } else {
        KeypadGrid(
          rows = PORTRAIT_KEYPAD_ROWS,
          hardwarePressedKey = uiState.hardwarePressedKey,
          onKeyPress = onKeyPress,
          keyScale = KeyScale.STANDARD,
          modifier = Modifier.fillMaxSize(),
        )
      }
    }

    Spacer(modifier = Modifier.height(if (isScientific) 6.dp else 10.dp))

    HardwareFooterRow()
  }
}

@Composable
private fun LandscapeScientificBody(
  uiState: CalculatorUiState,
  compactHeight: Boolean,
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

  val sciRows =
    if (uiState.calculator.isSecondFunctions) SCIENTIFIC_SECONDARY_ROWS else SCIENTIFIC_PRIMARY_ROWS

  Column(
    modifier = modifier,
    verticalArrangement = Arrangement.spacedBy(if (compactHeight) 6.dp else 10.dp),
  ) {
    // Compact Landscape Hardware Header with Brand Link, History, SCI Toggle, Unit Converter & Beep Toggle
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        // Clickable RASIO-80* Brand Badge
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          modifier =
            Modifier
              .clip(RoundedCornerShape(6.dp))
              .testTag("brand_title_link")
              .semantics { contentDescription = instagramLinkCd }
              .clickable(
                role = Role.Button,
                onClick = {
                  view.performRetroHaptic(hapticsEnabled, HapticFeedbackConstants.KEYBOARD_TAP)
                  runCatching { uriHandler.openUri(instagramUrl) }
                },
              )
              .padding(vertical = 2.dp),
        ) {
          Text(
            text = stringResource(R.string.brand_title),
            fontFamily = OrbitronFontFamily,
            fontWeight = FontWeight.Black,
            fontSize = if (compactHeight) 16.sp else 19.sp,
            letterSpacing = 1.sp,
            color = colors.brandInk,
          )
          Box(
            modifier =
              Modifier
                .clip(RoundedCornerShape(4.dp))
                .background(colors.modelBadgeBg)
                .padding(horizontal = 5.dp, vertical = 1.dp),
          ) {
            Text(
              text = stringResource(R.string.brand_model),
              style = MaterialTheme.typography.labelSmall,
              color = colors.modelBadgeText,
            )
          }
        }

        // History Clock Button
        CompactUtilityChip(
          label =
            if (uiState.calculator.sessionHistory.isNotEmpty()) {
              "HISTORY (${uiState.calculator.sessionHistory.size})"
            } else {
              "HISTORY"
            },
          contentDesc = historyCd,
          tag = "history_button",
          onClick = {
            view.performRetroHaptic(hapticsEnabled, HapticFeedbackConstants.KEYBOARD_TAP)
            onOpenHistory()
          },
          icon = { RetroClockIcon(tint = colors.brandInk, modifier = Modifier.size(14.dp)) },
        )

        // Standard / Scientific Toggle Chip
        CompactUtilityChip(
          label = stringResource(R.string.mode_sci_label),
          contentDesc = sciCd,
          tag = "scientific_mode_toggle",
          active = uiState.isScientificMode,
          onClick = {
            view.performRetroHaptic(hapticsEnabled, HapticFeedbackConstants.KEYBOARD_TAP)
            onToggleScientificMode()
          },
          icon = {
            RetroSciIcon(
              tint = if (uiState.isScientificMode) colors.vfdGlowGreen else colors.brandInk,
              modifier = Modifier.size(13.dp),
            )
          },
        )
      }

      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        // Unit Converter Ruler Button
        CompactUtilityChip(
          label = "UNITS",
          contentDesc = converterCd,
          tag = "unit_converter_button",
          onClick = {
            view.performRetroHaptic(hapticsEnabled, HapticFeedbackConstants.KEYBOARD_TAP)
            onOpenConverter()
          },
          icon = { RetroRulerIcon(tint = colors.brandInk, modifier = Modifier.size(14.dp)) },
        )

        // Tactile Haptics LED Toggle
        Row(
          modifier =
            Modifier
              .clip(RoundedCornerShape(5.dp))
              .background(colors.toggleBg)
              .border(width = 1.dp, color = colors.toggleBorder, shape = RoundedCornerShape(5.dp))
              .testTag("haptic_toggle_button")
              .semantics { contentDescription = hapticToggleCd }
              .clickable(
                role = Role.Switch,
                onClick = {
                  if (!uiState.hapticsEnabled) {
                    view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                  }
                  onToggleHaptics()
                },
              )
              .padding(horizontal = 7.dp, vertical = 4.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
          Box(
            modifier =
              Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(if (uiState.hapticsEnabled) colors.ledOn else colors.ledOff),
          )
          Text(
            text = stringResource(if (uiState.hapticsEnabled) R.string.haptic_on else R.string.haptic_off),
            style = MaterialTheme.typography.labelSmall,
            color = colors.toggleText,
          )
        }

        // Beep LED Toggle
        Row(
          modifier =
            Modifier
              .clip(RoundedCornerShape(5.dp))
              .background(colors.toggleBg)
              .border(width = 1.dp, color = colors.toggleBorder, shape = RoundedCornerShape(5.dp))
              .testTag("sound_toggle_button")
              .semantics { contentDescription = soundToggleCd }
              .clickable(
                role = Role.Switch,
                onClick = {
                  view.performRetroHaptic(hapticsEnabled, HapticFeedbackConstants.KEYBOARD_TAP)
                  onToggleSound()
                },
              )
              .padding(horizontal = 8.dp, vertical = 4.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
          Box(
            modifier =
              Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(if (uiState.soundEnabled) colors.ledOn else colors.ledOff),
          )
          Text(
            text = stringResource(if (uiState.soundEnabled) R.string.beep_on else R.string.beep_off),
            style = MaterialTheme.typography.labelSmall,
            color = colors.toggleText,
          )
        }
      }
    }

    RetroRainbowStripe(height = 4.dp)

    // Full-Width Glowing VFD Display (shows DEG/RAD indicator only when Scientific mode is active)
    VfdDisplay(
      formattedValue = uiState.calculator.formattedDisplay,
      historyText = uiState.calculator.historyText,
      lastCalculatedResult = uiState.calculator.formattedLastResult,
      activeOperator = uiState.calculator.operator,
      hasError = uiState.calculator.hasError,
      activeSoundEffect = uiState.soundEffect,
      displayTheme = uiState.displayTheme,
      angleMode = if (uiState.isScientificMode) uiState.calculator.angleMode else null,
      onRecallLastResult = onRecallLastResult,
      onCycleSoundEffect = onCycleSoundEffect,
      onCycleDisplayTheme = onCycleDisplayTheme,
      screenHeight = if (compactHeight) 74.dp else 104.dp,
    )

    AnimatedContent(
      targetState = uiState.isScientificMode,
      transitionSpec = {
        fadeIn(animationSpec = tween(180)) togetherWith fadeOut(animationSpec = tween(140))
      },
      modifier = Modifier.fillMaxWidth().weight(1f),
      label = "landscape_keypad_mode",
    ) { scientificActive ->
      if (scientificActive) {
        // Dual-Panel Scientific (Left 4x4) + Standard with () (Right 4x5) Keypad
        Row(
          modifier = Modifier.fillMaxSize(),
          horizontalArrangement = Arrangement.spacedBy(if (compactHeight) 10.dp else 14.dp),
        ) {
          ScientificKeypadGrid(
            rows = sciRows,
            angleMode = uiState.calculator.angleMode,
            isSecondActive = uiState.calculator.isSecondFunctions,
            hardwarePressedKey = uiState.hardwarePressedKey,
            onKeyPress = onKeyPress,
            keyScale = KeyScale.COMPACT,
            rowSpacing = if (compactHeight) 6.dp else 10.dp,
            columnSpacing = if (compactHeight) 6.dp else 10.dp,
            modifier = Modifier.weight(1f).fillMaxHeight(),
          )

          KeypadGrid(
            rows = SCIENTIFIC_STANDARD_ROWS,
            hardwarePressedKey = uiState.hardwarePressedKey,
            onKeyPress = onKeyPress,
            keyScale = if (compactHeight) KeyScale.COMPACT else KeyScale.STANDARD,
            rowSpacing = if (compactHeight) 5.dp else 8.dp,
            columnSpacing = if (compactHeight) 6.dp else 10.dp,
            modifier = Modifier.weight(1.05f).fillMaxHeight(),
          )
        }
      } else {
        // Clean full-width Standard 4x5 Keypad
        KeypadGrid(
          rows = PORTRAIT_KEYPAD_ROWS,
          hardwarePressedKey = uiState.hardwarePressedKey,
          onKeyPress = onKeyPress,
          keyScale = if (compactHeight) KeyScale.COMPACT else KeyScale.STANDARD,
          rowSpacing = if (compactHeight) 5.dp else 8.dp,
          columnSpacing = if (compactHeight) 8.dp else 12.dp,
          modifier = Modifier.fillMaxSize(),
        )
      }
    }
  }
}

@Composable
private fun CompactUtilityChip(
  label: String,
  contentDesc: String,
  tag: String,
  onClick: () -> Unit,
  active: Boolean = false,
  icon: @Composable () -> Unit,
) {
  val colors = Rasio80Theme.colors
  val shape = RoundedCornerShape(5.dp)
  Row(
    modifier =
      Modifier
        .clip(shape)
        .background(if (active) colors.bezelBg else colors.toggleBg)
        .border(
          width = 1.dp,
          color = if (active) colors.vfdRimGlow else colors.toggleBorder,
          shape = shape,
        )
        .testTag(tag)
        .semantics { contentDescription = contentDesc }
        .clickable(role = Role.Button, onClick = onClick)
        .padding(horizontal = 8.dp, vertical = 4.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(5.dp),
  ) {
    if (active) {
      Box(
        modifier =
          Modifier
            .size(6.dp)
            .clip(CircleShape)
            .background(colors.vfdGlowGreen),
      )
    }
    icon()
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall,
      color = if (active) colors.vfdGlowGreen else colors.brandInk,
    )
  }
}

@Composable
private fun BrandHeaderRow(
  soundEnabled: Boolean,
  hapticsEnabled: Boolean,
  pulseMode: PulseWaveMode,
  onToggleSound: () -> Unit,
  onToggleHaptics: () -> Unit,
) {
  val colors = Rasio80Theme.colors
  val view = LocalView.current
  val uriHandler = LocalUriHandler.current
  val instagramUrl = stringResource(R.string.brand_instagram_url)
  val instagramLinkCd = stringResource(R.string.cd_brand_instagram_link)
  val soundToggleCd =
    stringResource(if (soundEnabled) R.string.cd_toggle_sound_on else R.string.cd_toggle_sound_off)
  val hapticToggleCd =
    stringResource(if (hapticsEnabled) R.string.cd_toggle_haptics_on else R.string.cd_toggle_haptics_off)

  Row(
    modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Column(
      modifier = Modifier.weight(1f).padding(end = 8.dp),
    ) {
      Column(
        modifier =
          Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(6.dp))
            .testTag("brand_title_link")
            .semantics { contentDescription = instagramLinkCd }
            .clickable(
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
            fontSize = 21.sp,
            letterSpacing = 1.2.sp,
            color = colors.brandInk,
          )
          Box(
            modifier =
              Modifier
                .clip(RoundedCornerShape(4.dp))
                .background(colors.modelBadgeBg)
                .padding(horizontal = 6.dp, vertical = 2.dp),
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
          fontSize = 8.sp,
          lineHeight = 10.sp,
          letterSpacing = 0.3.sp,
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

    Column(
      horizontalAlignment = Alignment.End,
      verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      RetroPulseOscilloscopeBox(
        pulseMode = pulseMode,
        isPoweredOn = soundEnabled,
      )

      Row(
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Box(
          modifier =
            Modifier
              .minimumInteractiveComponentSize()
              .testTag("haptic_toggle_button")
              .semantics { contentDescription = hapticToggleCd }
              .clickable(
                role = Role.Switch,
                onClick = {
                  if (!hapticsEnabled) {
                    view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                  }
                  onToggleHaptics()
                },
              ),
          contentAlignment = Alignment.CenterEnd,
        ) {
          Row(
            modifier =
              Modifier
                .clip(RoundedCornerShape(5.dp))
                .background(colors.toggleBg)
                .border(width = 1.dp, color = colors.toggleBorder, shape = RoundedCornerShape(5.dp))
                .padding(horizontal = 6.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Box(
              modifier =
                Modifier
                  .size(7.dp)
                  .drawBehind {
                    if (hapticsEnabled) {
                      drawCircle(color = colors.ledOnGlow, radius = size.minDimension * 0.9f)
                    }
                  }
                  .clip(CircleShape)
                  .background(if (hapticsEnabled) colors.ledOn else colors.ledOff),
            )
            Text(
              text = stringResource(if (hapticsEnabled) R.string.haptic_on else R.string.haptic_off),
              style = MaterialTheme.typography.labelSmall,
              color = colors.toggleText,
            )
          }
        }

        Box(
          modifier =
            Modifier
              .minimumInteractiveComponentSize()
              .testTag("sound_toggle_button")
              .semantics { contentDescription = soundToggleCd }
              .clickable(
                role = Role.Switch,
                onClick = {
                  view.performRetroHaptic(hapticsEnabled, HapticFeedbackConstants.KEYBOARD_TAP)
                  onToggleSound()
                },
              ),
          contentAlignment = Alignment.CenterEnd,
        ) {
          Row(
            modifier =
              Modifier
                .clip(RoundedCornerShape(5.dp))
                .background(colors.toggleBg)
                .border(width = 1.dp, color = colors.toggleBorder, shape = RoundedCornerShape(5.dp))
                .padding(horizontal = 7.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
          ) {
            Box(
              modifier =
                Modifier
                  .size(7.dp)
                  .drawBehind {
                    if (soundEnabled) {
                      drawCircle(color = colors.ledOnGlow, radius = size.minDimension * 0.9f)
                    }
                  }
                  .clip(CircleShape)
                  .background(if (soundEnabled) colors.ledOn else colors.ledOff),
            )
            Text(
              text = stringResource(if (soundEnabled) R.string.beep_on else R.string.beep_off),
              style = MaterialTheme.typography.labelSmall,
              color = colors.toggleText,
            )
          }
        }
      }
    }
  }
}

@Composable
internal fun RetroRainbowStripe(height: Dp = 6.dp) {
  val colors = Rasio80Theme.colors
  Row(
    modifier = Modifier.fillMaxWidth().height(height).clip(RoundedCornerShape(50)),
  ) {
    Box(modifier = Modifier.weight(1f).fillMaxHeight().background(colors.stripeRed))
    Box(modifier = Modifier.weight(1f).fillMaxHeight().background(colors.stripeOrange))
    Box(modifier = Modifier.weight(1f).fillMaxHeight().background(colors.stripeYellow))
    Box(modifier = Modifier.weight(1f).fillMaxHeight().background(colors.stripeCyan))
  }
}

@Composable
internal fun ScientificKeypadGrid(
  rows: List<List<CalcKey>>,
  angleMode: AngleMode,
  isSecondActive: Boolean,
  hardwarePressedKey: CalcKey?,
  onKeyPress: (CalcKey) -> Unit,
  keyScale: KeyScale,
  rowSpacing: Dp,
  columnSpacing: Dp,
  modifier: Modifier = Modifier,
) {
  val keyMinHeight =
    when (keyScale) {
      KeyScale.COMPACT -> 40.dp
      KeyScale.STANDARD -> 48.dp
      KeyScale.TABLET -> 58.dp
    }
  Column(
    modifier = modifier.testTag("scientific_keypad_grid"),
    verticalArrangement = Arrangement.spacedBy(rowSpacing),
  ) {
    rows.forEach { rowKeys ->
      Row(
        modifier = Modifier.fillMaxWidth().weight(1f),
        horizontalArrangement = Arrangement.spacedBy(columnSpacing),
      ) {
        rowKeys.forEach { calcKey ->
          val labelOverride =
            when (calcKey) {
              CalcKey.ANGLE_MODE -> angleMode.toggle().label
              else -> null
            }
          val variantOverride =
            when {
              calcKey == CalcKey.SECOND_TOGGLE && isSecondActive -> KeyVariant.SCIENTIFIC_ACTIVE
              calcKey == CalcKey.SIGN -> KeyVariant.SCIENTIFIC
              else -> null
            }
          RetroKeyButton(
            calcKey = calcKey,
            accessibilityLabel = keyAccessibilityLabel(calcKey),
            isExternallyPressed = hardwarePressedKey == calcKey,
            onClick = { onKeyPress(calcKey) },
            labelOverride = labelOverride,
            variantOverride = variantOverride,
            minHeight = keyMinHeight,
            keyScale = keyScale,
            modifier = Modifier.weight(1f).fillMaxHeight(),
          )
        }
      }
    }
  }
}

@Composable
internal fun KeypadGrid(
  rows: List<List<CalcKey>>,
  hardwarePressedKey: CalcKey?,
  onKeyPress: (CalcKey) -> Unit,
  modifier: Modifier = Modifier,
  keyScale: KeyScale = KeyScale.STANDARD,
  rowSpacing: Dp = 11.dp,
  columnSpacing: Dp = 11.dp,
) {
  val keyMinHeight =
    when (keyScale) {
      KeyScale.COMPACT -> 36.dp
      KeyScale.STANDARD -> 52.dp
      KeyScale.TABLET -> 58.dp
    }
  Column(
    modifier = modifier.testTag("keypad_grid"),
    verticalArrangement = Arrangement.spacedBy(rowSpacing),
  ) {
    rows.forEach { rowKeys ->
      Row(
        modifier = Modifier.fillMaxWidth().weight(1f),
        horizontalArrangement = Arrangement.spacedBy(columnSpacing),
      ) {
        rowKeys.forEach { calcKey ->
          RetroKeyButton(
            calcKey = calcKey,
            accessibilityLabel = keyAccessibilityLabel(calcKey),
            isExternallyPressed = hardwarePressedKey == calcKey,
            onClick = { onKeyPress(calcKey) },
            minHeight = keyMinHeight,
            keyScale = keyScale,
            modifier = Modifier.weight(1f).fillMaxHeight(),
          )
        }
      }
    }
  }
}

@Composable
internal fun HardwareFooterRow() {
  val colors = Rasio80Theme.colors
  val buzzerCd = stringResource(R.string.cd_piezo_buzzer)

  Row(
    modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(
      text = stringResource(R.string.footer_credit),
      style = MaterialTheme.typography.labelSmall,
      color = colors.brandSubtle,
    )

    Row(
      horizontalArrangement = Arrangement.spacedBy(4.dp),
      verticalAlignment = Alignment.CenterVertically,
      modifier = Modifier.semantics { contentDescription = buzzerCd },
    ) {
      repeat(5) {
        Box(
          modifier =
            Modifier
              .width(4.dp)
              .height(10.dp)
              .clip(RoundedCornerShape(50))
              .background(colors.speakerSlotDark)
              .drawBehind {
                drawLine(
                  color = colors.speakerSlotHighlight,
                  start = Offset(0f, size.height),
                  end = Offset(size.width, size.height),
                  strokeWidth = 1.dp.toPx(),
                )
              },
        )
      }
    }
  }
}

@Composable
private fun keyAccessibilityLabel(key: CalcKey): String =
  when (key) {
    CalcKey.CLEAR -> stringResource(R.string.cd_key_clear)
    CalcKey.BACKSPACE -> stringResource(R.string.cd_key_backspace)
    CalcKey.PERCENT -> stringResource(R.string.cd_key_percent)
    CalcKey.DIVIDE -> stringResource(R.string.cd_key_divide)
    CalcKey.MULTIPLY -> stringResource(R.string.cd_key_multiply)
    CalcKey.SUBTRACT -> stringResource(R.string.cd_key_subtract)
    CalcKey.ADD -> stringResource(R.string.cd_key_add)
    CalcKey.SIGN -> stringResource(R.string.cd_key_sign)
    CalcKey.PARENS -> stringResource(R.string.cd_key_parens)
    CalcKey.DECIMAL -> stringResource(R.string.cd_key_decimal)
    CalcKey.EQUALS -> stringResource(R.string.cd_key_equals)
    CalcKey.SECOND_TOGGLE -> stringResource(R.string.cd_toggle_second_fn)
    CalcKey.ANGLE_MODE -> stringResource(R.string.cd_toggle_angle_mode)
    else -> key.label
  }
