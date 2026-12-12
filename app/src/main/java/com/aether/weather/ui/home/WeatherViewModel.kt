package com.aether.weather.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aether.weather.data.LocationProvider
import com.aether.weather.data.SettingsRepository
import com.aether.weather.data.WeatherDataException
import com.aether.weather.data.WeatherRepository
import com.aether.weather.domain.model.AppSettings
import com.aether.weather.domain.model.GeoLocation
import com.aether.weather.domain.model.TempUnit
import com.aether.weather.domain.model.ThemeMode
import com.aether.weather.domain.model.WeatherSnapshot
import com.aether.weather.domain.model.WindUnit
import com.aether.weather.notifications.NotificationScheduler
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class WeatherUiState(
    val settings: AppSettings = AppSettings(),
    val snapshot: WeatherSnapshot? = null,
    val settingsLoaded: Boolean = false,
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val isLocating: Boolean = false,
    val error: String? = null,
    val offline: Boolean = false,
    val locationMessage: String? = null,
    val hasLocationPermission: Boolean = false
) {
    val isFavorite: Boolean
        get() {
            val location = snapshot?.location ?: return false
            return settings.favorites.any { it.matches(location) }
        }
}

private data class WeatherDataState(
    val snapshot: WeatherSnapshot? = null,
    val loading: Boolean = true,
    val refreshing: Boolean = false,
    val locating: Boolean = false,
    val error: String? = null,
    val offline: Boolean = false,
    val locationMessage: String? = null
)

class WeatherViewModel(
    private val weatherRepository: WeatherRepository,
    private val settingsRepository: SettingsRepository,
    private val locationProvider: LocationProvider,
    private val notificationScheduler: NotificationScheduler
) : ViewModel() {

    private val data = MutableStateFlow(WeatherDataState())
    private val settingsState = settingsRepository.settings
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val messages = _messages.asSharedFlow()

    private var loadJob: Job? = null

    val uiState = combine(settingsState, data) { settings, dataState ->
        WeatherUiState(
            settings = settings ?: AppSettings(),
            snapshot = dataState.snapshot,
            settingsLoaded = settings != null,
            isLoading = dataState.loading || settings == null,
            isRefreshing = dataState.refreshing,
            isLocating = dataState.locating,
            error = dataState.error,
            offline = dataState.offline,
            locationMessage = dataState.locationMessage,
            hasLocationPermission = locationProvider.hasPermission()
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = WeatherUiState()
    )

    init {
        viewModelScope.launch {
            settingsState
                .filterNotNull()
                .map { it.selectedLocation }
                .distinctUntilChanged()
                .collect { location ->
                    if (location == null) {
                        loadJob?.cancel()
                        data.update {
                            it.copy(
                                snapshot = null,
                                loading = false,
                                refreshing = false,
                                error = null,
                                offline = false
                            )
                        }
                    } else {
                        startLoad(location, force = false)
                    }
                }
        }
    }

    fun selectLocation(location: GeoLocation) {
        viewModelScope.launch {
            settingsRepository.setSelectedLocation(location)
        }
    }

    fun useCurrentLocation() {
        if (!locationProvider.hasPermission()) {
            data.update {
                it.copy(locationMessage = "Location permission is needed to find your local forecast.")
            }
            return
        }
        if (!locationProvider.isLocationEnabled()) {
            data.update {
                it.copy(locationMessage = "Location services are off. Turn them on, or search for a city.")
            }
            return
        }
        if (data.value.locating) return

        viewModelScope.launch {
            data.update { it.copy(locating = true, locationMessage = null) }
            val location = locationProvider.currentLocation()
            if (location == null) {
                data.update {
                    it.copy(
                        locating = false,
                        locationMessage = "Couldn't get a location fix. Try again, or search for a city."
                    )
                }
            } else {
                data.update { it.copy(locating = false) }
                settingsRepository.setSelectedLocation(location)
            }
        }
    }

    fun onLocationPermissionDenied() {
        data.update {
            it.copy(
                locationMessage = "Permission denied. You can still search for any city, or enable location in Settings."
            )
        }
    }

    fun refresh() {
        val location = settingsState.value?.selectedLocation ?: return
        startLoad(location, force = true)
    }

    fun refreshIfStale() {
        val snapshot = data.value.snapshot ?: return
        if (data.value.loading || data.value.refreshing) return
        val age = System.currentTimeMillis() - snapshot.fetchedAt
        if (age > STALE_AFTER_MS) {
            val location = settingsState.value?.selectedLocation ?: snapshot.location
            startLoad(location, force = true)
        }
    }

    fun toggleFavorite() {
        val location = data.value.snapshot?.location ?: return
        viewModelScope.launch { settingsRepository.toggleFavorite(location) }
    }

    fun setTempUnit(unit: TempUnit) {
        viewModelScope.launch { settingsRepository.setTempUnit(unit) }
    }

    fun setWindUnit(unit: WindUnit) {
        viewModelScope.launch { settingsRepository.setWindUnit(unit) }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { settingsRepository.setThemeMode(mode) }
    }

    fun setReduceMotion(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setReduceMotion(enabled) }
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setNotificationsEnabled(enabled)
            notificationScheduler.setEnabled(enabled)
            _messages.emit(
                if (enabled) "Weather updates are on. You'll hear from Aether every six hours."
                else "Weather updates are off."
            )
        }
    }

    fun clearCache() {
        viewModelScope.launch {
            weatherRepository.clearCache()
            _messages.emit("Saved forecasts cleared.")
        }
    }

    private fun startLoad(location: GeoLocation, force: Boolean) {
        loadJob?.cancel()
        loadJob = viewModelScope.launch { load(location, force) }
    }

    private suspend fun load(location: GeoLocation, force: Boolean) {
        data.update { current ->
            val sameLocation = current.snapshot?.location?.matches(location) == true
            current.copy(
                snapshot = if (sameLocation) current.snapshot else null,
                loading = !sameLocation,
                refreshing = sameLocation,
                error = null,
                offline = false,
                locationMessage = null
            )
        }

        try {
            val snapshot = weatherRepository.load(location, force)
            data.update {
                it.copy(
                    snapshot = snapshot,
                    loading = false,
                    refreshing = false,
                    error = null,
                    offline = snapshot.fromCache
                )
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            data.update {
                it.copy(
                    loading = false,
                    refreshing = false,
                    error = (error as? WeatherDataException)?.message
                        ?: error.message
                        ?: "The forecast couldn't be loaded."
                )
            }
        }
    }

    private companion object {
        const val STALE_AFTER_MS = 20 * 60 * 1000L
    }
}
