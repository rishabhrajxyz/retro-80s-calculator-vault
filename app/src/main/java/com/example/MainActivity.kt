package com.example

import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.view.KeyEvent
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.calculator.ActiveAppScreen
import com.example.calculator.CalcKey
import com.example.calculator.CalculatorViewModel
import com.example.calculator.HardwareTransitionPhase
import com.example.ui.RetroCalculatorScreen
import com.example.ui.components.PocketHardwareShell
import com.example.ui.components.ThalaTributeOverlay
import com.example.ui.converter.UnitConverterScreen
import com.example.ui.theme.Rasio80Theme
import com.example.vault.VaultViewModel
import com.example.vault.ui.VaultRootOverlay

class MainActivity : ComponentActivity() {
  private val viewModel: CalculatorViewModel by viewModels()
  private val vaultViewModel: VaultViewModel by viewModels()

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge(
      statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
      navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
    )
    viewModel.onEqualsIntercept = { calcState ->
      if (vaultViewModel.matchesSecretTrigger(calcState)) {
        vaultViewModel.onSecretTriggerMatched()
        true
      } else {
        false
      }
    }
    setContent {
      val uiState by viewModel.uiState.collectAsStateWithLifecycle()
      val vaultUiState by vaultViewModel.uiState.collectAsStateWithLifecycle()

      Rasio80Theme(
        displayTheme = uiState.displayTheme,
        hapticsEnabled = uiState.hapticsEnabled,
      ) {
        LaunchedEffect(vaultUiState.isVisible) {
          if (vaultUiState.isVisible) {
            window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
          } else {
            window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
          }
        }

        BackHandler(
          enabled =
            !vaultUiState.isVisible &&
              uiState.activeScreen == ActiveAppScreen.CALCULATOR &&
              !uiState.isHistoryOpen,
        ) {
          if (uiState.hardwareTransition.phase == HardwareTransitionPhase.CLOSING) {
            finishWithRetroExit()
          } else {
            viewModel.requestHardwareClose()
          }
        }

        PocketHardwareShell(
          transitionState = uiState.hardwareTransition,
          onOpenComplete = { runId -> viewModel.onHardwareOpenFinished(runId) },
          onCloseComplete = { finishWithRetroExit() },
        ) {
          Box(modifier = Modifier.fillMaxSize()) {
            AnimatedContent(
              targetState = uiState.activeScreen,
              transitionSpec = {
                fadeIn(animationSpec = tween(180)) togetherWith fadeOut(animationSpec = tween(150))
              },
              label = "screen_transition",
            ) { screen ->
              when (screen) {
                ActiveAppScreen.CALCULATOR -> {
                  RetroCalculatorScreen(
                    uiState = uiState,
                    onKeyPress = { key -> viewModel.onKeyPress(key) },
                    onToggleSound = { viewModel.onToggleSound() },
                    onToggleHaptics = { viewModel.onToggleHaptics() },
                    onCycleDisplayTheme = { viewModel.onCycleDisplayTheme() },
                    onCycleSoundEffect = { viewModel.onCycleSoundEffect() },
                    onRecallLastResult = { viewModel.onRecallLastResult() },
                    onOpenHistory = { viewModel.onOpenHistory() },
                    onCloseHistory = { viewModel.onCloseHistory() },
                    onSelectHistoryEntry = { entry -> viewModel.onSelectHistoryEntry(entry) },
                    onClearHistory = { viewModel.onClearHistory() },
                    onOpenConverter = { viewModel.onOpenConverter() },
                    onToggleScientificMode = { viewModel.onToggleScientificMode() },
                  )
                }
                ActiveAppScreen.UNIT_CONVERTER -> {
                  UnitConverterScreen(
                    state = uiState.converter,
                    onSelectCategory = { cat -> viewModel.onSelectConverterCategory(cat) },
                    onSelectFromUnit = { unit -> viewModel.onSelectFromUnit(unit) },
                    onSelectToUnit = { unit -> viewModel.onSelectToUnit(unit) },
                    onSelectField = { field -> viewModel.onSelectConverterField(field) },
                    onSelectTipField = { field -> viewModel.onSelectTipField(field) },
                    onKeyPress = { key -> viewModel.onConverterKeyPress(key) },
                    onBack = { viewModel.onCloseConverter() },
                  )
                }
              }
            }

            ThalaTributeOverlay(tributeState = uiState.thalaTribute)
            VaultRootOverlay(uiState = vaultUiState, vaultViewModel = vaultViewModel)
          }
        }
      }
    }
  }

  private fun finishWithRetroExit() {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
      overrideActivityTransition(
        OVERRIDE_TRANSITION_CLOSE,
        R.anim.retro_close_enter,
        R.anim.retro_close_exit,
      )
      finish()
    } else {
      finish()
      @Suppress("DEPRECATION")
      overridePendingTransition(R.anim.retro_close_enter, R.anim.retro_close_exit)
    }
  }

  override fun onRestart() {
    super.onRestart()
    viewModel.onAppReopened()
  }

  override fun onStop() {
    super.onStop()
    if (!isChangingConfigurations) {
      viewModel.onAppBackgrounded()
      vaultViewModel.lockVault()
    }
  }

  override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
    if (vaultViewModel.uiState.value.isVisible) {
      return super.onKeyDown(keyCode, event)
    }
    if (keyCode == KeyEvent.KEYCODE_ESCAPE) {
      val state = viewModel.uiState.value
      when {
        state.isHistoryOpen -> {
          viewModel.onCloseHistory()
          return true
        }
        state.activeScreen == ActiveAppScreen.UNIT_CONVERTER -> {
          viewModel.onCloseConverter()
          return true
        }
      }
    }
    val mappedKey = mapHardwareKey(keyCode, event)
    if (mappedKey != null) {
      viewModel.onKeyPress(mappedKey, fromHardwareKeyboard = true)
      return true
    }
    return super.onKeyDown(keyCode, event)
  }

  private fun mapHardwareKey(keyCode: Int, event: KeyEvent?): CalcKey? {
    val unicodeChar = event?.unicodeChar?.toChar()
    when (unicodeChar) {
      '0' -> return CalcKey.ZERO
      '1' -> return CalcKey.ONE
      '2' -> return CalcKey.TWO
      '3' -> return CalcKey.THREE
      '4' -> return CalcKey.FOUR
      '5' -> return CalcKey.FIVE
      '6' -> return CalcKey.SIX
      '7' -> return CalcKey.SEVEN
      '8' -> return CalcKey.EIGHT
      '9' -> return CalcKey.NINE
      '.' -> return CalcKey.DECIMAL
      '+' -> return CalcKey.ADD
      '-' -> return CalcKey.SUBTRACT
      '*' -> return CalcKey.MULTIPLY
      '/' -> return CalcKey.DIVIDE
      '%' -> return CalcKey.PERCENT
      '=' -> return CalcKey.EQUALS
      '^' -> return CalcKey.POWER
      '(', ')' -> return CalcKey.PARENS
      '!' -> return CalcKey.FACTORIAL
      'c', 'C' -> return CalcKey.CLEAR
    }

    return when (keyCode) {
      KeyEvent.KEYCODE_ENTER, KeyEvent.KEYCODE_NUMPAD_ENTER -> CalcKey.EQUALS
      KeyEvent.KEYCODE_DEL -> CalcKey.BACKSPACE
      KeyEvent.KEYCODE_ESCAPE -> CalcKey.CLEAR
      KeyEvent.KEYCODE_DPAD_UP -> CalcKey.NAV_UP
      KeyEvent.KEYCODE_DPAD_DOWN -> CalcKey.NAV_DOWN
      KeyEvent.KEYCODE_NUMPAD_ADD -> CalcKey.ADD
      KeyEvent.KEYCODE_NUMPAD_SUBTRACT -> CalcKey.SUBTRACT
      KeyEvent.KEYCODE_NUMPAD_MULTIPLY -> CalcKey.MULTIPLY
      KeyEvent.KEYCODE_NUMPAD_DIVIDE -> CalcKey.DIVIDE
      KeyEvent.KEYCODE_NUMPAD_DOT -> CalcKey.DECIMAL
      else -> null
    }
  }
}
