package com.example.vault

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import kotlin.math.sqrt

enum class MotionLockReason {
  FLIP_FACE_DOWN,
  SHAKE,
}

/**
 * Pure accelerometer motion evaluator for instant Vault panic-locking.
 * Kept Android-free so thresholds and debounce timing are directly unit-testable.
 */
class MotionLockEvaluator(
  var flipEnabled: Boolean = true,
  var shakeEnabled: Boolean = true,
) {
  private var seenFaceUp = false
  private var faceDownSinceMs: Long? = null
  private var lastShakePeakMs = 0L
  private var shakeWindowStartMs = 0L
  private var shakePeakCount = 0
  private var triggered = false

  fun reset() {
    seenFaceUp = false
    faceDownSinceMs = null
    lastShakePeakMs = 0L
    shakeWindowStartMs = 0L
    shakePeakCount = 0
    triggered = false
  }

  /**
   * Feeds one accelerometer reading (m/s^2) and returns a [MotionLockReason] if
   * either a deliberate face-down flip or a brisk phone shake is detected.
   */
  fun onSample(x: Float, y: Float, z: Float, timestampMs: Long): MotionLockReason? {
    if (triggered) return null

    if (flipEnabled) {
      if (z >= FACE_UP_Z_THRESHOLD) {
        seenFaceUp = true
        faceDownSinceMs = null
      } else if (seenFaceUp && z <= FACE_DOWN_Z_THRESHOLD) {
        val started = faceDownSinceMs
        if (started == null) {
          faceDownSinceMs = timestampMs
        } else if (timestampMs - started >= FACE_DOWN_HOLD_MS) {
          triggered = true
          return MotionLockReason.FLIP_FACE_DOWN
        }
      } else if (z > FACE_DOWN_Z_THRESHOLD + 1.5f) {
        faceDownSinceMs = null
      }
    }

    if (shakeEnabled) {
      val magnitude = sqrt((x * x + y * y + z * z).toDouble()).toFloat()
      val gForce = magnitude / GRAVITY_MPS2
      if (gForce >= HARD_SHAKE_G) {
        triggered = true
        return MotionLockReason.SHAKE
      }
      if (gForce >= SHAKE_G_THRESHOLD) {
        if (timestampMs - lastShakePeakMs >= SHAKE_PEAK_DEBOUNCE_MS) {
          lastShakePeakMs = timestampMs
          if (shakePeakCount == 0 || timestampMs - shakeWindowStartMs > SHAKE_WINDOW_MS) {
            shakeWindowStartMs = timestampMs
            shakePeakCount = 1
          } else {
            shakePeakCount++
          }
          if (shakePeakCount >= REQUIRED_SHAKE_PEAKS) {
            triggered = true
            return MotionLockReason.SHAKE
          }
        }
      }
    }

    return null
  }

  companion object {
    private const val GRAVITY_MPS2 = 9.80665f
    private const val FACE_UP_Z_THRESHOLD = 3.5f
    private const val FACE_DOWN_Z_THRESHOLD = -7.5f
    private const val FACE_DOWN_HOLD_MS = 280L
    private const val SHAKE_G_THRESHOLD = 2.35f
    private const val HARD_SHAKE_G = 3.25f
    private const val SHAKE_PEAK_DEBOUNCE_MS = 120L
    private const val SHAKE_WINDOW_MS = 650L
    private const val REQUIRED_SHAKE_PEAKS = 2
  }
}

/**
 * Lifecycle-aware accelerometer listener registered ONLY while the Vault is unlocked
 * and at least one motion-lock toggle (flip or shake) is enabled. Zero permissions needed.
 */
class VaultMotionLockDetector(
  context: Context,
  flipEnabled: Boolean,
  shakeEnabled: Boolean,
  private val onLockTriggered: (MotionLockReason) -> Unit,
) : SensorEventListener {
  private val sensorManager =
    context.applicationContext.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
  private val accelerometer = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
  private val evaluator = MotionLockEvaluator(flipEnabled = flipEnabled, shakeEnabled = shakeEnabled)
  private var isListening = false

  fun start() {
    if (isListening || accelerometer == null || sensorManager == null) return
    evaluator.reset()
    isListening =
      sensorManager.registerListener(this, accelerometer, SensorManager.SENSOR_DELAY_UI)
  }

  fun stop() {
    if (!isListening || sensorManager == null) return
    sensorManager.unregisterListener(this)
    isListening = false
    evaluator.reset()
  }

  override fun onSensorChanged(event: SensorEvent) {
    if (event.sensor.type != Sensor.TYPE_ACCELEROMETER || event.values.size < 3) return
    val nowMs = event.timestamp / 1_000_000L
    val reason = evaluator.onSample(event.values[0], event.values[1], event.values[2], nowMs)
    if (reason != null) {
      stop()
      onLockTriggered(reason)
    }
  }

  override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
}
