package com.logicart.sakinah.core.qibla

import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

object QiblaCalculator {
    // Kaaba coordinates (Mecca)
    private const val KAABA_LAT = 21.4225
    private const val KAABA_LNG = 39.8262
    const val UPRIGHT_PITCH_THRESHOLD_DEG = 45.0

    /**
     * Returns Qibla bearing in degrees from true North (0-360).
     * Formula: great circle initial bearing to Kaaba.
     */
    fun qiblaBearing(userLat: Double, userLng: Double): Double {
        val phi1 = Math.toRadians(userLat)
        val phi2 = Math.toRadians(KAABA_LAT)
        val deltaLambda = Math.toRadians(KAABA_LNG - userLng)
        val y = sin(deltaLambda) * cos(phi2)
        val x = cos(phi1) * sin(phi2) - sin(phi1) * cos(phi2) * cos(deltaLambda)
        val bearing = Math.toDegrees(atan2(y, x))
        return normalize360(bearing)
    }

    /**
     * Angular difference between two bearings (shortest path, -180..180).
     */
    fun angularDifference(a: Double, b: Double): Double {
        var diff = b - a
        while (diff > 180.0) diff -= 360.0
        while (diff < -180.0) diff += 360.0
        return diff
    }

    fun normalize360(deg: Double): Double = ((deg % 360.0) + 360.0) % 360.0

    /**
     * Converts magnetic azimuth to True North azimuth using geomagnetic declination.
     */
    fun applyDeclination(magneticAzimuth: Double, declinationDegrees: Double): Double {
        return normalize360(magneticAzimuth + declinationDegrees)
    }

    /**
     * Computes azimuth for upright holding posture using the rear (-Z) device camera vector
     * projected onto horizontal Earth coordinates (East = -R[2], North = -R[5]).
     */
    fun computeUprightCameraAzimuth(rotationMatrix: FloatArray): Double {
        require(rotationMatrix.size >= 9) { "Rotation matrix must have at least 9 elements" }
        val eastX = -rotationMatrix[2].toDouble()
        val northY = -rotationMatrix[5].toDouble()
        return normalize360(Math.toDegrees(atan2(eastX, northY)))
    }

    /**
     * Computes device azimuth and whether device is upright based on pitch angle.
     */
    fun computeAzimuthDegrees(
        rotationMatrix: FloatArray,
        orientationAnglesRad: FloatArray
    ): Pair<Double, Boolean> {
        require(orientationAnglesRad.size >= 3) { "Orientation array must have 3 elements" }
        val pitchDeg = Math.toDegrees(orientationAnglesRad[1].toDouble())
        return if (abs(pitchDeg) > UPRIGHT_PITCH_THRESHOLD_DEG) {
            computeUprightCameraAzimuth(rotationMatrix) to true
        } else {
            normalize360(Math.toDegrees(orientationAnglesRad[0].toDouble())) to false
        }
    }

    /**
     * Circular low-pass filter on unit circle so 359° -> 1° transitions smoothly without wrapping glitches.
     */
    fun circularSmoothDegrees(
        previousDeg: Double?,
        targetDeg: Double,
        alpha: Double = 0.15
    ): Double {
        val targetNorm = normalize360(targetDeg)
        if (previousDeg == null) return targetNorm
        val a = alpha.coerceIn(0.01, 1.0)
        val prevRad = Math.toRadians(previousDeg)
        val targetRad = Math.toRadians(targetNorm)
        val x = (1.0 - a) * cos(prevRad) + a * cos(targetRad)
        val y = (1.0 - a) * sin(prevRad) + a * sin(targetRad)
        return normalize360(Math.toDegrees(atan2(y, x)))
    }

    fun bearingToCardinal(deg: Double, isArabic: Boolean = false): String {
        val index = (((normalize360(deg) + 22.5) / 45.0).roundToInt() - 0).let {
            ((normalize360(deg) + 22.5) / 45.0).toInt() % 8
        }
        return if (isArabic) {
            when (index) {
                0 -> "ش"
                1 -> "ش ق"
                2 -> "ق"
                3 -> "ج ق"
                4 -> "ج"
                5 -> "ج غ"
                6 -> "غ"
                else -> "ش غ"
            }
        } else {
            when (index) {
                0 -> "N"
                1 -> "NE"
                2 -> "E"
                3 -> "SE"
                4 -> "S"
                5 -> "SW"
                6 -> "W"
                else -> "NW"
            }
        }
    }
}
