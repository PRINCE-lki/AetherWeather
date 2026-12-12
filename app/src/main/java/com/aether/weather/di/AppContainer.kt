package com.aether.weather.di

import android.content.Context
import com.aether.weather.BuildConfig
import com.aether.weather.data.LocationProvider
import com.aether.weather.data.SettingsRepository
import com.aether.weather.data.WeatherRepository
import com.aether.weather.data.remote.OpenMeteoService
import com.aether.weather.notifications.NotificationScheduler
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.io.File
import java.util.concurrent.TimeUnit

/**
 * Small manual dependency container. One instance per process keeps Retrofit, OkHttp and DataStore
 * singletons without pulling in a DI framework.
 */
class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
        explicitNulls = false
        encodeDefaults = true
    }

    private val okHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .writeTimeout(20, TimeUnit.SECONDS)
        .callTimeout(35, TimeUnit.SECONDS)
        .retryOnConnectionFailure(true)
        .apply {
            if (BuildConfig.DEBUG) {
                addInterceptor(
                    HttpLoggingInterceptor().apply {
                        level = HttpLoggingInterceptor.Level.BASIC
                    }
                )
            }
        }
        .build()

    private val retrofit = Retrofit.Builder()
        .baseUrl(OpenMeteoService.FORECAST_BASE_URL)
        .client(okHttpClient)
        .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
        .build()

    private val service: OpenMeteoService = retrofit.create(OpenMeteoService::class.java)

    val settingsRepository = SettingsRepository(appContext)
    val weatherRepository = WeatherRepository(
        cacheDir = File(appContext.cacheDir, "weather"),
        service = service,
        json = json
    )
    val locationProvider = LocationProvider(appContext)
    val notificationScheduler = NotificationScheduler(appContext)
}
