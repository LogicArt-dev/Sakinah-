package com.logicart.sakinah.feature.qibla

import android.content.Context
import android.hardware.GeomagneticField
import android.hardware.SensorManager
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.logicart.sakinah.core.data.prefs.SettingsRepository
import com.logicart.sakinah.core.location.CitiesLoader
import com.logicart.sakinah.core.qibla.CompassReading
import com.logicart.sakinah.core.qibla.CompassSensorManager
import com.logicart.sakinah.core.qibla.DevicePosture
import com.logicart.sakinah.core.qibla.QiblaCalculator
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

@HiltViewModel
class QiblaViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    settingsRepository: SettingsRepository
) : ViewModel() {

    private val compassManager = CompassSensorManager(context)

    data class UiState(
        val userLat: Double? = null,
        val userLng: Double? = null,
        val locationName: String = "",
        val hasSavedLocation: Boolean = false,
        val qiblaBearing: Double? = null,
        val deviceAzimuth: Double = 0.0,
        val trueAzimuth: Double = 0.0,
        val magneticAzimuth: Double = 0.0,
        val declination: Double = 0.0,
        val angularDiff: Double = 0.0,
        val accuracy: Int = SensorManager.SENSOR_STATUS_ACCURACY_HIGH,
        val posture: DevicePosture = DevicePosture.FLAT,
        val calibrationNeeded: Boolean = false,
        val hasCompass: Boolean = true,
        val manualMode: Boolean = false
    )

    private val _manualMode = MutableStateFlow(false)
    private val _manualLat = MutableStateFlow<Double?>(null)
    private val _manualLng = MutableStateFlow<Double?>(null)

    private val initialCompassStatus = if (compassManager.hasCompass()) {
        SensorManager.SENSOR_STATUS_ACCURACY_HIGH
    } else {
        SensorManager.SENSOR_STATUS_UNRELIABLE
    }

    val state: StateFlow<UiState> = combine(
        settingsRepository.userLocation,
        _manualMode,
        _manualLat,
        _manualLng,
        compassManager.readings()
            .onStart { emit(CompassReading(0.0, initialCompassStatus)) }
            .catch { emit(CompassReading(0.0, SensorManager.SENSOR_STATUS_UNRELIABLE)) }
    ) { loc, manual, mLat, mLng, reading ->
        val lat = if (manual && mLat != null) mLat else loc?.latitude
        val lng = if (manual && mLng != null) mLng else loc?.longitude
        val isArabic = context.resources.configuration.locales[0]
            ?.language?.startsWith("ar", ignoreCase = true) == true
        val locName = if (manual && mLat != null && mLng != null) {
            ""
        } else if (loc != null) {
            CitiesLoader.formatDisplayLocation(context, loc, isArabic)
        } else {
            ""
        }

        val qibla = if (lat != null && lng != null) {
            QiblaCalculator.qiblaBearing(lat, lng)
        } else {
            null
        }

        val declination = if (lat != null && lng != null) {
            runCatching {
                GeomagneticField(
                    lat.toFloat(),
                    lng.toFloat(),
                    0f,
                    System.currentTimeMillis()
                ).declination.toDouble()
            }.getOrDefault(0.0)
        } else {
            0.0
        }

        val trueAzimuth = QiblaCalculator.applyDeclination(reading.azimuthDegrees, declination)
        val diff = qibla?.let {
            QiblaCalculator.angularDifference(trueAzimuth, it)
        } ?: 0.0

        val hasCompass = compassManager.hasCompass()
        val calibrationNeeded = hasCompass && (
            reading.accuracy == SensorManager.SENSOR_STATUS_ACCURACY_LOW ||
                reading.accuracy == SensorManager.SENSOR_STATUS_UNRELIABLE
            )

        UiState(
            userLat = lat,
            userLng = lng,
            locationName = locName,
            hasSavedLocation = loc != null,
            qiblaBearing = qibla,
            deviceAzimuth = trueAzimuth,
            trueAzimuth = trueAzimuth,
            magneticAzimuth = reading.azimuthDegrees,
            declination = declination,
            angularDiff = diff,
            accuracy = reading.accuracy,
            posture = reading.posture,
            calibrationNeeded = calibrationNeeded,
            hasCompass = hasCompass,
            manualMode = manual && mLat != null && mLng != null
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = UiState(hasCompass = compassManager.hasCompass(), accuracy = initialCompassStatus)
    )

    fun setManualMode(enabled: Boolean) {
        _manualMode.value = enabled
    }

    fun setManualCoordinates(lat: Double, lng: Double) {
        _manualLat.value = lat
        _manualLng.value = lng
        _manualMode.value = true
    }

    fun resetCompassFilter() {
        compassManager.resetFilter()
    }
}
