package com.aether.weather

import android.app.Application
import com.aether.weather.di.AppContainer
import com.aether.weather.notifications.WeatherNotifications

class AetherApplication : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        WeatherNotifications.ensureChannel(this)
    }
}
