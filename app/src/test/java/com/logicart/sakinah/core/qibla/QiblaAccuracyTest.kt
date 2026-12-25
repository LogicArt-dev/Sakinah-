package com.logicart.sakinah.core.qibla

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class QiblaAccuracyTest {

    @Test
    fun `applyDeclination converts magnetic heading to true north accurately`() {
        assertEquals(15.0, QiblaCalculator.applyDeclination(10.0, 5.0), 0.01)
        assertEquals(5.0, QiblaCalculator.applyDeclination(355.0, 10.0), 0.01)
        assertEquals(350.0, QiblaCalculator.applyDeclination(2.0, -12.0), 0.01)
    }

    @Test
    fun `circular smoothing handles 359 to 1 wraparound without jumping through 180`() {
        val smoothed = QiblaCalculator.circularSmoothDegrees(
            previousDeg = 359.0,
            targetDeg = 1.0,
            alpha = 0.5
        )
        assertTrue("Expected angle near 0/360, got $smoothed", smoothed >= 359.0 || smoothed <= 1.0)
    }

    @Test
    fun `computeUprightCameraAzimuth resolves North East South West when upright`() {
        // Upright facing North: -Z points North -> R[2]=0, R[5]=-1
        val northMatrix = floatArrayOf(
            1f, 0f, 0f,
            0f, 0f, -1f,
            0f, 1f, 0f
        )
        assertEquals(0.0, QiblaCalculator.computeUprightCameraAzimuth(northMatrix), 0.1)

        // Upright facing East: -Z points East -> R[2]=-1, R[5]=0
        val eastMatrix = floatArrayOf(
            0f, 0f, -1f,
            1f, 0f, 0f,
            0f, 1f, 0f
        )
        assertEquals(90.0, QiblaCalculator.computeUprightCameraAzimuth(eastMatrix), 0.1)

        // Upright facing South: -Z points South -> R[2]=0, R[5]=1
        val southMatrix = floatArrayOf(
            -1f, 0f, 0f,
            0f, 0f, 1f,
            0f, 1f, 0f
        )
        assertEquals(180.0, QiblaCalculator.computeUprightCameraAzimuth(southMatrix), 0.1)

        // Upright facing West: -Z points West -> R[2]=1, R[5]=0
        val westMatrix = floatArrayOf(
            0f, 0f, 1f,
            -1f, 0f, 0f,
            0f, 1f, 0f
        )
        assertEquals(270.0, QiblaCalculator.computeUprightCameraAzimuth(westMatrix), 0.1)
    }

    @Test
    fun `computeAzimuthDegrees switches posture when pitch exceeds 45 degrees`() {
        val northMatrix = floatArrayOf(
            1f, 0f, 0f,
            0f, 0f, -1f,
            0f, 1f, 0f
        )
        val flatOrientation = floatArrayOf(Math.toRadians(135.0).toFloat(), Math.toRadians(10.0).toFloat(), 0f)
        val (flatAzimuth, isUprightFlat) = QiblaCalculator.computeAzimuthDegrees(northMatrix, flatOrientation)
        assertFalse(isUprightFlat)
        assertEquals(135.0, flatAzimuth, 0.2)

        val uprightOrientation = floatArrayOf(Math.toRadians(135.0).toFloat(), Math.toRadians(-70.0).toFloat(), 0f)
        val (uprightAzimuth, isUpright) = QiblaCalculator.computeAzimuthDegrees(northMatrix, uprightOrientation)
        assertTrue(isUpright)
        assertEquals(0.0, uprightAzimuth, 0.2)
    }

    @Test
    fun `bearingToCardinal returns localized labels`() {
        assertEquals("N", QiblaCalculator.bearingToCardinal(359.0, isArabic = false))
        assertEquals("SE", QiblaCalculator.bearingToCardinal(136.0, isArabic = false))
        assertEquals("ج ق", QiblaCalculator.bearingToCardinal(136.0, isArabic = true))
    }
}
