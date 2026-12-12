package com.aether.weather.domain.model

import kotlinx.serialization.Serializable
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import kotlin.math.abs

/**
 * A place the app can show weather for. Persisted as JSON in DataStore, so it stays serializable.
 */
@Serializable
data class GeoLocation(
    val id: Long = 0L,
    val name: String,
    val admin1: String? = null,
    val country: String? = null,
    val countryCode: String? = null,
    val latitude: Double,
    val longitude: Double,
    val timezone: String? = null,
    val isCurrentLocation: Boolean = false
) {
    val subtitle: String
        get() = listOfNotNull(admin1, country)
            .filter { it.isNotBlank() && it != name }
            .distinct()
            .joinToString(", ")

    fun matches(other: GeoLocation): Boolean =
        (abs(latitude - other.latitude) < 0.02 && abs(longitude - other.longitude) < 0.02) ||
            (name.equals(other.name, ignoreCase = true) &&
                country.equals(other.country, ignoreCase = true) &&
                abs(latitude - other.latitude) < 0.5)

    val coordinateLabel: String
        get() = "%.2f°, %.2f°".format(latitude, longitude)
}

data class CurrentWeather(
    val time: LocalDateTime,
    val temperatureC: Double,
    val feelsLikeC: Double,
    val humidity: Int,
    val windSpeedKmh: Double,
    val windDirection: Int,
    val windGustKmh: Double,
    val precipitationMm: Double,
    val weatherCode: Int,
    val cloudCover: Int,
    val pressureHpa: Double,
    val uvIndex: Double,
    val isDay: Boolean
)

data class HourlyForecast(
    val time: LocalDateTime,
    val temperatureC: Double,
    val feelsLikeC: Double,
    val humidity: Int,
    val precipitationProbability: Int,
    val precipitationMm: Double,
    val weatherCode: Int,
    val cloudCover: Int,
    val visibilityMeters: Double,
    val windSpeedKmh: Double,
    val windDirection: Int,
    val pressureHpa: Double,
    val uvIndex: Double
)

data class DailyForecast(
    val date: LocalDate,
    val weatherCode: Int,
    val maxC: Double,
    val minC: Double,
    val feelsMaxC: Double,
    val feelsMinC: Double,
    val sunrise: LocalDateTime?,
    val sunset: LocalDateTime?,
    val uvMax: Double,
    val precipitationSumMm: Double,
    val precipitationProbability: Int,
    val windMaxKmh: Double,
    val windDirection: Int
)

data class WeatherSnapshot(
    val location: GeoLocation,
    val timezone: String,
    val fetchedAt: Long,
    val fromCache: Boolean,
    val current: CurrentWeather,
    val hourly: List<HourlyForecast>,
    val daily: List<DailyForecast>
) {
    val zone: ZoneId
        get() = runCatching { ZoneId.of(timezone) }.getOrDefault(ZoneId.systemDefault())

    val condition: WeatherCondition
        get() = conditionFor(current.weatherCode)

    val today: DailyForecast?
        get() = daily.firstOrNull()

    val upcomingHours: List<HourlyForecast>
        get() {
            if (hourly.isEmpty()) return emptyList()
            val now = LocalDateTime.now(zone).minusMinutes(30)
            val start = hourly.indexOfFirst { !it.time.isBefore(now) }.takeIf { it >= 0 } ?: 0
            return hourly.drop(start)
        }

    /** Hourly values for the next [count] hours, starting at the current hour. */
    fun nextHours(count: Int): List<HourlyForecast> = upcomingHours.take(count)

    val highC: Double
        get() = today?.maxC ?: hourly.maxOfOrNull { it.temperatureC } ?: current.temperatureC

    val lowC: Double
        get() = today?.minC ?: hourly.minOfOrNull { it.temperatureC } ?: current.temperatureC
}
