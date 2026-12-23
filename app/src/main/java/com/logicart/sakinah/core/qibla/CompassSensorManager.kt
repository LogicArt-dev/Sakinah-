package com.logicart.sakinah.core.qibla

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

data class CompassReading(
    val azimuthDegrees: Double,  // device heading (0=North, clockwise)
    val accuracy: Int            // SensorManager.SENSOR_STATUS_*
)

class CompassSensorManager(private val context: Context) {
    private val sensorManager =
        context.getSystemService(Context.SENSOR_SERVICE) as SensorManager

    /**
     * Emits CompassReading on every sensor update.
     * Uses ROTATION_VECTOR if available; else falls back to ACCEL + MAGNET.
     */
    fun readings(): Flow<CompassReading> = callbackFlow {
        val rotationSensor = sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)

        if (rotationSensor != null) {
            val listener = object : SensorEventListener {
                private val rotationMatrix = FloatArray(9)
                private val orientation = FloatArray(3)
                private var lastAccuracy = SensorManager.SENSOR_STATUS_ACCURACY_HIGH

                override fun onSensorChanged(event: SensorEvent) {
                    SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values)
                    SensorManager.getOrientation(rotationMatrix, orientation)

                    val azimuth = Math.toDegrees(orientation[0].toDouble())
                    val normalizedAzimuth = (azimuth + 360.0) % 360.0
                    val effectiveAccuracy = if (event.accuracy >= 0) event.accuracy else lastAccuracy
                    lastAccuracy = effectiveAccuracy

                    trySend(CompassReading(normalizedAzimuth, effectiveAccuracy))
                }

                override fun onAccuracyChanged(sensor: Sensor, accuracy: Int) {
                    lastAccuracy = accuracy
                }
            }
            sensorManager.registerListener(
                listener,
                rotationSensor,
                SensorManager.SENSOR_DELAY_UI
            )
            awaitClose { sensorManager.unregisterListener(listener) }
        } else {
            val accelSensor = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
            val magSensor = sensorManager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)

            if (accelSensor == null || magSensor == null) {
                trySend(CompassReading(0.0, SensorManager.SENSOR_STATUS_UNRELIABLE))
                awaitClose {}
                return@callbackFlow
            }

            val gravity = FloatArray(3)
            val geomagnetic = FloatArray(3)
            var haveGravity = false
            var haveGeomag = false
            var magAccuracy = SensorManager.SENSOR_STATUS_ACCURACY_MEDIUM

            val listener = object : SensorEventListener {
                private val rotationMatrix = FloatArray(9)
                private val orientation = FloatArray(3)

                override fun onSensorChanged(event: SensorEvent) {
                    when (event.sensor.type) {
                        Sensor.TYPE_ACCELEROMETER -> {
                            System.arraycopy(event.values, 0, gravity, 0, 3)
                            haveGravity = true
                        }
                        Sensor.TYPE_MAGNETIC_FIELD -> {
                            System.arraycopy(event.values, 0, geomagnetic, 0, 3)
                            haveGeomag = true
                            magAccuracy = event.accuracy
                        }
                    }
                    if (haveGravity && haveGeomag) {
                        val success = SensorManager.getRotationMatrix(
                            rotationMatrix,
                            null,
                            gravity,
                            geomagnetic
                        )
                        if (success) {
                            SensorManager.getOrientation(rotationMatrix, orientation)
                            val azimuth = Math.toDegrees(orientation[0].toDouble())
                            val normalized = (azimuth + 360.0) % 360.0
                            trySend(CompassReading(normalized, magAccuracy))
                        }
                    }
                }

                override fun onAccuracyChanged(sensor: Sensor, accuracy: Int) {
                    if (sensor.type == Sensor.TYPE_MAGNETIC_FIELD) {
                        magAccuracy = accuracy
                    }
                }
            }

            sensorManager.registerListener(listener, accelSensor, SensorManager.SENSOR_DELAY_UI)
            sensorManager.registerListener(listener, magSensor, SensorManager.SENSOR_DELAY_UI)
            awaitClose {
                sensorManager.unregisterListener(listener)
            }
        }
    }

    fun hasCompass(): Boolean {
        return sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR) != null ||
            (sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER) != null &&
                sensorManager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD) != null)
    }
}
