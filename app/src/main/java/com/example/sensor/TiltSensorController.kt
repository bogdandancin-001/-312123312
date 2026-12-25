package com.example.sensor

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.hardware.display.DisplayManager
import android.view.Display
import android.view.Surface

/**
 * Hardware tilt controller with proper DisplayManager screen-rotation remapping.
 */
class TiltSensorController(context: Context) : SensorEventListener {

    private val appContext = context.applicationContext
    private val sensorManager = appContext.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
    private val displayManager = appContext.getSystemService(DisplayManager::class.java)
    private val sensor: Sensor? = sensorManager?.getDefaultSensor(Sensor.TYPE_GRAVITY)
        ?: sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

    val isAvailable: Boolean = sensor != null

    @Volatile
    var gravityX: Float = 0f
        private set

    @Volatile
    var gravityY: Float = 0.35f
        private set

    private var registered = false

    fun start() {
        if (registered || sensor == null) return
        registered = sensorManager?.registerListener(this, sensor, SensorManager.SENSOR_DELAY_GAME) == true
    }

    fun stop() {
        if (!registered) return
        sensorManager?.unregisterListener(this)
        registered = false
    }

    override fun onSensorChanged(event: SensorEvent) {
        val rawX = event.values[0]
        val rawY = event.values[1]
        val rotation = displayManager?.getDisplay(Display.DEFAULT_DISPLAY)?.rotation ?: Surface.ROTATION_0

        // Remap device coordinates to current screen orientation
        val screenX: Float
        val screenY: Float
        when (rotation) {
            Surface.ROTATION_90 -> {
                screenX = rawY
                screenY = rawX
            }
            Surface.ROTATION_180 -> {
                screenX = rawX
                screenY = -rawY
            }
            Surface.ROTATION_270 -> {
                screenX = -rawY
                screenY = -rawX
            }
            else -> {
                screenX = -rawX
                screenY = rawY
            }
        }

        // Smooth low-pass filter normalized around 1G (9.81 m/s^2)
        val targetX = (screenX / 9.81f).coerceIn(-1.2f, 1.2f)
        val targetY = (screenY / 9.81f).coerceIn(-1.2f, 1.2f)
        gravityX += (targetX - gravityX) * 0.16f
        gravityY += (targetY - gravityY) * 0.16f
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
}
