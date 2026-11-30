package com.movieshelf.app.sensors

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.util.Log
import kotlin.math.abs
import kotlin.math.sqrt

/**
 * Detekcja potrząśnięcia akcelerometrem.
 * Próg jest niski pod emulator (Virtual sensors) — na prawdziwym telefonie
 * też zadziała przy normalnym potrząśnięciu.
 */
class ShakeDetector(
    context: Context,
    private val onShake: () -> Unit
) : SensorEventListener {

    private val sensorManager =
        context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val accelerometer: Sensor? =
        sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

    /** Suma |Δx|+|Δy|+|Δz| między próbkami — na emulatorze suwaki dają małe skoki */
    private val jerkThreshold = 1.2f
    /** Odchylenie od grawitacji (~9.8) */
    private val gravityDeltaThreshold = 1.0f
    private val cooldownMs = 900L
    private var lastShakeAt = 0L

    private var lastX = 0f
    private var lastY = 0f
    private var lastZ = 0f
    private var hasLast = false

    val isAvailable: Boolean
        get() = accelerometer != null

    fun start() {
        val sensor = accelerometer
        if (sensor == null) {
            Log.w(TAG, "Brak akcelerometru na urządzeniu/emulatorze")
            return
        }
        sensorManager.registerListener(this, sensor, SensorManager.SENSOR_DELAY_GAME)
        hasLast = false
        Log.d(TAG, "Akcelerometr nasłuchuje")
    }

    fun stop() {
        sensorManager.unregisterListener(this)
        hasLast = false
        Log.d(TAG, "Akcelerometr zatrzymany")
    }

    override fun onSensorChanged(event: SensorEvent?) {
        val values = event?.values ?: return
        if (values.size < 3) return

        val x = values[0]
        val y = values[1]
        val z = values[2]
        val gForce = sqrt(x * x + y * y + z * z)
        val fromGravity = abs(gForce - SensorManager.GRAVITY_EARTH)

        val jerk = if (hasLast) {
            abs(x - lastX) + abs(y - lastY) + abs(z - lastZ)
        } else {
            0f
        }
        lastX = x
        lastY = y
        lastZ = z
        hasLast = true

        if (fromGravity < gravityDeltaThreshold && jerk < jerkThreshold) return

        val now = System.currentTimeMillis()
        if (now - lastShakeAt < cooldownMs) return
        lastShakeAt = now

        Log.d(TAG, "SHAKE! gDelta=$fromGravity jerk=$jerk values=[$x,$y,$z]")
        onShake()
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit

    companion object {
        private const val TAG = "MovieShelfShake"
    }
}
