package com.logicart.sakinah.core.qibla

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class QiblaCalculatorTest {

    @Test
    fun `cairo qibla bearing is about 136 degrees`() {
        val bearing = QiblaCalculator.qiblaBearing(30.0444, 31.2357)
        assertTrue("Bearing $bearing expected ~136°", bearing in 133.0..140.0)
    }

    @Test
    fun `london qibla bearing is about 119 degrees`() {
        val bearing = QiblaCalculator.qiblaBearing(51.5074, -0.1278)
        assertTrue("Bearing $bearing expected ~119°", bearing in 115.0..123.0)
    }

    @Test
    fun `new york qibla bearing is about 58 degrees`() {
        val bearing = QiblaCalculator.qiblaBearing(40.7128, -74.0060)
        assertTrue("Bearing $bearing expected ~58°", bearing in 55.0..62.0)
    }

    @Test
    fun `jakarta qibla bearing is about 295 degrees`() {
        val bearing = QiblaCalculator.qiblaBearing(-6.2088, 106.8456)
        assertTrue("Bearing $bearing expected ~295°", bearing in 292.0..298.0)
    }

    @Test
    fun `angular difference handles wraparound`() {
        assertEquals(10.0, QiblaCalculator.angularDifference(355.0, 5.0), 0.01)
        assertEquals(-10.0, QiblaCalculator.angularDifference(5.0, 355.0), 0.01)
        assertEquals(0.0, QiblaCalculator.angularDifference(180.0, 180.0), 0.01)
        assertEquals(180.0, QiblaCalculator.angularDifference(0.0, 180.0), 0.01)
        assertEquals(-180.0, QiblaCalculator.angularDifference(180.0, 0.0), 0.01)
    }

    @Test
    fun `bearing is always in 0-360 range`() {
        val points = listOf(
            30.0444 to 31.2357,
            51.5074 to -0.1278,
            40.7128 to -74.0060,
            -6.2088 to 106.8456,
            -33.8688 to 151.2093,
            35.6762 to 139.6503
        )
        points.forEach { (lat, lng) ->
            val b = QiblaCalculator.qiblaBearing(lat, lng)
            assertTrue("Bearing $b out of range for ($lat, $lng)", b in 0.0..360.0)
        }
    }
}
