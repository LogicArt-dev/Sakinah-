package com.logicart.sakinah.core.location

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.logicart.sakinah.core.data.prefs.UserLocation
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class LocationExpansionTest {

    @Test
    fun `cities json has at least 400 locations and includes requested villages`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val all = CitiesLoader.loadAll(context)
        assertTrue("Expected >= 400 cities/villages, found ${all.size}", all.size >= 400)

        val expectedArabicNames = listOf(
            "ميت جابر",
            "شبرا النخلة",
            "بيشة عامر",
            "منيا القمح",
            "البلاشون",
            "بني هلال"
        )
        expectedArabicNames.forEach { name ->
            assertTrue(
                "Missing expected village/city: $name",
                all.any { it.name_ar == name }
            )
        }

        all.forEach { city ->
            assertTrue("Missing Arabic country for ${city.id}", city.country_ar.isNotBlank())
            assertTrue("Missing English country for ${city.id}", city.country_en.isNotBlank())
        }
        assertEquals(all.size, all.map { it.id }.toSet().size)
    }

    @Test
    fun `gps reverse mapping resolves nearest village within 0_15 degrees and returns null far away`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val minyaAlQamh = CitiesLoader.loadAll(context).first { it.name_ar == "منيا القمح" }

        val resolved = CitiesLoader.resolveNearestCity(
            context = context,
            lat = minyaAlQamh.lat + 0.01,
            lng = minyaAlQamh.lng + 0.01,
            tolerance = 0.15
        )
        assertNotNull(resolved)
        assertEquals(
            "${resolved!!.name_ar}، ${resolved.country_ar}",
            CitiesLoader.formatCityWithCountry(resolved, isArabic = true)
        )

        val oceanMiss = CitiesLoader.resolveNearestCity(
            context = context,
            lat = 0.0,
            lng = -45.0,
            tolerance = 0.15
        )
        assertNull(oceanMiss)

        val formattedFallback = CitiesLoader.formatDisplayLocation(
            context = context,
            location = UserLocation(0.0, -45.0, "0.0000, -45.0000"),
            isArabic = false
        )
        assertTrue(formattedFallback.contains("Custom Location"))
    }
}
