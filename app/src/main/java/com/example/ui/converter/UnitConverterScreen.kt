package com.example.ui.converter

import android.view.HapticFeedbackConstants
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.calculator.CalcKey
import com.example.converter.ConverterCategory
import com.example.converter.ConverterField
import com.example.converter.MeasurementUnit
import com.example.converter.TipField
import com.example.converter.UnitConverterState
import com.example.ui.components.RetroKeyButton
import com.example.ui.layout.KeyScale
import com.example.ui.layout.RetroWindowMetrics
import com.example.ui.theme.OrbitronFontFamily
import com.example.ui.theme.Rasio80Theme
import com.example.ui.theme.Vt323FontFamily
import com.example.ui.theme.performRetroHaptic

private val CONVERTER_KEYPAD_ROWS: List<List<CalcKey>> =
  listOf(
    listOf(CalcKey.SEVEN, CalcKey.EIGHT, CalcKey.NINE, CalcKey.CLEAR),
    listOf(CalcKey.FOUR, CalcKey.FIVE, CalcKey.SIX, CalcKey.BACKSPACE),
    listOf(CalcKey.ONE, CalcKey.TWO, CalcKey.THREE, CalcKey.NAV_UP),
    listOf(CalcKey.SIGN, CalcKey.ZERO, CalcKey.DECIMAL, CalcKey.NAV_DOWN),
  )

@Composable
fun UnitConverterScreen(
  state: UnitConverterState,
  onSelectCategory: (ConverterCategory) -> Unit,
  onSelectFromUnit: (MeasurementUnit) -> Unit,
  onSelectToUnit: (MeasurementUnit) -> Unit,
  onSelectField: (ConverterField) -> Unit,
  onSelectTipField: (TipField) -> Unit,
  onKeyPress: (CalcKey) -> Unit,
  onBack: () -> Unit,
  modifier: Modifier = Modifier,
) {
  BackHandler(onBack = onBack)

  val colors = Rasio80Theme.colors

  BoxWithConstraints(
    modifier =
      modifier
        .fillMaxSize()
        .background(
          brush = Brush.linearGradient(colors = listOf(colors.casingLight, colors.casingMain))
        )
        .windowInsetsPadding(WindowInsets.safeDrawing),
  ) {
    val metrics = RetroWindowMetrics.from(maxWidth = maxWidth, maxHeight = maxHeight)
    val isTablet = metrics.isTablet
    val isWideLayout = isTablet || metrics.isCompactHeight || maxWidth >= 600.dp
    val isCompactHeight = metrics.isCompactHeight

    val horizontalPad =
      when {
        metrics.isExpandedTablet -> 28.dp
        isTablet -> 22.dp
        else -> 16.dp
      }
    val verticalPad =
      when {
        isTablet -> 16.dp
        isWideLayout -> 8.dp
        else -> 12.dp
      }

    Column(
      modifier =
        Modifier
          .fillMaxSize()
          .padding(horizontal = horizontalPad, vertical = verticalPad),
    ) {
      ConverterTopBar(onBack = onBack, isTablet = isTablet)

      // 80s Rainbow Stripe
      Row(
        modifier =
          Modifier
            .fillMaxWidth()
            .height(if (isTablet) 6.dp else 4.dp)
            .clip(RoundedCornerShape(50)),
      ) {
        Box(modifier = Modifier.weight(1f).fillMaxHeight().background(colors.stripeRed))
        Box(modifier = Modifier.weight(1f).fillMaxHeight().background(colors.stripeOrange))
        Box(modifier = Modifier.weight(1f).fillMaxHeight().background(colors.stripeYellow))
        Box(modifier = Modifier.weight(1f).fillMaxHeight().background(colors.stripeCyan))
      }

      Spacer(modifier = Modifier.height(if (isTablet) 12.dp else 8.dp))

      CategoryTabStrip(
        selected = state.category,
        isTablet = isTablet,
        onSelect = onSelectCategory,
      )

      Spacer(modifier = Modifier.height(if (isTablet) 14.dp else 10.dp))

      if (isWideLayout) {
        // Landscape / Tablet dual-pane layout in authentic 80s hardware style
        Row(
          modifier = Modifier.fillMaxWidth().weight(1f),
          horizontalArrangement = Arrangement.spacedBy(if (isTablet) 22.dp else 16.dp),
        ) {
          VfdConversionPanel(
            state = state,
            isTablet = isTablet,
            onSelectFromUnit = onSelectFromUnit,
            onSelectToUnit = onSelectToUnit,
            onSelectField = onSelectField,
            onSelectTipField = onSelectTipField,
            modifier = Modifier.weight(if (metrics.isExpandedTablet) 1.18f else 1.1f).fillMaxHeight(),
          )

          ConverterKeypad(
            onKeyPress = onKeyPress,
            keyScale = metrics.keyScale,
            rowSpacing =
              when {
                isTablet -> 14.dp
                isCompactHeight -> 7.dp
                else -> 10.dp
              },
            colSpacing = if (isTablet) 14.dp else 10.dp,
            modifier = Modifier.weight(if (metrics.isExpandedTablet) 0.82f else 0.9f).fillMaxHeight(),
          )
        }
      } else {
        // Portrait phone stacked layout: VFD conversion card on top + tactile 4x4 keypad below
        VfdConversionPanel(
          state = state,
          isTablet = false,
          onSelectFromUnit = onSelectFromUnit,
          onSelectToUnit = onSelectToUnit,
          onSelectField = onSelectField,
          onSelectTipField = onSelectTipField,
          modifier = Modifier.fillMaxWidth().weight(1.05f),
        )

        Spacer(modifier = Modifier.height(12.dp))

        ConverterKeypad(
          onKeyPress = onKeyPress,
          keyScale = KeyScale.STANDARD,
          rowSpacing = 10.dp,
          colSpacing = 10.dp,
          modifier = Modifier.fillMaxWidth().weight(0.95f),
        )
      }
    }
  }
}

@Composable
private fun ConverterTopBar(
  onBack: () -> Unit,
  isTablet: Boolean,
) {
  val colors = Rasio80Theme.colors
  val hapticsEnabled = Rasio80Theme.hapticsEnabled
  val view = LocalView.current

  Row(
    modifier = Modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Row(verticalAlignment = Alignment.CenterVertically) {
      IconButton(
        onClick = {
          view.performRetroHaptic(hapticsEnabled, HapticFeedbackConstants.KEYBOARD_TAP)
          onBack()
        },
        modifier = Modifier.testTag("converter_back_button"),
      ) {
        Icon(
          imageVector = Icons.AutoMirrored.Filled.ArrowBack,
          contentDescription = stringResource(R.string.cd_back_to_calculator),
          tint = colors.brandInk,
        )
      }
      Text(
        text = stringResource(R.string.converter_title),
        fontFamily = OrbitronFontFamily,
        fontWeight = FontWeight.Black,
        fontSize = if (isTablet) 24.sp else 18.sp,
        letterSpacing = 1.2.sp,
        color = colors.brandInk,
      )
    }

    Box(
      modifier =
        Modifier
          .clip(RoundedCornerShape(4.dp))
          .background(colors.modelBadgeBg)
          .padding(horizontal = if (isTablet) 8.dp else 6.dp, vertical = if (isTablet) 3.dp else 2.dp),
    ) {
      Text(
        text = stringResource(R.string.brand_model),
        style = MaterialTheme.typography.labelSmall,
        color = colors.modelBadgeText,
      )
    }
  }
}

@Composable
private fun CategoryTabStrip(
  selected: ConverterCategory,
  isTablet: Boolean,
  onSelect: (ConverterCategory) -> Unit,
) {
  val colors = Rasio80Theme.colors
  val hapticsEnabled = Rasio80Theme.hapticsEnabled
  val view = LocalView.current

  LazyRow(
    modifier = Modifier.fillMaxWidth().testTag("converter_category_tabs"),
    horizontalArrangement = Arrangement.spacedBy(if (isTablet) 10.dp else 8.dp),
    contentPadding = PaddingValues(horizontal = 2.dp),
  ) {
    items(ConverterCategory.entries, key = { it.name }) { category ->
      val isSelected = category == selected
      val pillShape = RoundedCornerShape(if (isTablet) 10.dp else 8.dp)
      val interactionSource = remember { MutableInteractionSource() }
      val isHovered by interactionSource.collectIsHoveredAsState()

      Box(
        modifier =
          Modifier
            .minimumInteractiveComponentSize()
            .clip(pillShape)
            .background(
              when {
                isSelected -> colors.bezelBg
                isHovered -> colors.casingLight
                else -> colors.toggleBg
              }
            )
            .border(
              width = if (isSelected || isHovered) 1.5.dp else 1.dp,
              color =
                when {
                  isSelected -> colors.vfdRimGlow
                  isHovered -> colors.brandInk
                  else -> colors.toggleBorder
                },
              shape = pillShape,
            )
            .testTag("cat_tab_${category.name.lowercase()}")
            .hoverable(interactionSource = interactionSource)
            .clickable(
              interactionSource = interactionSource,
              indication = null,
              role = Role.Tab,
              onClick = {
                view.performRetroHaptic(hapticsEnabled, HapticFeedbackConstants.KEYBOARD_TAP)
                onSelect(category)
              },
            )
            .padding(
              horizontal = if (isTablet) 18.dp else 14.dp,
              vertical = if (isTablet) 10.dp else 8.dp,
            ),
        contentAlignment = Alignment.Center,
      ) {
        Text(
          text = category.label.uppercase(),
          style =
            if (isTablet) {
              MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold)
            } else {
              MaterialTheme.typography.labelMedium
            },
          color = if (isSelected) colors.vfdGlowGreen else colors.brandInk,
        )
      }
    }
  }
}

@Composable
private fun VfdConversionPanel(
  state: UnitConverterState,
  isTablet: Boolean,
  onSelectFromUnit: (MeasurementUnit) -> Unit,
  onSelectToUnit: (MeasurementUnit) -> Unit,
  onSelectField: (ConverterField) -> Unit,
  onSelectTipField: (TipField) -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = Rasio80Theme.colors
  val bezelShape = RoundedCornerShape(if (isTablet) 18.dp else 14.dp)
  val screenShape = RoundedCornerShape(if (isTablet) 10.dp else 8.dp)

  Box(
    modifier =
      modifier
        .clip(bezelShape)
        .background(colors.bezelBg)
        .border(width = 2.dp, color = colors.bezelBorder, shape = bezelShape)
        .padding(if (isTablet) 14.dp else 10.dp),
  ) {
    Box(
      modifier =
        Modifier
          .fillMaxSize()
          .clip(screenShape)
          .background(brush = Brush.radialGradient(colors = listOf(colors.vfdCenter, colors.vfdEdge)))
          .border(width = 1.dp, color = colors.vfdRimGlow, shape = screenShape),
    ) {
      if (state.category == ConverterCategory.TIP) {
        TipConverterVfdContent(
          state = state,
          isTablet = isTablet,
          onSelectTipField = onSelectTipField,
        )
      } else {
        StandardUnitsVfdContent(
          state = state,
          isTablet = isTablet,
          onSelectFromUnit = onSelectFromUnit,
          onSelectToUnit = onSelectToUnit,
          onSelectField = onSelectField,
        )
      }

      // Subtle CRT scanline overlay
      Canvas(modifier = Modifier.fillMaxSize()) {
        val stepPx = 4.dp.toPx()
        val lineHeightPx = 1.5.dp.toPx()
        var y = stepPx * 0.5f
        while (y < size.height) {
          drawRect(
            color = colors.vfdScanline.copy(alpha = 0.14f),
            topLeft = Offset(0f, y),
            size = Size(size.width, lineHeightPx),
          )
          y += stepPx
        }
      }
    }
  }
}

@Composable
private fun StandardUnitsVfdContent(
  state: UnitConverterState,
  isTablet: Boolean,
  onSelectFromUnit: (MeasurementUnit) -> Unit,
  onSelectToUnit: (MeasurementUnit) -> Unit,
  onSelectField: (ConverterField) -> Unit,
) {
  val colors = Rasio80Theme.colors
  val hapticsEnabled = Rasio80Theme.hapticsEnabled
  val view = LocalView.current

  Column(
    modifier =
      Modifier
        .fillMaxSize()
        .padding(
          horizontal = if (isTablet) 16.dp else 12.dp,
          vertical = if (isTablet) 12.dp else 8.dp,
        ),
  ) {
    // Primary FROM unit slot
    UnitEditableSlot(
      unit = state.fromUnit,
      availableUnits = state.activeUnitList,
      valueText = state.topInput,
      isFocused = state.activeField == ConverterField.TOP,
      isTablet = isTablet,
      dropdownTag = "from_unit_dropdown",
      valueTag = "converter_top_value",
      onSelectUnit = onSelectFromUnit,
      onClickSlot = { onSelectField(ConverterField.TOP) },
    )

    HorizontalDivider(
      color = colors.vfdBadgeBorder.copy(alpha = 0.55f),
      modifier = Modifier.padding(vertical = if (isTablet) 6.dp else 4.dp),
    )

    // Primary TO unit slot
    UnitEditableSlot(
      unit = state.toUnit,
      availableUnits = state.activeUnitList,
      valueText = state.bottomInput,
      isFocused = state.activeField == ConverterField.BOTTOM,
      isTablet = isTablet,
      dropdownTag = "to_unit_dropdown",
      valueTag = "converter_bottom_value",
      onSelectUnit = onSelectToUnit,
      onClickSlot = { onSelectField(ConverterField.BOTTOM) },
    )

    HorizontalDivider(
      color = colors.vfdBadgeBorder.copy(alpha = 0.4f),
      modifier = Modifier.padding(vertical = if (isTablet) 6.dp else 4.dp),
    )

    // Scrollable Live All-Units Comparison Table
    LazyColumn(
      modifier = Modifier.fillMaxWidth().weight(1f),
      verticalArrangement = Arrangement.spacedBy(if (isTablet) 4.dp else 2.dp),
    ) {
      items(state.allOtherUnitConversions, key = { it.unit.id }) { row ->
        Row(
          modifier =
            Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(4.dp))
              .clickable(
                role = Role.Button,
                onClick = {
                  view.performRetroHaptic(hapticsEnabled, HapticFeedbackConstants.KEYBOARD_TAP)
                  onSelectToUnit(row.unit)
                },
              )
              .padding(horizontal = 6.dp, vertical = if (isTablet) 8.dp else 5.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = row.unit.name,
            style = if (isTablet) MaterialTheme.typography.bodyMedium else MaterialTheme.typography.labelMedium,
            color = colors.vfdGlowGreen.copy(alpha = 0.72f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(0.45f),
          )
          Text(
            text = "${row.formattedValue} ${row.unit.symbol}",
            style =
              TextStyle(
                fontFamily = Vt323FontFamily,
                fontSize = if (isTablet) 26.sp else 21.sp,
                color = colors.vfdGlowGreen.copy(alpha = 0.88f),
                shadow = Shadow(color = colors.vfdTextBloom, blurRadius = 6f),
              ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(0.55f),
          )
        }
      }
    }
  }
}

@Composable
private fun UnitEditableSlot(
  unit: MeasurementUnit,
  availableUnits: List<MeasurementUnit>,
  valueText: String,
  isFocused: Boolean,
  isTablet: Boolean,
  dropdownTag: String,
  valueTag: String,
  onSelectUnit: (MeasurementUnit) -> Unit,
  onClickSlot: () -> Unit,
) {
  val colors = Rasio80Theme.colors
  val hapticsEnabled = Rasio80Theme.hapticsEnabled
  val view = LocalView.current
  var menuExpanded by remember { mutableStateOf(false) }

  Column(
    modifier =
      Modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(6.dp))
        .background(if (isFocused) colors.vfdGlowGreen.copy(alpha = 0.09f) else colors.vfdEdge.copy(alpha = 0.0f))
        .clickable(onClick = onClickSlot)
        .padding(horizontal = 6.dp, vertical = if (isTablet) 6.dp else 4.dp),
  ) {
    Box {
      Row(
        modifier =
          Modifier
            .clip(RoundedCornerShape(4.dp))
            .testTag(dropdownTag)
            .clickable(
              role = Role.DropdownList,
              onClick = {
                view.performRetroHaptic(hapticsEnabled, HapticFeedbackConstants.KEYBOARD_TAP)
                menuExpanded = true
              },
            )
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = unit.name,
          style = if (isTablet) MaterialTheme.typography.bodyMedium else MaterialTheme.typography.labelMedium,
          color = if (isFocused) colors.vfdGlowGreen else colors.vfdGlowGreen.copy(alpha = 0.78f),
        )
        Icon(
          imageVector = Icons.Default.ArrowDropDown,
          contentDescription = stringResource(R.string.cd_unit_selector),
          tint = colors.vfdGlowGreen,
        )
      }

      DropdownMenu(
        expanded = menuExpanded,
        onDismissRequest = { menuExpanded = false },
      ) {
        availableUnits.forEach { option ->
          DropdownMenuItem(
            text = { Text("${option.name} (${option.symbol})") },
            onClick = {
              menuExpanded = false
              onSelectUnit(option)
            },
          )
        }
      }
    }

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.End,
      verticalAlignment = Alignment.Bottom,
    ) {
      val cursor = if (isFocused) "|" else ""
      val valueFontSize =
        if (isTablet) {
          if (valueText.length > 13) 34.sp else 44.sp
        } else {
          if (valueText.length > 13) 26.sp else 34.sp
        }
      Text(
        text = "$valueText$cursor",
        style =
          TextStyle(
            fontFamily = Vt323FontFamily,
            fontSize = valueFontSize,
            color = colors.vfdGlowGreen,
            shadow = Shadow(color = colors.vfdTextBloom, blurRadius = 10f),
          ),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.testTag(valueTag),
      )
      Text(
        text = " ${unit.symbol}",
        style =
          TextStyle(
            fontFamily = Vt323FontFamily,
            fontSize = if (isTablet) 28.sp else 22.sp,
            color = colors.vfdGlowGreen.copy(alpha = 0.78f),
          ),
        modifier = Modifier.padding(bottom = 3.dp),
      )
    }
  }
}

@Composable
private fun TipConverterVfdContent(
  state: UnitConverterState,
  isTablet: Boolean,
  onSelectTipField: (TipField) -> Unit,
) {
  val colors = Rasio80Theme.colors

  Column(
    modifier = Modifier.fillMaxSize().padding(if (isTablet) 18.dp else 12.dp),
    verticalArrangement = Arrangement.SpaceBetween,
  ) {
    Column(verticalArrangement = Arrangement.spacedBy(if (isTablet) 10.dp else 6.dp)) {
      TipInputRow(
        label = stringResource(R.string.tip_bill_label),
        value = state.billInput,
        suffix = "",
        isFocused = state.activeTipField == TipField.BILL,
        isTablet = isTablet,
        tag = "tip_bill_row",
        onClick = { onSelectTipField(TipField.BILL) },
      )
      TipInputRow(
        label = stringResource(R.string.tip_percent_label),
        value = state.tipPercentInput,
        suffix = "%",
        isFocused = state.activeTipField == TipField.TIP_PERCENT,
        isTablet = isTablet,
        tag = "tip_percent_row",
        onClick = { onSelectTipField(TipField.TIP_PERCENT) },
      )
      TipInputRow(
        label = stringResource(R.string.tip_split_label),
        value = state.splitPeopleInput,
        suffix = "×",
        isFocused = state.activeTipField == TipField.SPLIT_PEOPLE,
        isTablet = isTablet,
        tag = "tip_split_row",
        onClick = { onSelectTipField(TipField.SPLIT_PEOPLE) },
      )
    }

    HorizontalDivider(color = colors.vfdBadgeBorder.copy(alpha = 0.6f))

    Column(verticalArrangement = Arrangement.spacedBy(if (isTablet) 8.dp else 4.dp)) {
      TipOutputRow(
        label = stringResource(R.string.tip_result_tip),
        value = state.tipAmountFormatted,
        emphasized = false,
        isTablet = isTablet,
      )
      TipOutputRow(
        label = stringResource(R.string.tip_result_total),
        value = state.totalWithTipFormatted,
        emphasized = false,
        isTablet = isTablet,
      )
      TipOutputRow(
        label = stringResource(R.string.tip_result_per_person),
        value = state.perPersonFormatted,
        emphasized = true,
        isTablet = isTablet,
      )
    }
  }
}

@Composable
private fun TipInputRow(
  label: String,
  value: String,
  suffix: String,
  isFocused: Boolean,
  isTablet: Boolean,
  tag: String,
  onClick: () -> Unit,
) {
  val colors = Rasio80Theme.colors
  Row(
    modifier =
      Modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(6.dp))
        .background(if (isFocused) colors.vfdGlowGreen.copy(alpha = 0.12f) else colors.vfdEdge.copy(alpha = 0f))
        .testTag(tag)
        .clickable(onClick = onClick)
        .padding(horizontal = 10.dp, vertical = if (isTablet) 8.dp else 5.dp),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(
      text = label,
      style = if (isTablet) MaterialTheme.typography.bodyMedium else MaterialTheme.typography.labelMedium,
      color = if (isFocused) colors.vfdGlowGreen else colors.vfdGlowGreen.copy(alpha = 0.72f),
    )
    Text(
      text = "$value${if (isFocused) "|" else ""}$suffix",
      style =
        TextStyle(
          fontFamily = Vt323FontFamily,
          fontSize = if (isTablet) 36.sp else 28.sp,
          color = colors.vfdGlowGreen,
          shadow = Shadow(color = colors.vfdTextBloom, blurRadius = 8f),
        ),
    )
  }
}

@Composable
private fun TipOutputRow(
  label: String,
  value: String,
  emphasized: Boolean,
  isTablet: Boolean,
) {
  val colors = Rasio80Theme.colors
  Row(
    modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(
      text = label,
      style = if (isTablet) MaterialTheme.typography.bodyMedium else MaterialTheme.typography.labelMedium,
      color = colors.vfdGlowGreen.copy(alpha = if (emphasized) 0.95f else 0.72f),
    )
    Text(
      text = value,
      style =
        TextStyle(
          fontFamily = Vt323FontFamily,
          fontSize =
            when {
              isTablet && emphasized -> 40.sp
              isTablet -> 30.sp
              emphasized -> 30.sp
              else -> 23.sp
            },
          color = colors.vfdGlowGreen,
          shadow = Shadow(color = colors.vfdTextBloom, blurRadius = if (emphasized) 12f else 6f),
        ),
    )
  }
}

@Composable
private fun ConverterKeypad(
  onKeyPress: (CalcKey) -> Unit,
  keyScale: KeyScale,
  rowSpacing: Dp,
  colSpacing: Dp,
  modifier: Modifier = Modifier,
) {
  val keyMinHeight =
    when (keyScale) {
      KeyScale.COMPACT -> 46.dp
      KeyScale.STANDARD -> 52.dp
      KeyScale.TABLET -> 60.dp
    }

  Column(
    modifier = modifier.testTag("converter_keypad"),
    verticalArrangement = Arrangement.spacedBy(rowSpacing),
  ) {
    CONVERTER_KEYPAD_ROWS.forEach { rowKeys ->
      Row(
        modifier = Modifier.fillMaxWidth().weight(1f),
        horizontalArrangement = Arrangement.spacedBy(colSpacing),
      ) {
        rowKeys.forEach { key ->
          val cd =
            when (key) {
              CalcKey.CLEAR -> stringResource(R.string.cd_key_clear)
              CalcKey.BACKSPACE -> stringResource(R.string.cd_key_backspace)
              CalcKey.SIGN -> stringResource(R.string.cd_key_sign)
              CalcKey.DECIMAL -> stringResource(R.string.cd_key_decimal)
              CalcKey.NAV_UP -> stringResource(R.string.cd_conv_up)
              CalcKey.NAV_DOWN -> stringResource(R.string.cd_conv_down)
              else -> key.label
            }
          RetroKeyButton(
            calcKey = key,
            accessibilityLabel = cd,
            isExternallyPressed = false,
            onClick = { onKeyPress(key) },
            labelOverride = if (key == CalcKey.CLEAR) "C" else null,
            minHeight = keyMinHeight,
            keyScale = keyScale,
            modifier = Modifier.weight(1f).fillMaxHeight(),
          )
        }
      }
    }
  }
}
