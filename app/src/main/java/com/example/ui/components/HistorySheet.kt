package com.example.ui.components

import android.view.HapticFeedbackConstants
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.calculator.HistoryEntry
import com.example.ui.theme.Rasio80Theme
import com.example.ui.theme.Vt323FontFamily
import com.example.ui.theme.performRetroHaptic

@Composable
fun RetroHistoryOverlay(
  entries: List<HistoryEntry>,
  onSelectEntry: (HistoryEntry) -> Unit,
  onClearHistory: () -> Unit,
  onDismiss: () -> Unit,
  isTablet: Boolean = false,
) {
  BackHandler(onBack = onDismiss)

  val colors = Rasio80Theme.colors
  val hapticsEnabled = Rasio80Theme.hapticsEnabled
  val view = LocalView.current
  val cardShape = RoundedCornerShape(if (isTablet) 22.dp else 18.dp)
  val screenShape = RoundedCornerShape(if (isTablet) 12.dp else 10.dp)

  Box(
    modifier =
      Modifier
        .fillMaxSize()
        .background(Color(0xAA0D0E12))
        .clickable(onClick = onDismiss)
        .padding(if (isTablet) 32.dp else 20.dp),
    contentAlignment = Alignment.Center,
  ) {
    Column(
      modifier =
        Modifier
          .widthIn(max = if (isTablet) 600.dp else 460.dp)
          .fillMaxWidth()
          .fillMaxHeight(if (isTablet) 0.78f else 0.76f)
          .clip(cardShape)
          .background(
            brush = Brush.linearGradient(colors = listOf(colors.casingLight, colors.casingMain))
          )
          .border(width = 2.dp, color = colors.casingBorder, shape = cardShape)
          .clickable(enabled = false, onClick = {})
          .padding(if (isTablet) 22.dp else 16.dp),
    ) {
      // Header Bar
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          RetroClockIcon(tint = colors.brandInk, modifier = Modifier.padding(end = 2.dp))
          Text(
            text = stringResource(R.string.history_title),
            style = MaterialTheme.typography.titleMedium,
            color = colors.brandInk,
          )
        }

        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          if (entries.isNotEmpty()) {
            Box(
              modifier =
                Modifier
                  .minimumInteractiveComponentSize()
                  .testTag("history_clear_button")
                  .clickable(
                    role = Role.Button,
                    onClick = {
                      view.performRetroHaptic(hapticsEnabled, HapticFeedbackConstants.KEYBOARD_TAP)
                      onClearHistory()
                    },
                  ),
              contentAlignment = Alignment.Center,
            ) {
              Text(
                text = stringResource(R.string.history_clear),
                style = MaterialTheme.typography.labelSmall,
                color = colors.clearKey.text,
                modifier =
                  Modifier
                    .clip(RoundedCornerShape(5.dp))
                    .background(colors.clearKey.faceTop)
                    .padding(horizontal = 10.dp, vertical = 5.dp),
              )
            }
          }

          IconButton(
            onClick = {
              view.performRetroHaptic(hapticsEnabled, HapticFeedbackConstants.KEYBOARD_TAP)
              onDismiss()
            },
            modifier = Modifier.testTag("history_close_button"),
          ) {
            Icon(
              imageVector = Icons.Default.Close,
              contentDescription = stringResource(R.string.cd_close_history),
              tint = colors.brandInk,
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(6.dp))

      // Dark Bezel + Glowing Green VFD History Log
      Box(
        modifier =
          Modifier
            .fillMaxWidth()
            .weight(1f)
            .clip(RoundedCornerShape(12.dp))
            .background(colors.bezelBg)
            .border(width = 2.dp, color = colors.bezelBorder, shape = RoundedCornerShape(12.dp))
            .padding(10.dp),
      ) {
        Box(
          modifier =
            Modifier
              .fillMaxSize()
              .clip(screenShape)
              .background(
                brush = Brush.radialGradient(colors = listOf(colors.vfdCenter, colors.vfdEdge))
              )
              .border(width = 1.dp, color = colors.vfdRimGlow, shape = screenShape),
        ) {
          if (entries.isEmpty()) {
            Box(
              modifier = Modifier.fillMaxSize().padding(20.dp),
              contentAlignment = Alignment.Center,
            ) {
              Text(
                text = stringResource(R.string.history_empty),
                style =
                  TextStyle(
                    fontFamily = Vt323FontFamily,
                    fontSize = if (isTablet) 26.sp else 22.sp,
                    color = colors.vfdGlowGreen.copy(alpha = 0.7f),
                    shadow = Shadow(color = colors.vfdTextBloom, blurRadius = 8f),
                  ),
                textAlign = TextAlign.Center,
              )
            }
          } else {
            LazyColumn(
              modifier =
                Modifier
                  .fillMaxSize()
                  .padding(
                    horizontal = if (isTablet) 16.dp else 12.dp,
                    vertical = if (isTablet) 12.dp else 8.dp,
                  ),
              verticalArrangement = Arrangement.spacedBy(if (isTablet) 8.dp else 6.dp),
            ) {
              items(entries, key = { it.id }) { entry ->
                Column(
                  modifier =
                    Modifier
                      .fillMaxWidth()
                      .clip(RoundedCornerShape(6.dp))
                      .clickable(
                        role = Role.Button,
                        onClick = {
                          view.performRetroHaptic(hapticsEnabled, HapticFeedbackConstants.KEYBOARD_TAP)
                          onSelectEntry(entry)
                        },
                      )
                      .padding(horizontal = 8.dp, vertical = if (isTablet) 10.dp else 8.dp),
                  horizontalAlignment = Alignment.End,
                ) {
                  Text(
                    text = entry.expression,
                    style =
                      TextStyle(
                        fontFamily = Vt323FontFamily,
                        fontSize = if (isTablet) 24.sp else 20.sp,
                        color = colors.vfdGlowGreen.copy(alpha = 0.72f),
                        shadow = Shadow(color = colors.vfdTextBloom, blurRadius = 6f),
                      ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                  Text(
                    text = "= ${entry.formattedResult}",
                    style =
                      TextStyle(
                        fontFamily = Vt323FontFamily,
                        fontSize = if (isTablet) 38.sp else 30.sp,
                        color = colors.vfdGlowGreen,
                        shadow = Shadow(color = colors.vfdTextBloom, blurRadius = 10f),
                      ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
                HorizontalDivider(color = colors.vfdBadgeBorder.copy(alpha = 0.35f))
              }
            }
          }

          // Subtle CRT Scanlines Overlay
          Canvas(modifier = Modifier.fillMaxSize()) {
            val stepPx = 4.dp.toPx()
            val lineHeightPx = 1.6.dp.toPx()
            var y = stepPx * 0.5f
            while (y < size.height) {
              drawRect(
                color = colors.vfdScanline.copy(alpha = 0.16f),
                topLeft = Offset(0f, y),
                size = Size(size.width, lineHeightPx),
              )
              y += stepPx
            }
          }
        }
      }

      if (entries.isNotEmpty()) {
        Spacer(modifier = Modifier.height(6.dp))
        Text(
          text = stringResource(R.string.history_tap_hint),
          style = MaterialTheme.typography.labelSmall,
          color = colors.brandSubtle,
          textAlign = TextAlign.Center,
          modifier = Modifier.fillMaxWidth(),
        )
      }
    }
  }
}
