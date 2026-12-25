package com.example.camera.sensor

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.hardware.display.DisplayManager
import android.view.Display
import android.view.Surface
import kotlin.math.atan2
import kotlin.math.sqrt
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

data class HorizonReading(
    val rollDegrees: Float = 0f,
    val pitchDegrees: Float = 0f,
    val isLevel: Boolean = true,
)

class HorizonSensorMonitor(context: Context) {
    private val appContext = context.applicationContext
    private val sensorManager = appContext.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
    private val displayManager = appContext.getSystemService(DisplayManager::class.java)

    fun observeHorizon(): Flow<HorizonReading> = callbackFlow {
        val accelerometer = sensorManager?.getDefaultSensor(Sensor.TYPE_GRAVITY)
            ?: sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

        if (sensorManager == null || accelerometer == null) {
            trySend(HorizonReading())
            awaitClose { }
            return@callbackFlow
        }

        var smoothedGravityAngle = 0f
        var hasInitialAngle = false
        var smoothedPitch = 0f
        val alpha = 0.18f

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                val rawX = event.values[0]
                val rawY = event.values[1]
                val rawZ = event.values[2]

                val rotation = displayManager?.getDisplay(Display.DEFAULT_DISPLAY)?.rotation
                    ?: Surface.ROTATION_0

                val (x, y) = when (rotation) {
                    Surface.ROTATION_90 -> -rawY to rawX
                    Surface.ROTATION_180 -> -rawX to -rawY
                    Surface.ROTATION_270 -> rawY to -rawX
                    else -> rawX to rawY
                }

                val planar = sqrt((x * x + y * y).toDouble())
                val pitchDeg = Math.toDegrees(atan2(rawZ.toDouble(), planar)).toFloat()

                // Avoid unstable atan2(0, 0) jitter when device lies nearly flat
                if (planar >= 1.5) {
                    val rawGravityDeg = Math.toDegrees(atan2(x.toDouble(), y.toDouble())).toFloat()
                    if (!hasInitialAngle) {
                        smoothedGravityAngle = com.example.camera.model.OrientationUtils.wrapSigned180(rawGravityDeg)
                        hasInitialAngle = true
                    } else {
                        val delta = com.example.camera.model.OrientationUtils.wrapSigned180(
                            rawGravityDeg - smoothedGravityAngle
                        )
                        smoothedGravityAngle = com.example.camera.model.OrientationUtils.wrapSigned180(
                            smoothedGravityAngle + alpha * delta
                        )
                    }
                }

                smoothedPitch += alpha * (pitchDeg - smoothedPitch)

                trySend(
                    HorizonReading(
                        rollDegrees = smoothedGravityAngle,
                        pitchDegrees = smoothedPitch,
                        isLevel = com.example.camera.model.OrientationUtils.isLevelWithin(smoothedGravityAngle),
                    )
                )
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }

        sensorManager.registerListener(listener, accelerometer, SensorManager.SENSOR_DELAY_UI)
        awaitClose { sensorManager.unregisterListener(listener) }
    }
}
