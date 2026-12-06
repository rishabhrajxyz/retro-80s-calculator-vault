package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import com.example.calculator.CalcKey
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CopyOnWriteArrayList
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.sin
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Synthesizes 7 distinct 80s & 90s retro sound effects for number typing, plus 4 unmistakable
 * signature operator sounds for Add (+), Subtract (−), Multiply (×), and Divide (÷).
 */
class RetroAudioSynthesizer {
  private val sampleRate = 44_100
  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
  private val bufferCache = ConcurrentHashMap<Pair<RetroSoundEffect, CalcKey>, ShortArray>()
  private val activeTracks = CopyOnWriteArrayList<AudioTrack>()

  fun prewarmEffect(effect: RetroSoundEffect) {
    scope.launch {
      CalcKey.entries.forEach { key ->
        bufferCache.computeIfAbsent(effect to key) { generateTone(effect, key) }
      }
    }
  }

  fun playKeyTone(key: CalcKey, effect: RetroSoundEffect) {
    scope.launch {
      try {
        val samples =
          bufferCache.computeIfAbsent(effect to key) { generateTone(effect, key) }
        val bufferSizeBytes = samples.size * 2

        val track =
          AudioTrack.Builder()
            .setAudioAttributes(
              AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            )
            .setAudioFormat(
              AudioFormat.Builder()
                .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                .setSampleRate(sampleRate)
                .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                .build()
            )
            .setBufferSizeInBytes(bufferSizeBytes)
            .setTransferMode(AudioTrack.MODE_STATIC)
            .build()

        if (track.state != AudioTrack.STATE_INITIALIZED) {
          track.release()
          return@launch
        }

        while (activeTracks.size >= MAX_POLYPHONY) {
          val oldest = activeTracks.firstOrNull() ?: break
          activeTracks.remove(oldest)
          safeRelease(oldest)
        }

        activeTracks.add(track)
        track.write(samples, 0, samples.size)
        track.play()

        val durationMs = (samples.size * 1000L) / sampleRate
        delay(durationMs + 70L)
        if (activeTracks.remove(track)) {
          safeRelease(track)
        }
      } catch (_: Throwable) {
        // Fail silently if audio hardware is unavailable (e.g. headless test runtime)
      }
    }
  }

  fun release() {
    activeTracks.forEach { safeRelease(it) }
    activeTracks.clear()
    scope.cancel()
  }

  private fun safeRelease(track: AudioTrack) {
    try {
      if (track.playState == AudioTrack.PLAYSTATE_PLAYING) {
        track.stop()
      }
    } catch (_: Throwable) {
      // Ignore stop errors
    }
    try {
      track.release()
    } catch (_: Throwable) {
      // Ignore release errors
    }
  }

  private fun generateTone(effect: RetroSoundEffect, key: CalcKey): ShortArray {
    // Distinct signature sounds for the 4 core arithmetic operators (+, −, ×, ÷)
    when (key) {
      CalcKey.ADD -> return generateAddOperatorSound()
      CalcKey.SUBTRACT -> return generateSubtractOperatorSound()
      CalcKey.MULTIPLY -> return generateMultiplyOperatorSound()
      CalcKey.DIVIDE -> return generateDivideOperatorSound()
      else -> Unit
    }

    // Number typing & utility keys use the active 80s/90s retro sound effect
    return when (effect) {
      RetroSoundEffect.PIANO_80S -> generatePianoTone(key.frequencyHz, key.toneDurationSec)
      RetroSoundEffect.CHIPTUNE_8BIT -> generateChiptuneTone(key)
      RetroSoundEffect.FM_BELL_90S -> generateFmBellTone(key)
      RetroSoundEffect.ARCADE_80S -> generateArcadeBlipTone(key)
      RetroSoundEffect.PIEZO_CASIO -> generatePiezoBeepTone(key)
      RetroSoundEffect.MECH_KEY_90S -> generateMechanicalClickTone(key)
      RetroSoundEffect.DTMF_PHONE_90S -> generateDtmfTone(key)
    }
  }

  /**
   * ADD (+): Bright rising 2-note upward chime (E5 -> A5) with warm retro synth sheen.
   */
  private fun generateAddOperatorSound(): ShortArray {
    val durationSec = 0.19
    val totalSamples = (sampleRate * durationSec).toInt()
    val pcm = ShortArray(totalSamples)
    val splitIndex = (totalSamples * 0.42).toInt()

    var phase = 0.0
    for (i in 0 until totalSamples) {
      val isSecondStep = i >= splitIndex
      val localIdx = if (isSecondStep) i - splitIndex else i
      val localLen = if (isSecondStep) totalSamples - splitIndex else splitIndex
      val freq = if (isSecondStep) 880.0 else 659.25 // E5 -> A5 rising interval

      phase = (phase + freq / sampleRate) % 1.0
      val fundamental = sin(2.0 * PI * phase)
      val overtone = sin(4.0 * PI * phase) * 0.35
      val attack = (localIdx / (sampleRate * 0.005)).coerceIn(0.0, 1.0)
      val decay = exp(ln(0.015) * (localIdx.toDouble() / localLen))

      val sample = ((fundamental + overtone) / 1.35) * 0.50 * attack * decay
      pcm[i] = toPcmSample(sample * tailFade(i, totalSamples))
    }
    return pcm
  }

  /**
   * SUBTRACT (−): Smooth downward analog drop (D5 -> G4) with warm bass body.
   */
  private fun generateSubtractOperatorSound(): ShortArray {
    val durationSec = 0.20
    val totalSamples = (sampleRate * durationSec).toInt()
    val pcm = ShortArray(totalSamples)
    val attackSamples = (sampleRate * 0.008).toInt().coerceAtLeast(1)

    var phase = 0.0
    for (i in 0 until totalSamples) {
      val p = i.toDouble() / totalSamples
      // Smooth pitch drop from 587 Hz down to 311 Hz
      val freq = 587.33 * exp(ln(311.13 / 587.33) * p)
      phase = (phase + freq / sampleRate) % 1.0

      val triangle = 4.0 * abs(phase - 0.5) - 1.0
      val subSine = sin(2.0 * PI * phase)
      val env =
        if (i < attackSamples) i.toDouble() / attackSamples
        else exp(ln(0.008) * ((i - attackSamples).toDouble() / (totalSamples - attackSamples)))

      val sample = (0.55 * triangle + 0.45 * subSine) * 0.52 * env
      pcm[i] = toPcmSample(sample * tailFade(i, totalSamples))
    }
    return pcm
  }

  /**
   * MULTIPLY (×): Crisp rapid 3-note ascending retro sparkle burst (C5 -> E5 -> G5).
   */
  private fun generateMultiplyOperatorSound(): ShortArray {
    val durationSec = 0.21
    val totalSamples = (sampleRate * durationSec).toInt()
    val pcm = ShortArray(totalSamples)
    val stepLen = totalSamples / 3
    val notes = doubleArrayOf(523.25, 659.25, 783.99) // C5, E5, G5 triad

    var phase = 0.0
    for (i in 0 until totalSamples) {
      val step = (i / stepLen).coerceAtMost(2)
      val localIdx = i - step * stepLen
      val freq = notes[step]

      phase = (phase + freq / sampleRate) % 1.0
      // Bright 80s synth blend (pulse + sine)
      val pulse = if (phase < 0.30) 1.0 else -1.0
      val sine = sin(2.0 * PI * phase)
      val attack = (localIdx / (sampleRate * 0.004)).coerceIn(0.0, 1.0)
      val decay = exp(ln(0.04) * (localIdx.toDouble() / stepLen))

      val sample = (0.45 * pulse + 0.55 * sine) * 0.44 * attack * decay
      pcm[i] = toPcmSample(sample * tailFade(i, totalSamples))
    }
    return pcm
  }

  /**
   * DIVIDE (÷): Distinct two-part split FM crystal ping with a crisp silent split gap (B5 | E5).
   */
  private fun generateDivideOperatorSound(): ShortArray {
    val durationSec = 0.22
    val totalSamples = (sampleRate * durationSec).toInt()
    val pcm = ShortArray(totalSamples)
    val firstEnd = (totalSamples * 0.38).toInt()
    val gapEnd = (totalSamples * 0.50).toInt()

    for (i in 0 until totalSamples) {
      if (i in firstEnd until gapEnd) {
        pcm[i] = 0
        continue
      }

      val isSecond = i >= gapEnd
      val localIdx = if (isSecond) i - gapEnd else i
      val localLen = if (isSecond) totalSamples - gapEnd else firstEnd
      val t = localIdx.toDouble() / sampleRate
      val carrierFreq = if (isSecond) 659.25 else 987.77 // B5 split to E5
      val modFreq = carrierFreq * 2.5

      val attack = (localIdx / (sampleRate * 0.003)).coerceIn(0.0, 1.0)
      val env = exp(ln(0.01) * (localIdx.toDouble() / localLen))
      val modIndex = 2.2 * exp(ln(0.02) * (localIdx.toDouble() / localLen))

      val fmWave = sin(2.0 * PI * carrierFreq * t + modIndex * sin(2.0 * PI * modFreq * t))
      val sample = fmWave * 0.48 * attack * env
      pcm[i] = toPcmSample(sample * tailFade(localIdx, localLen))
    }
    return pcm
  }

  private fun generatePianoTone(freqHz: Double, durationSec: Double): ShortArray {
    val totalSamples = (sampleRate * durationSec).toInt().coerceAtLeast(1)
    val pcm = ShortArray(totalSamples)
    val attackSamples = (sampleRate * 0.010).toInt().coerceAtLeast(1)
    val decaySamples = (totalSamples - attackSamples).coerceAtLeast(1)
    val decayRate = ln(0.0007) / decaySamples
    val peakGain = 0.48
    val harmonicGain = 0.28

    for (i in 0 until totalSamples) {
      val t = i.toDouble() / sampleRate
      val phase = (freqHz * t) % 1.0
      val triangle = 4.0 * abs(phase - 0.5) - 1.0
      val harmonic = sin(2.0 * PI * (freqHz * 2.0) * t)

      val env =
        if (i < attackSamples) i.toDouble() / attackSamples
        else exp(decayRate * (i - attackSamples))

      val mixed = ((triangle + harmonic * harmonicGain) / (1.0 + harmonicGain)) * peakGain * env
      pcm[i] = toPcmSample(mixed * tailFade(i, totalSamples))
    }
    return pcm
  }

  private fun generateChiptuneTone(key: CalcKey): ShortArray {
    val durationSec = if (key == CalcKey.EQUALS) 0.22 else if (key == CalcKey.ERROR) 0.30 else 0.13
    val totalSamples = (sampleRate * durationSec).toInt().coerceAtLeast(1)
    val pcm = ShortArray(totalSamples)
    val baseFreq = key.frequencyHz
    val attackSamples = (sampleRate * 0.004).toInt().coerceAtLeast(1)
    val decayRate = ln(0.01) / (totalSamples - attackSamples).coerceAtLeast(1)

    var phase = 0.0
    for (i in 0 until totalSamples) {
      val progress = i.toDouble() / totalSamples
      val freq =
        when (key) {
          CalcKey.EQUALS -> if (progress < 0.45) baseFreq * 0.75 else baseFreq
          CalcKey.ERROR -> if (progress < 0.5) 220.0 else 146.83
          else -> if (progress < 0.14) baseFreq * 1.12 else baseFreq
        }
      phase = (phase + freq / sampleRate) % 1.0
      val pulse = if (phase < 0.25) 1.0 else -1.0
      val env =
        if (i < attackSamples) i.toDouble() / attackSamples
        else exp(decayRate * (i - attackSamples))

      pcm[i] = toPcmSample(pulse * 0.34 * env * tailFade(i, totalSamples))
    }
    return pcm
  }

  private fun generateFmBellTone(key: CalcKey): ShortArray {
    val durationSec = if (key == CalcKey.EQUALS) 0.38 else if (key == CalcKey.ERROR) 0.42 else 0.26
    val totalSamples = (sampleRate * durationSec).toInt().coerceAtLeast(1)
    val pcm = ShortArray(totalSamples)
    val carrierFreq = key.frequencyHz
    val modFreq = carrierFreq * 3.5
    val attackSamples = (sampleRate * 0.005).toInt().coerceAtLeast(1)
    val carrierDecay = ln(0.001) / (totalSamples - attackSamples).coerceAtLeast(1)
    val modDecay = ln(0.005) / (totalSamples * 0.55).coerceAtLeast(1.0)

    for (i in 0 until totalSamples) {
      val t = i.toDouble() / sampleRate
      val env =
        if (i < attackSamples) i.toDouble() / attackSamples
        else exp(carrierDecay * (i - attackSamples))
      val modIndex = 2.6 * exp(modDecay * i)
      val sample = sin(2.0 * PI * carrierFreq * t + modIndex * sin(2.0 * PI * modFreq * t))
      pcm[i] = toPcmSample(sample * 0.44 * env * tailFade(i, totalSamples))
    }
    return pcm
  }

  private fun generateArcadeBlipTone(key: CalcKey): ShortArray {
    val durationSec = if (key == CalcKey.EQUALS) 0.24 else if (key == CalcKey.ERROR) 0.34 else 0.12
    val totalSamples = (sampleRate * durationSec).toInt().coerceAtLeast(1)
    val pcm = ShortArray(totalSamples)
    val baseFreq = key.frequencyHz.coerceIn(200.0, 1400.0)
    val attackSamples = (sampleRate * 0.003).toInt().coerceAtLeast(1)
    val decayRate = ln(0.015) / (totalSamples - attackSamples).coerceAtLeast(1)

    var phase = 0.0
    for (i in 0 until totalSamples) {
      val p = i.toDouble() / totalSamples
      val freq =
        when (key) {
          CalcKey.ERROR -> 320.0 * (1.0 - 0.65 * p)
          CalcKey.EQUALS -> if (p < 0.33) 523.25 else if (p < 0.66) 659.25 else 1046.50
          CalcKey.CLEAR, CalcKey.BACKSPACE -> baseFreq * (1.15 - 0.35 * p)
          else -> baseFreq * (0.88 + 0.34 * p)
        }
      phase = (phase + freq / sampleRate) % 1.0
      val saw = 2.0 * phase - 1.0
      val square = if (phase < 0.5) 1.0 else -1.0
      val wave = 0.6 * saw + 0.4 * square
      val env =
        if (i < attackSamples) i.toDouble() / attackSamples
        else exp(decayRate * (i - attackSamples))
      pcm[i] = toPcmSample(wave * 0.36 * env * tailFade(i, totalSamples))
    }
    return pcm
  }

  private fun generatePiezoBeepTone(key: CalcKey): ShortArray {
    val durationSec = if (key == CalcKey.EQUALS) 0.11 else if (key == CalcKey.ERROR) 0.24 else 0.068
    val totalSamples = (sampleRate * durationSec).toInt().coerceAtLeast(1)
    val pcm = ShortArray(totalSamples)
    val baseFreq =
      when (key) {
        CalcKey.EQUALS -> 2400.0
        CalcKey.ERROR -> 900.0
        CalcKey.CLEAR, CalcKey.BACKSPACE -> 1600.0
        else -> 1850.0 + (key.ordinal * 45.0)
      }
    val attackSamples = (sampleRate * 0.002).toInt().coerceAtLeast(1)
    val releaseStart = (totalSamples * 0.72).toInt()

    for (i in 0 until totalSamples) {
      val t = i.toDouble() / sampleRate
      val wave = 0.78 * sin(2.0 * PI * baseFreq * t) + 0.22 * sin(2.0 * PI * baseFreq * 3.0 * t)
      val env =
        when {
          i < attackSamples -> i.toDouble() / attackSamples
          i > releaseStart -> ((totalSamples - i).toDouble() / (totalSamples - releaseStart)).coerceIn(0.0, 1.0)
          else -> 1.0
        }
      pcm[i] = toPcmSample(wave * 0.38 * env * tailFade(i, totalSamples))
    }
    return pcm
  }

  private fun generateMechanicalClickTone(key: CalcKey): ShortArray {
    val durationSec = if (key == CalcKey.EQUALS) 0.075 else 0.055
    val totalSamples = (sampleRate * durationSec).toInt().coerceAtLeast(1)
    val pcm = ShortArray(totalSamples)
    val thockFreq = 180.0 + (key.ordinal % 6) * 28.0
    val clickFreq = 2600.0 + (key.ordinal % 5) * 180.0
    val noiseDecay = ln(0.005) / (sampleRate * 0.012)
    val bodyDecay = ln(0.005) / (sampleRate * 0.040)

    var seed = 0x5A17_9C31L + key.ordinal * 7919L
    var lastNoise = 0.0
    for (i in 0 until totalSamples) {
      val t = i.toDouble() / sampleRate
      seed = (seed * 1664525L + 1013904223L) and 0xFFFF_FFFFL
      val rawNoise = (seed.toDouble() / 0x8000_0000L) - 1.0
      val crispNoise = rawNoise - 0.6 * lastNoise
      lastNoise = rawNoise

      val clickSnap = crispNoise * exp(noiseDecay * i) * 0.55
      val switchPing = sin(2.0 * PI * clickFreq * t) * exp(noiseDecay * i * 0.9) * 0.25
      val keycapThock = sin(2.0 * PI * thockFreq * t) * exp(bodyDecay * i) * 0.65

      val mixed = (clickSnap + switchPing + keycapThock) * 0.62
      pcm[i] = toPcmSample(mixed * tailFade(i, totalSamples))
    }
    return pcm
  }

  private fun generateDtmfTone(key: CalcKey): ShortArray {
    val durationSec = if (key == CalcKey.EQUALS) 0.18 else if (key == CalcKey.ERROR) 0.28 else 0.115
    val totalSamples = (sampleRate * durationSec).toInt().coerceAtLeast(1)
    val pcm = ShortArray(totalSamples)
    val (lowFreq, highFreq) = dtmfPairForKey(key)
    val attackSamples = (sampleRate * 0.005).toInt().coerceAtLeast(1)
    val releaseStart = (totalSamples * 0.78).toInt()

    for (i in 0 until totalSamples) {
      val t = i.toDouble() / sampleRate
      val dualTone = 0.5 * sin(2.0 * PI * lowFreq * t) + 0.5 * sin(2.0 * PI * highFreq * t)
      val env =
        when {
          i < attackSamples -> i.toDouble() / attackSamples
          i > releaseStart -> ((totalSamples - i).toDouble() / (totalSamples - releaseStart)).coerceIn(0.0, 1.0)
          else -> 1.0
        }
      pcm[i] = toPcmSample(dualTone * 0.44 * env * tailFade(i, totalSamples))
    }
    return pcm
  }

  private fun dtmfPairForKey(key: CalcKey): Pair<Double, Double> =
    when (key) {
      CalcKey.ONE -> 697.0 to 1209.0
      CalcKey.TWO -> 697.0 to 1336.0
      CalcKey.THREE -> 697.0 to 1477.0
      CalcKey.FOUR -> 770.0 to 1209.0
      CalcKey.FIVE -> 770.0 to 1336.0
      CalcKey.SIX -> 770.0 to 1477.0
      CalcKey.SEVEN -> 852.0 to 1209.0
      CalcKey.EIGHT -> 852.0 to 1336.0
      CalcKey.NINE -> 852.0 to 1477.0
      CalcKey.ZERO -> 941.0 to 1336.0
      CalcKey.DECIMAL -> 941.0 to 1209.0
      CalcKey.SIGN -> 941.0 to 1477.0
      CalcKey.PERCENT -> 852.0 to 1633.0
      CalcKey.EQUALS -> 941.0 to 1633.0
      CalcKey.CLEAR, CalcKey.BACKSPACE -> 697.0 to 1209.0
      CalcKey.ERROR -> 480.0 to 620.0
      else -> 770.0 to 1336.0
    }

  private fun tailFade(sampleIndex: Int, totalSamples: Int): Double {
    val tailSamples = (sampleRate * 0.004).toInt().coerceAtLeast(1)
    return if (sampleIndex > totalSamples - tailSamples) {
      ((totalSamples - sampleIndex).toDouble() / tailSamples).coerceIn(0.0, 1.0)
    } else {
      1.0
    }
  }

  private fun toPcmSample(normalized: Double): Short =
    (normalized.coerceIn(-1.0, 1.0) * Short.MAX_VALUE).toInt().toShort()

  companion object {
    private const val MAX_POLYPHONY = 8
  }
}
