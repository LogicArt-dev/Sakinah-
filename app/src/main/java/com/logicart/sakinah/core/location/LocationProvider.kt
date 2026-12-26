package com.logicart.sakinah.core.location

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.Bundle
import android.os.CancellationSignal
import android.os.Looper
import androidx.core.content.ContextCompat
import com.logicart.sakinah.R
import com.logicart.sakinah.core.data.prefs.UserLocation
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import timber.log.Timber
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume

data class DeviceLocation(
    val latitude: Double,
    val longitude: Double,
    val accuracyMeters: Float = 0f,
    val timestampMs: Long = System.currentTimeMillis(),
    val provider: String = ""
)

@Singleton
class LocationProvider @Inject constructor(
    @ApplicationContext private val context: Context
) {
    fun hasPermission(): Boolean {
        return hasFinePermission() || hasCoarsePermission()
    }

    fun hasFinePermission(): Boolean =
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

    fun hasCoarsePermission(): Boolean =
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

    fun isApproximateOnly(): Boolean =
        hasCoarsePermission() && !hasFinePermission()

    @SuppressLint("MissingPermission")
    suspend fun getCurrentLocation(timeoutMs: Long = DEFAULT_TIMEOUT_MS): DeviceLocation? =
        withContext(Dispatchers.IO) {
            if (!hasPermission()) {
                Timber.d("LocationProvider: no location permission granted")
                return@withContext null
            }
            val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
                ?: return@withContext null

            val activeProviders = buildList {
                if (hasFinePermission() && isProviderSafelyEnabled(lm, LocationManager.GPS_PROVIDER)) {
                    add(LocationManager.GPS_PROVIDER)
                }
                if (isProviderSafelyEnabled(lm, LocationManager.NETWORK_PROVIDER)) {
                    add(LocationManager.NETWORK_PROVIDER)
                }
            }

            // 1. Try fresh fix (API 30+ getCurrentLocation, API < 30 single update fallback)
            val perProviderTimeout = if (activeProviders.size > 1) {
                (timeoutMs * 0.65).toLong().coerceAtLeast(3_000L)
            } else {
                timeoutMs
            }

            for (provider in activeProviders) {
                val fresh = fetchFreshFromProvider(lm, provider, perProviderTimeout)
                if (fresh != null) {
                    Timber.d(
                        "LocationProvider: fresh fix from %s (%.4f, %.4f, acc=%.1fm)",
                        provider,
                        fresh.latitude,
                        fresh.longitude,
                        fresh.accuracy
                    )
                    return@withContext fresh.toDeviceLocation()
                }
            }

            // 2. Fallback: collect lastKnownLocation across GPS / NETWORK / PASSIVE and pick best
            val candidates = listOf(
                LocationManager.GPS_PROVIDER,
                LocationManager.NETWORK_PROVIDER,
                LocationManager.PASSIVE_PROVIDER
            ).mapNotNull { provider ->
                runCatching { lm.getLastKnownLocation(provider) }.getOrNull()
            }

            val best = pickBestLocation(candidates)
            if (best != null) {
                Timber.d(
                    "LocationProvider: fallback lastKnown from %s (%.4f, %.4f, acc=%.1fm)",
                    best.provider,
                    best.latitude,
                    best.longitude,
                    best.accuracy
                )
                return@withContext best.toDeviceLocation()
            }

            Timber.w("LocationProvider: unable to acquire any location fix")
            null
        }

    @SuppressLint("MissingPermission")
    fun getLastKnownLocationFast(): DeviceLocation? {
        if (!hasPermission()) return null
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return null
        val candidates = listOf(
            LocationManager.GPS_PROVIDER,
            LocationManager.NETWORK_PROVIDER,
            LocationManager.PASSIVE_PROVIDER
        ).mapNotNull { provider ->
            runCatching { lm.getLastKnownLocation(provider) }.getOrNull()
        }
        return pickBestLocation(candidates)?.toDeviceLocation()
    }

    private fun isProviderSafelyEnabled(lm: LocationManager, provider: String): Boolean {
        return runCatching { lm.isProviderEnabled(provider) }.getOrDefault(false)
    }

    @SuppressLint("MissingPermission")
    private suspend fun fetchFreshFromProvider(
        lm: LocationManager,
        provider: String,
        timeoutMs: Long
    ): Location? {
        return withTimeoutOrNull(timeoutMs) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                suspendCancellableCoroutine { cont ->
                    val signal = CancellationSignal()
                    cont.invokeOnCancellation {
                        runCatching { signal.cancel() }
                    }
                    try {
                        lm.getCurrentLocation(
                            provider,
                            signal,
                            ContextCompat.getMainExecutor(context)
                        ) { location ->
                            if (cont.isActive) {
                                cont.resume(location)
                            }
                        }
                    } catch (err: Exception) {
                        Timber.w(err, "LocationProvider: getCurrentLocation failed for %s", provider)
                        if (cont.isActive) cont.resume(null)
                    }
                }
            } else {
                suspendCancellableCoroutine { cont ->
                    val listener = object : LocationListener {
                        override fun onLocationChanged(location: Location) {
                            runCatching { lm.removeUpdates(this) }
                            if (cont.isActive) cont.resume(location)
                        }

                        @Deprecated("Deprecated in Java")
                        override fun onStatusChanged(p: String?, status: Int, extras: Bundle?) {}
                        override fun onProviderEnabled(p: String) {}
                        override fun onProviderDisabled(p: String) {}
                    }
                    cont.invokeOnCancellation {
                        runCatching { lm.removeUpdates(listener) }
                    }
                    try {
                        lm.requestLocationUpdates(
                            provider,
                            0L,
                            0f,
                            listener,
                            Looper.getMainLooper()
                        )
                    } catch (err: Exception) {
                        Timber.w(err, "LocationProvider: requestLocationUpdates failed for %s", provider)
                        if (cont.isActive) cont.resume(null)
                    }
                }
            }
        }
    }

    fun resolveNearestCity(
        location: DeviceLocation,
        tolerance: Double = CitiesLoader.DEFAULT_TOLERANCE_DEGREES
    ): City? = CitiesLoader.resolveNearestCity(context, location.latitude, location.longitude, tolerance)

    fun resolveNearestCity(
        lat: Double,
        lng: Double,
        tolerance: Double = CitiesLoader.DEFAULT_TOLERANCE_DEGREES
    ): City? = CitiesLoader.resolveNearestCity(context, lat, lng, tolerance)

    fun buildUserLocation(
        deviceLocation: DeviceLocation,
        isArabic: Boolean,
        tolerance: Double = CitiesLoader.DEFAULT_TOLERANCE_DEGREES
    ): UserLocation {
        val nearestCity = resolveNearestCity(deviceLocation, tolerance)
        val formattedCoords = String.format(
            Locale.US,
            "%.4f, %.4f",
            deviceLocation.latitude,
            deviceLocation.longitude
        )
        val displayName = if (nearestCity != null) {
            CitiesLoader.formatCityWithCountry(nearestCity, isArabic)
        } else {
            "${context.getString(R.string.location_custom_default)} ($formattedCoords)"
        }
        return UserLocation(
            latitude = deviceLocation.latitude,
            longitude = deviceLocation.longitude,
            name = displayName
        )
    }

    private fun Location.toDeviceLocation(): DeviceLocation = DeviceLocation(
        latitude = latitude,
        longitude = longitude,
        accuracyMeters = accuracy,
        timestampMs = if (time > 0L) time else System.currentTimeMillis(),
        provider = provider.orEmpty()
    )

    companion object {
        const val DEFAULT_TIMEOUT_MS = 10_000L
        const val AUTO_REFRESH_MAX_AGE_MS = 24L * 60L * 60L * 1000L

        fun isLocationStale(
            lastTimestampMs: Long,
            nowMs: Long = System.currentTimeMillis(),
            maxAgeMs: Long = AUTO_REFRESH_MAX_AGE_MS
        ): Boolean {
            if (lastTimestampMs <= 0L) return true
            return (nowMs - lastTimestampMs) > maxAgeMs
        }

        fun pickBestLocation(locations: List<Location>): Location? {
            if (locations.isEmpty()) return null
            val twoMinutesMs = 2L * 60L * 1000L
            var best = locations.first()
            for (candidate in locations.drop(1)) {
                val timeDelta = candidate.time - best.time
                val isSignificantlyNewer = timeDelta > twoMinutesMs
                val isSignificantlyOlder = timeDelta < -twoMinutesMs
                val isNewer = timeDelta > 0L

                val accuracyDelta = candidate.accuracy - best.accuracy
                val isMoreAccurate = accuracyDelta < 0f
                val isSameOrLessAccurate = accuracyDelta <= 200f

                if (isSignificantlyNewer) {
                    best = candidate
                } else if (!isSignificantlyOlder) {
                    if (isMoreAccurate || (isNewer && isSameOrLessAccurate)) {
                        best = candidate
                    }
                }
            }
            return best
        }
    }
}
