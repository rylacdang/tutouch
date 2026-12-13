package com.tutouch.app.sensor

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.util.Log
import kotlin.math.abs
import kotlin.math.sign

data class GyroMouseDelta(
    val dx: Int,
    val dy: Int,
)

/**
 * Pure-Kotlin gyroscope filter applying deadzone suppression, exponential low-pass smoothing,
 * sub-pixel fractional accumulation, and strict HID -127..127 clamping.
 */
class GyroFilter(
    private val deadzoneRadPerSec: Float = DEFAULT_DEADZONE_RAD_PER_SEC,
    private val smoothingAlpha: Float = DEFAULT_SMOOTHING_ALPHA,
    private val baseGain: Float = DEFAULT_BASE_GAIN,
    private val yawBlendFactor: Float = DEFAULT_YAW_BLEND,
) {
    private var smoothedX = 0f
    private var smoothedY = 0f
    private var accumX = 0f
    private var accumY = 0f

    fun reset() {
        smoothedX = 0f
        smoothedY = 0f
        accumX = 0f
        accumY = 0f
    }

    fun process(
        gyroX: Float,
        gyroY: Float,
        gyroZ: Float,
        sensitivity: Float,
    ): GyroMouseDelta {
        val clampedSensitivity = sensitivity.coerceIn(0.5f, 4.0f)

        // Holding phone like a TV remote: sweeping right produces negative Z (flat) & negative Y (tilted);
        // tilting nose up produces positive X, which maps to negative screen Y.
        val rawX = -(gyroZ + gyroY * yawBlendFactor)
        val rawY = -gyroX

        val deadzonedX = applyDeadzone(rawX)
        val deadzonedY = applyDeadzone(rawY)

        smoothedX = smoothingAlpha * deadzonedX + (1f - smoothingAlpha) * smoothedX
        smoothedY = smoothingAlpha * deadzonedY + (1f - smoothingAlpha) * smoothedY

        if (deadzonedX == 0f && abs(smoothedX) < STOP_EPSILON) {
            smoothedX = 0f
            accumX = 0f
        }
        if (deadzonedY == 0f && abs(smoothedY) < STOP_EPSILON) {
            smoothedY = 0f
            accumY = 0f
        }

        val scale = baseGain * clampedSensitivity
        accumX += smoothedX * scale
        accumY += smoothedY * scale

        val dx = accumX.toInt().coerceIn(-MAX_HID_DELTA, MAX_HID_DELTA)
        val dy = accumY.toInt().coerceIn(-MAX_HID_DELTA, MAX_HID_DELTA)

        accumX -= dx
        accumY -= dy

        return GyroMouseDelta(dx = dx, dy = dy)
    }

    private fun applyDeadzone(value: Float): Float {
        val magnitude = abs(value)
        if (magnitude <= deadzoneRadPerSec) return 0f
        return sign(value) * (magnitude - deadzoneRadPerSec)
    }

    companion object {
        const val DEFAULT_DEADZONE_RAD_PER_SEC = 0.06f
        const val DEFAULT_SMOOTHING_ALPHA = 0.35f
        const val DEFAULT_BASE_GAIN = 14f
        const val DEFAULT_YAW_BLEND = 0.5f
        private const val STOP_EPSILON = 0.005f
        private const val MAX_HID_DELTA = 127
    }
}

class GyroAirMouseEngine(
    context: Context,
) {
    private val sensorManager: SensorManager? =
        context.getSystemService(SensorManager::class.java)

    private val gyroscopeSensor: Sensor? =
        sensorManager?.getDefaultSensor(Sensor.TYPE_GYROSCOPE)

    private val filter = GyroFilter()

    @Volatile
    private var isRunning = false

    private var sensitivityProvider: () -> Float = { 1.5f }
    private var onDeltaCallback: ((Int, Int) -> Unit)? = null

    val isGyroscopeAvailable: Boolean
        get() = gyroscopeSensor != null

    private val sensorListener = object : SensorEventListener {
        override fun onSensorChanged(event: SensorEvent?) {
            if (!isRunning || event == null || event.values.size < 3) return
            val delta = filter.process(
                gyroX = event.values[0],
                gyroY = event.values[1],
                gyroZ = event.values[2],
                sensitivity = sensitivityProvider(),
            )
            if (delta.dx != 0 || delta.dy != 0) {
                onDeltaCallback?.invoke(delta.dx, delta.dy)
            }
        }

        override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
    }

    fun start(
        sensitivityProvider: () -> Float,
        onDelta: (dx: Int, dy: Int) -> Unit,
    ): Boolean {
        val manager = sensorManager ?: return false
        val sensor = gyroscopeSensor ?: return false
        if (isRunning) {
            this.sensitivityProvider = sensitivityProvider
            this.onDeltaCallback = onDelta
            return true
        }

        this.sensitivityProvider = sensitivityProvider
        this.onDeltaCallback = onDelta
        filter.reset()

        val registered = manager.registerListener(
            sensorListener,
            sensor,
            SensorManager.SENSOR_DELAY_GAME,
        )
        isRunning = registered
        if (!registered) {
            Log.w(TAG, "Failed to register TYPE_GYROSCOPE listener")
        }
        return registered
    }

    fun stop() {
        if (!isRunning) return
        isRunning = false
        sensorManager?.unregisterListener(sensorListener)
        filter.reset()
        onDeltaCallback = null
    }

    companion object {
        private const val TAG = "GyroAirMouse"
    }
}
