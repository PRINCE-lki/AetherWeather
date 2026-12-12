package com.aether.weather.data.remote

import retrofit2.http.GET
import retrofit2.http.Query
import retrofit2.http.Url

interface OpenMeteoService {

    @GET("v1/forecast")
    suspend fun forecast(
        @Query("latitude") latitude: Double,
        @Query("longitude") longitude: Double,
        @Query("current") current: String,
        @Query("hourly") hourly: String,
        @Query("daily") daily: String,
        @Query("timezone") timezone: String = "auto",
        @Query("forecast_days") forecastDays: Int = 7,
        @Query("temperature_unit") temperatureUnit: String = "celsius",
        @Query("wind_speed_unit") windSpeedUnit: String = "kmh",
        @Query("precipitation_unit") precipitationUnit: String = "mm"
    ): ForecastResponse

    @GET
    suspend fun searchLocations(
        @Url url: String,
        @Query("name") name: String,
        @Query("count") count: Int = 12,
        @Query("language") language: String = "en",
        @Query("format") format: String = "json"
    ): GeocodingResponse

    companion object {
        const val FORECAST_BASE_URL = "https://api.open-meteo.com/"
        const val GEOCODING_URL = "https://geocoding-api.open-meteo.com/v1/search"

        const val CURRENT_VARIABLES = "temperature_2m,relative_humidity_2m,apparent_temperature," +
            "is_day,precipitation,rain,showers,snowfall,weather_code,cloud_cover," +
            "pressure_msl,surface_pressure,wind_speed_10m,wind_direction_10m,wind_gusts_10m"

        const val HOURLY_VARIABLES = "temperature_2m,relative_humidity_2m,apparent_temperature," +
            "precipitation_probability,precipitation,weather_code,cloud_cover,visibility," +
            "wind_speed_10m,wind_direction_10m,pressure_msl,uv_index"

        const val DAILY_VARIABLES = "weather_code,temperature_2m_max,temperature_2m_min," +
            "apparent_temperature_max,apparent_temperature_min,sunrise,sunset,uv_index_max," +
            "precipitation_sum,precipitation_probability_max,wind_speed_10m_max,wind_direction_10m_dominant"
    }
}
