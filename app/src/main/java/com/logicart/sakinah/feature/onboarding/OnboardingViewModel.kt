package com.logicart.sakinah.feature.onboarding

import android.content.Context
import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.logicart.sakinah.R
import com.logicart.sakinah.core.data.prefs.SettingsRepository
import com.logicart.sakinah.core.data.prefs.UserLocation
import com.logicart.sakinah.core.location.CitiesLoader
import com.logicart.sakinah.core.location.City
import com.logicart.sakinah.core.location.LocationPermissionState
import com.logicart.sakinah.core.location.LocationProvider
import com.logicart.sakinah.core.notifications.PrayerAlarmScheduler
import com.logicart.sakinah.core.packs.PackAutoDownloader
import com.logicart.sakinah.core.prayer.PrayerMethod
import com.logicart.sakinah.core.security.AppLockState
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Locale
import javax.inject.Inject

@HiltViewModel
class OnboardingViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val settingsRepository: SettingsRepository,
    private val locationProvider: LocationProvider,
    private val appLockState: AppLockState,
    private val alarmScheduler: PrayerAlarmScheduler,
    private val packAutoDownloader: PackAutoDownloader
) : ViewModel() {

    data class UiState(
        val selectedMethod: PrayerMethod = PrayerMethod.EGYPTIAN,
        val locationName: String? = null,
        val latitude: Double? = null,
        val longitude: Double? = null,
        val isFetchingLocation: Boolean = false,
        val isApproximateOnly: Boolean = false,
        val permissionState: LocationPermissionState = LocationPermissionState.NOT_REQUESTED,
        @StringRes val errorMessageRes: Int? = null
    )

    private val _state = MutableStateFlow(UiState())
    val state: StateFlow<UiState> = _state.asStateFlow()

    init {
        if (locationProvider.hasPermission()) {
            _state.update {
                it.copy(
                    permissionState = LocationPermissionState.GRANTED,
                    isApproximateOnly = locationProvider.isApproximateOnly()
                )
            }
            fetchDeviceLocation()
        }
    }

    fun onPermissionResult(granted: Boolean, shouldShowRationale: Boolean) {
        if (granted) {
            _state.update {
                it.copy(
                    permissionState = LocationPermissionState.GRANTED,
                    isApproximateOnly = locationProvider.isApproximateOnly(),
                    errorMessageRes = null
                )
            }
            fetchDeviceLocation()
        } else {
            _state.update {
                it.copy(
                    permissionState = if (shouldShowRationale) {
                        LocationPermissionState.DENIED_ONCE
                    } else {
                        LocationPermissionState.DENIED_PERMANENTLY
                    }
                )
            }
        }
    }

    fun fetchDeviceLocation() {
        viewModelScope.launch {
            _state.update { it.copy(isFetchingLocation = true, errorMessageRes = null) }
            val loc = locationProvider.getCurrentLocation()
            if (loc != null) {
                val isArabic = context.resources.configuration.locales[0]
                    ?.language?.startsWith("ar", ignoreCase = true) == true
                val resolved = locationProvider.buildUserLocation(loc, isArabic)
                _state.update {
                    it.copy(
                        latitude = resolved.latitude,
                        longitude = resolved.longitude,
                        locationName = resolved.name,
                        isApproximateOnly = locationProvider.isApproximateOnly(),
                        isFetchingLocation = false,
                        errorMessageRes = null
                    )
                }
            } else {
                _state.update {
                    it.copy(
                        isFetchingLocation = false,
                        errorMessageRes = R.string.onboarding_location_failed
                    )
                }
            }
        }
    }

    fun setManualLocation(lat: Double, lng: Double, name: String) {
        _state.update {
            it.copy(
                latitude = lat,
                longitude = lng,
                locationName = name,
                errorMessageRes = null
            )
        }
    }

    fun setCityLocation(city: City, isArabic: Boolean) {
        _state.update {
            it.copy(
                latitude = city.lat,
                longitude = city.lng,
                locationName = CitiesLoader.formatCityWithCountry(city, isArabic),
                errorMessageRes = null
            )
        }
    }

    fun setMethod(method: PrayerMethod) {
        _state.update { it.copy(selectedMethod = method) }
    }

    fun complete(onDone: () -> Unit) {
        viewModelScope.launch {
            val s = _state.value
            val lat = s.latitude ?: return@launch
            val lng = s.longitude ?: return@launch
            settingsRepository.setUserLocation(
                UserLocation(
                    latitude = lat,
                    longitude = lng,
                    name = s.locationName ?: String.format(Locale.US, "%.4f, %.4f", lat, lng)
                )
            )
            settingsRepository.setCalculationMethod(s.selectedMethod)
            appLockState.markUnlocked()
            settingsRepository.setOnboardingCompleted(true)
            runCatching { alarmScheduler.rescheduleAll() }
            runCatching { packAutoDownloader.checkAndAutoDownload() }
            onDone()
        }
    }
}
