package com.logicart.sakinah.core.location

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.LocationManager
import androidx.core.content.ContextCompat
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

data class DeviceLocation(val latitude: Double, val longitude: Double)

@Singleton
class LocationProvider @Inject constructor(
    @ApplicationContext private val context: Context
) {
    fun hasPermission(): Boolean {
        val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION)
        val coarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION)
        return fine == PackageManager.PERMISSION_GRANTED || coarse == PackageManager.PERMISSION_GRANTED
    }

    @SuppressLint("MissingPermission")
    suspend fun getCurrentLocation(): DeviceLocation? = withContext(Dispatchers.IO) {
        if (!hasPermission()) return@withContext null
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
            ?: return@withContext null

        // Try GPS first, then Network, then Passive (no Google Play Services)
        val providers = listOf(
            LocationManager.GPS_PROVIDER,
            LocationManager.NETWORK_PROVIDER,
            LocationManager.PASSIVE_PROVIDER
        ).filter { lm.isProviderEnabled(it) }

        for (provider in providers) {
            val lastKnown = lm.getLastKnownLocation(provider)
            if (lastKnown != null) {
                return@withContext DeviceLocation(lastKnown.latitude, lastKnown.longitude)
            }
        }
        null
    }

    fun resolveNearestCity(
        location: DeviceLocation,
        tolerance: Double = 0.15
    ): City? = CitiesLoader.resolveNearestCity(context, location.latitude, location.longitude, tolerance)

    fun resolveNearestCity(
        lat: Double,
        lng: Double,
        tolerance: Double = 0.15
    ): City? = CitiesLoader.resolveNearestCity(context, lat, lng, tolerance)
}
