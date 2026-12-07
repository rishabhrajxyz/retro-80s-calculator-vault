package com.example.calculator

import android.app.Application
import android.content.Context
import android.os.SystemClock
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.RetroAudioSynthesizer
import com.example.audio.RetroSoundEffect
import com.example.audio.ThalaAudioPlayer
import com.example.converter.ConverterCategory
import com.example.converter.ConverterField
import com.example.converter.MeasurementUnit
import com.example.converter.TipField
import com.example.converter.UnitConverterEngine
import com.example.converter.UnitConverterState
import com.example.ui.theme.RetroDisplayTheme
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class ActiveAppScreen {
  CALCULATOR,
  UNIT_CONVERTER,
}

enum class PulseWaveMode {
  IDLE_BLUE,
  ADD_GREEN,
  SUBTRACT_RED,
}

enum class HardwareTransitionPhase {
  OPENING,
  IDLE,
  CLOSING,
}

data class HardwareTransitionState(
  val phase: HardwareTransitionPhase = HardwareTransitionPhase.OPENING,
  val runId: Long = 1L,
  val isQuickResume: Boolean = false,
)

data class ThalaTributeState(
  val isActive: Boolean = false,
  val runId: Long = 0L,
  val startedAtElapsedMs: Long = 0L,
  val durationMs: Long = CalculatorViewModel.THALA_PARADE_DURATION_MS,
)

data class CalculatorUiState(
  val activeScreen: ActiveAppScreen = ActiveAppScreen.CALCULATOR,
  val isHistoryOpen: Boolean = false,
  val isScientificMode: Boolean = false,
  val calculator: CalculatorState = CalculatorState(),
  val converter: UnitConverterState = UnitConverterState(),
  val soundEnabled: Boolean = true,
  val hapticsEnabled: Boolean = true,
  val displayTheme: RetroDisplayTheme = RetroDisplayTheme.VFD_GREEN,
  val soundEffect: RetroSoundEffect = RetroSoundEffect.PIANO_80S,
  val pulseMode: PulseWaveMode = PulseWaveMode.IDLE_BLUE,
  val hardwarePressedKey: CalcKey? = null,
  val thalaTribute: ThalaTributeState = ThalaTributeState(),
  val hardwareTransition: HardwareTransitionState = HardwareTransitionState(),
)

class CalculatorViewModel(application: Application) : AndroidViewModel(application) {
  private val prefs = application.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
  private val synthesizer = RetroAudioSynthesizer()
  private val thalaAudioPlayer = ThalaAudioPlayer()
  private var keyHighlightJob: Job? = null
  private var pulseIdleJob: Job? = null
  private var thalaTributeJob: Job? = null
  private var thalaRunCounter = 0L
  private var transitionRunCounter = 1L

  /** Optional additive hook checked only when '=' is pressed. */
  var onEqualsIntercept: ((CalculatorState) -> Boolean)? = null

  private val initialEffect: RetroSoundEffect = advanceAndSaveSoundEffect()

  private val _uiState =
    MutableStateFlow(
      CalculatorUiState(
        soundEnabled = prefs.getBoolean(KEY_SOUND_ENABLED, true),
        hapticsEnabled = prefs.getBoolean(KEY_HAPTICS_ENABLED, true),
        displayTheme = RetroDisplayTheme.fromId(prefs.getInt(KEY_DISPLAY_THEME_ID, 0)),
        soundEffect = initialEffect,
      )
    )
  val uiState: StateFlow<CalculatorUiState> = _uiState.asStateFlow()

  init {
    synthesizer.prewarmEffect(initialEffect)
  }

  fun onAppReopened() {
    val nextEffect = advanceAndSaveSoundEffect()
    synthesizer.prewarmEffect(nextEffect)
    val nextRunId = ++transitionRunCounter
    _uiState.update {
      it.copy(
        soundEffect = nextEffect,
        hardwareTransition =
          HardwareTransitionState(
            phase = HardwareTransitionPhase.OPENING,
            runId = nextRunId,
            isQuickResume = true,
          ),
      )
    }
  }

  fun onAppBackgrounded() {
    stopThalaTribute()
    if (_uiState.value.hardwareTransition.phase == HardwareTransitionPhase.CLOSING) {
      _uiState.update {
        it.copy(
          hardwareTransition =
            it.hardwareTransition.copy(phase = HardwareTransitionPhase.IDLE)
        )
      }
    }
  }

  fun onHardwareOpenFinished(runId: Long) {
    _uiState.update { state ->
      if (
        state.hardwareTransition.phase == HardwareTransitionPhase.OPENING &&
          state.hardwareTransition.runId == runId
      ) {
        state.copy(
          hardwareTransition =
            state.hardwareTransition.copy(phase = HardwareTransitionPhase.IDLE)
        )
      } else {
        state
      }
    }
  }

  fun requestHardwareClose() {
    stopThalaTribute()
    val nextRunId = ++transitionRunCounter
    _uiState.update {
      it.copy(
        hardwareTransition =
          HardwareTransitionState(
            phase = HardwareTransitionPhase.CLOSING,
            runId = nextRunId,
            isQuickResume = false,
          )
      )
    }
  }

  fun onCycleSoundEffect() {
    val nextEffect = advanceAndSaveSoundEffect()
    synthesizer.prewarmEffect(nextEffect)
    _uiState.update { it.copy(soundEffect = nextEffect) }
    if (_uiState.value.soundEnabled) {
      synthesizer.playKeyTone(CalcKey.FIVE, nextEffect)
    }
  }

  // --- Navigation & History ---

  fun onOpenHistory() {
    playIfEnabled(CalcKey.SIX)
    _uiState.update { it.copy(isHistoryOpen = true) }
  }

  fun onCloseHistory() {
    _uiState.update { it.copy(isHistoryOpen = false) }
  }

  fun onSelectHistoryEntry(entry: HistoryEntry) {
    val current = _uiState.value
    val step = RetroCalculatorEngine.recallHistoryEntry(current.calculator, entry)
    if (current.soundEnabled && step.soundKey != null) {
      synthesizer.playKeyTone(step.soundKey, current.soundEffect)
    }
    _uiState.update { it.copy(calculator = step.state, isHistoryOpen = false) }
  }

  fun onClearHistory() {
    playIfEnabled(CalcKey.CLEAR)
    _uiState.update { it.copy(calculator = RetroCalculatorEngine.clearHistory(it.calculator)) }
  }

  fun onOpenConverter() {
    playIfEnabled(CalcKey.SEVEN)
    _uiState.update { it.copy(activeScreen = ActiveAppScreen.UNIT_CONVERTER, isHistoryOpen = false) }
  }

  fun onCloseConverter() {
    playIfEnabled(CalcKey.BACKSPACE)
    _uiState.update { it.copy(activeScreen = ActiveAppScreen.CALCULATOR) }
  }

  fun onToggleScientificMode() {
    playIfEnabled(CalcKey.SECOND_TOGGLE)
    _uiState.update { it.copy(isScientificMode = !it.isScientificMode) }
  }

  // --- Calculator Actions ---

  fun onKeyPress(key: CalcKey, fromHardwareKeyboard: Boolean = false) {
    val current = _uiState.value
    if (current.activeScreen == ActiveAppScreen.UNIT_CONVERTER) {
      onConverterKeyPress(key)
      return
    }

    if (key == CalcKey.CLEAR) {
      stopThalaTribute()
    }

    if (key == CalcKey.EQUALS && onEqualsIntercept?.invoke(current.calculator) == true) {
      val cleared = RetroCalculatorEngine.pressKey(current.calculator, CalcKey.CLEAR).state
      _uiState.update { state ->
        state.copy(
          calculator = cleared,
          pulseMode = PulseWaveMode.IDLE_BLUE,
        )
      }
      scheduleOrResetPulseTimer(PulseWaveMode.IDLE_BLUE)
      return
    }

    val step = RetroCalculatorEngine.pressKey(current.calculator, key)
    if (current.soundEnabled && step.soundKey != null) {
      synthesizer.playKeyTone(step.soundKey, current.soundEffect)
    }

    val nextPulseMode = resolveNextPulseMode(key, current.pulseMode, step.state)

    _uiState.update { state ->
      state.copy(
        calculator = step.state,
        pulseMode = nextPulseMode,
        hardwarePressedKey = if (fromHardwareKeyboard) key else state.hardwarePressedKey,
      )
    }

    val justTriggeredThala =
      step.state.isCelebration &&
        step.state.currentValue == RetroCalculatorEngine.THALA_MSG &&
        current.calculator.currentValue != RetroCalculatorEngine.THALA_MSG
    if (justTriggeredThala) {
      launchThalaTribute()
    }

    scheduleOrResetPulseTimer(nextPulseMode)

    if (fromHardwareKeyboard) {
      keyHighlightJob?.cancel()
      keyHighlightJob =
        viewModelScope.launch {
          delay(110L)
          _uiState.update { it.copy(hardwarePressedKey = null) }
        }
    }
  }

  fun onRecallLastResult() {
    val current = _uiState.value
    val step = RetroCalculatorEngine.recallLastResult(current.calculator)
    if (current.soundEnabled && step.soundKey != null) {
      synthesizer.playKeyTone(step.soundKey, current.soundEffect)
    }
    _uiState.update { it.copy(calculator = step.state) }
  }

  fun onToggleSound() {
    val current = _uiState.value
    val nextEnabled = !current.soundEnabled
    prefs.edit().putBoolean(KEY_SOUND_ENABLED, nextEnabled).apply()
    _uiState.update { it.copy(soundEnabled = nextEnabled) }
    if (nextEnabled) {
      synthesizer.playKeyTone(CalcKey.EQUALS, current.soundEffect)
    }
  }

  fun onToggleHaptics() {
    val nextEnabled = !_uiState.value.hapticsEnabled
    prefs.edit().putBoolean(KEY_HAPTICS_ENABLED, nextEnabled).apply()
    _uiState.update { it.copy(hapticsEnabled = nextEnabled) }
    playIfEnabled(CalcKey.FIVE)
  }

  fun onCycleDisplayTheme() {
    val nextTheme = _uiState.value.displayTheme.next()
    prefs.edit().putInt(KEY_DISPLAY_THEME_ID, nextTheme.id).apply()
    _uiState.update { it.copy(displayTheme = nextTheme) }
    playIfEnabled(CalcKey.EIGHT)
  }

  // --- Unit Converter Actions ---

  fun onSelectConverterCategory(category: ConverterCategory) {
    playIfEnabled(CalcKey.EIGHT)
    _uiState.update {
      it.copy(converter = UnitConverterEngine.selectCategory(it.converter, category))
    }
  }

  fun onSelectFromUnit(unit: MeasurementUnit) {
    playIfEnabled(CalcKey.FIVE)
    _uiState.update {
      it.copy(converter = UnitConverterEngine.selectFromUnit(it.converter, unit))
    }
  }

  fun onSelectToUnit(unit: MeasurementUnit) {
    playIfEnabled(CalcKey.SIX)
    _uiState.update {
      it.copy(converter = UnitConverterEngine.selectToUnit(it.converter, unit))
    }
  }

  fun onSelectConverterField(field: ConverterField) {
    playIfEnabled(if (field == ConverterField.TOP) CalcKey.NAV_UP else CalcKey.NAV_DOWN)
    _uiState.update { it.copy(converter = it.converter.copy(activeField = field)) }
  }

  fun onSelectTipField(field: TipField) {
    playIfEnabled(CalcKey.FIVE)
    _uiState.update { it.copy(converter = it.converter.copy(activeTipField = field)) }
  }

  fun onConverterKeyPress(key: CalcKey) {
    val nextConverter =
      when (key) {
        CalcKey.ZERO, CalcKey.ONE, CalcKey.TWO, CalcKey.THREE, CalcKey.FOUR,
        CalcKey.FIVE, CalcKey.SIX, CalcKey.SEVEN, CalcKey.EIGHT, CalcKey.NINE,
        CalcKey.DECIMAL -> UnitConverterEngine.inputDigit(_uiState.value.converter, key.label)
        CalcKey.CLEAR -> UnitConverterEngine.clearActive(_uiState.value.converter)
        CalcKey.BACKSPACE -> UnitConverterEngine.backspace(_uiState.value.converter)
        CalcKey.SIGN -> UnitConverterEngine.toggleSign(_uiState.value.converter)
        CalcKey.NAV_UP -> UnitConverterEngine.moveFocusUp(_uiState.value.converter)
        CalcKey.NAV_DOWN -> UnitConverterEngine.moveFocusDown(_uiState.value.converter)
        else -> return
      }

    playIfEnabled(key)
    _uiState.update { it.copy(converter = nextConverter) }
  }

  private fun playIfEnabled(key: CalcKey) {
    val current = _uiState.value
    if (current.soundEnabled) {
      synthesizer.playKeyTone(key, current.soundEffect)
    }
  }

  private fun advanceAndSaveSoundEffect(): RetroSoundEffect {
    val lastIndex = prefs.getInt(KEY_SOUND_EFFECT_INDEX, -1)
    val nextIndex = (lastIndex + 1) % RetroSoundEffect.entries.size
    prefs.edit().putInt(KEY_SOUND_EFFECT_INDEX, nextIndex).apply()
    return RetroSoundEffect.fromIndex(nextIndex)
  }

  private fun resolveNextPulseMode(
    key: CalcKey,
    currentMode: PulseWaveMode,
    nextCalcState: CalculatorState,
  ): PulseWaveMode {
    if (nextCalcState.hasError || nextCalcState.isCelebration) return PulseWaveMode.IDLE_BLUE
    return when (key) {
      CalcKey.ADD -> PulseWaveMode.ADD_GREEN
      CalcKey.SUBTRACT -> PulseWaveMode.SUBTRACT_RED
      CalcKey.EQUALS, CalcKey.CLEAR, CalcKey.MULTIPLY, CalcKey.DIVIDE -> PulseWaveMode.IDLE_BLUE
      else -> currentMode
    }
  }

  private fun scheduleOrResetPulseTimer(mode: PulseWaveMode) {
    pulseIdleJob?.cancel()
    if (mode != PulseWaveMode.IDLE_BLUE) {
      pulseIdleJob =
        viewModelScope.launch {
          delay(PULSE_IDLE_TIMEOUT_MS)
          _uiState.update { it.copy(pulseMode = PulseWaveMode.IDLE_BLUE) }
        }
    }
  }

  private fun launchThalaTribute() {
    stopThalaTribute()
    val nextRunId = ++thalaRunCounter
    thalaTributeJob =
      viewModelScope.launch {
        delay(THALA_LEAD_IN_DELAY_MS)
        thalaAudioPlayer.start(getApplication())
        val startedAt = SystemClock.elapsedRealtime()
        _uiState.update {
          it.copy(
            thalaTribute =
              ThalaTributeState(
                isActive = true,
                runId = nextRunId,
                startedAtElapsedMs = startedAt,
                durationMs = THALA_PARADE_DURATION_MS,
              )
          )
        }
        delay(THALA_PARADE_DURATION_MS)
        thalaAudioPlayer.stop()
        _uiState.update { state ->
          if (state.thalaTribute.runId == nextRunId) {
            state.copy(thalaTribute = ThalaTributeState(isActive = false, runId = nextRunId))
          } else {
            state
          }
        }
      }
  }

  private fun stopThalaTribute() {
    thalaTributeJob?.cancel()
    thalaTributeJob = null
    thalaAudioPlayer.stop()
    if (_uiState.value.thalaTribute.isActive) {
      _uiState.update { it.copy(thalaTribute = it.thalaTribute.copy(isActive = false)) }
    }
  }

  override fun onCleared() {
    super.onCleared()
    keyHighlightJob?.cancel()
    pulseIdleJob?.cancel()
    thalaTributeJob?.cancel()
    thalaAudioPlayer.release()
    synthesizer.release()
  }

  companion object {
    private const val PREFS_NAME = "rasio80_prefs"
    private const val KEY_SOUND_ENABLED = "sound_enabled"
    private const val KEY_HAPTICS_ENABLED = "haptics_enabled"
    private const val KEY_DISPLAY_THEME_ID = "display_theme_id"
    private const val KEY_SOUND_EFFECT_INDEX = "sound_effect_index"
    private const val PULSE_IDLE_TIMEOUT_MS = 3_000L
    const val THALA_LEAD_IN_DELAY_MS = 2_000L
    const val THALA_PARADE_DURATION_MS = 23_000L
  }
}
