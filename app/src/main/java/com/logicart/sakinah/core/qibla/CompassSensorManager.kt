package com.logicart.sakinah.core.qibla

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.hardware.display.DisplayManager
import android.view.Display
import android.view.Surface
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import java.util.concurrent.atomic.AtomicBoolean

enum class DevicePosture {
    FLAT,
    UPRIGHT
}

data class CompassReading(
    val azimuthDegrees: Double,  // magnetic heading (0=North, clockwise)
    val accuracy: Int,           // SensorManager.SENSOR_STATUS_*
    val posture: DevicePosture = DevicePosture.FLAT
)

class CompassSensorManager(private val context: Context) {
    private val sensorManager =
        context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val displayManager =
        context.getSystemService(DisplayManager::class.java)
    private val resetFilterFlag = AtomicBoolean(false)

    fun resetFilter() {
        resetFilterFlag.set(true)
    }

    /**
     * Emits smoothed CompassReading on every sensor update.
     * Remaps coordinate axes for display orientation and adapts between flat & upright posture.
     * Uses ROTATION_VECTOR if available; else falls back to ACCEL + MAGNET.
     */
    fun readings(): Flow<CompassReading> = callbackFlow {
        val rotationSensor = sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)

        if (rotationSensor != null) {
            val listener = object : SensorEventListener {
                private val rawMatrix = FloatArray(9)
                private val remappedMatrix = FloatArray(9)
                private val orientation = FloatArray(3)
                private var lastAccuracy = SensorManager.SENSOR_STATUS_ACCURACY_HIGH
                private var smoothedAzimuth: Double? = null

                override fun onSensorChanged(event: SensorEvent) {
                    if (resetFilterFlag.compareAndSet(true, false)) {
                        smoothedAzimuth = null
                    }
                    SensorManager.getRotationMatrixFromVector(rawMatrix, event.values)
                    remapForDisplay(rawMatrix, remappedMatrix)
                    SensorManager.getOrientation(remappedMatrix, orientation)

                    val (rawAzimuth, isUpright) = QiblaCalculator.computeAzimuthDegrees(
                        remappedMatrix,
                        orientation
                    )
                    val nextSmoothed = QiblaCalculator.circularSmoothDegrees(
                        previousDeg = smoothedAzimuth,
                        targetDeg = rawAzimuth,
                        alpha = LOW_PASS_ALPHA
                    )
                    smoothedAzimuth = nextSmoothed

                    val effectiveAccuracy = if (event.accuracy >= 0) event.accuracy else lastAccuracy
                    lastAccuracy = effectiveAccuracy

                    trySend(
                        CompassReading(
                            azimuthDegrees = nextSmoothed,
                            accuracy = effectiveAccuracy,
                            posture = if (isUpright) DevicePosture.UPRIGHT else DevicePosture.FLAT
                        )
                    )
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
                trySend(CompassReading(0.0, SensorManager.SENSOR_STATUS_UNRELIABLE, DevicePosture.FLAT))
                awaitClose {}
                return@callbackFlow
            }

            val gravity = FloatArray(3)
            val geomagnetic = FloatArray(3)
            var haveGravity = false
            var haveGeomag = false
            var magAccuracy = SensorManager.SENSOR_STATUS_ACCURACY_MEDIUM
            var smoothedAzimuth: Double? = null

            val listener = object : SensorEventListener {
                private val rawMatrix = FloatArray(9)
                private val remappedMatrix = FloatArray(9)
                private val orientation = FloatArray(3)

                override fun onSensorChanged(event: SensorEvent) {
                    if (resetFilterFlag.compareAndSet(true, false)) {
                        smoothedAzimuth = null
                    }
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
                            rawMatrix,
                            null,
                            gravity,
                            geomagnetic
                        )
                        if (success) {
                            remapForDisplay(rawMatrix, remappedMatrix)
                            SensorManager.getOrientation(remappedMatrix, orientation)
                            val (rawAzimuth, isUpright) = QiblaCalculator.computeAzimuthDegrees(
                                remappedMatrix,
                                orientation
                            )
                            val nextSmoothed = QiblaCalculator.circularSmoothDegrees(
                                previousDeg = smoothedAzimuth,
                                targetDeg = rawAzimuth,
                                alpha = LOW_PASS_ALPHA
                            )
                            smoothedAzimuth = nextSmoothed
                            trySend(
                                CompassReading(
                                    azimuthDegrees = nextSmoothed,
                                    accuracy = magAccuracy,
                                    posture = if (isUpright) DevicePosture.UPRIGHT else DevicePosture.FLAT
                                )
                            )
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

    private fun remapForDisplay(inMatrix: FloatArray, outMatrix: FloatArray) {
        val rotation = displayManager?.getDisplay(Display.DEFAULT_DISPLAY)?.rotation
            ?: Surface.ROTATION_0
        when (rotation) {
            Surface.ROTATION_90 -> SensorManager.remapCoordinateSystem(
                inMatrix,
                SensorManager.AXIS_Y,
                SensorManager.AXIS_MINUS_X,
                outMatrix
            )
            Surface.ROTATION_180 -> SensorManager.remapCoordinateSystem(
                inMatrix,
                SensorManager.AXIS_MINUS_X,
                SensorManager.AXIS_MINUS_Y,
                outMatrix
            )
            Surface.ROTATION_270 -> SensorManager.remapCoordinateSystem(
                inMatrix,
                SensorManager.AXIS_MINUS_Y,
                SensorManager.AXIS_X,
                outMatrix
            )
            else -> System.arraycopy(inMatrix, 0, outMatrix, 0, 9)
        }
    }

    fun hasCompass(): Boolean {
        return sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR) != null ||
            (sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER) != null &&
                sensorManager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD) != null)
    }

    companion object {
        private const val LOW_PASS_ALPHA = 0.15
    }
}
