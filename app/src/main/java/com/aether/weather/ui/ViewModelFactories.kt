package com.aether.weather.ui

import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.aether.weather.data.LocationProvider
import com.aether.weather.data.SettingsRepository
import com.aether.weather.data.WeatherRepository
import com.aether.weather.notifications.NotificationScheduler
import com.aether.weather.ui.explore.ExploreViewModel
import com.aether.weather.ui.home.WeatherViewModel

object ViewModelFactories {

    fun weather(
        weatherRepository: WeatherRepository,
        settingsRepository: SettingsRepository,
        locationProvider: LocationProvider,
        notificationScheduler: NotificationScheduler
    ): ViewModelProvider.Factory = viewModelFactory {
        initializer {
            WeatherViewModel(
                weatherRepository = weatherRepository,
                settingsRepository = settingsRepository,
                locationProvider = locationProvider,
                notificationScheduler = notificationScheduler
            )
        }
    }

    fun explore(
        weatherRepository: WeatherRepository,
        settingsRepository: SettingsRepository
    ): ViewModelProvider.Factory = viewModelFactory {
        initializer {
            ExploreViewModel(
                weatherRepository = weatherRepository,
                settingsRepository = settingsRepository
            )
        }
    }
}
