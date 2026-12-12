package com.aether.weather.data.remote

import com.aether.weather.domain.model.CurrentWeather
import com.aether.weather.domain.model.DailyForecast
import com.aether.weather.domain.model.GeoLocation
import com.aether.weather.domain.model.HourlyForecast
import com.aether.weather.domain.model.WeatherSnapshot
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import kotlin.math.abs

internal class EmptyForecastException : IllegalStateException("Open-Meteo returned no forecast data")

fun ForecastResponse.toSnapshot(
    location: GeoLocation,
    fetchedAt: Long,
    fromCache: Boolean
): WeatherSnapshot {
    val zoneName = timezone?.takeIf { it.isNotBlank() } ?: "UTC"
    val zone = runCatching { ZoneId.of(zoneName) }.getOrDefault(ZoneId.of("UTC"))
    val hourlyPoints = hourly?.toHourly() ?: emptyList()
    val dailyPoints = daily?.toDaily() ?: emptyList()

    val currentTime = current?.time?.parseDateTime()
        ?: nearestHour(hourlyPoints, zone)
        ?: throw EmptyForecastException()

    val nearest = hourlyPoints.minByOrNull {
        abs(Duration.between(it.time, currentTime).toMinutes())
    }

    val temperature = current?.temperature ?: nearest?.temperatureC ?: throw EmptyForecastException()
    val weatherCode = current?.weatherCode ?: nearest?.weatherCode ?: 3

    val currentWeather = CurrentWeather(
        time = currentTime,
        temperatureC = temperature,
        feelsLikeC = current?.apparentTemperature ?: nearest?.feelsLikeC ?: temperature,
        humidity = current?.humidity ?: nearest?.humidity ?: 0,
        windSpeedKmh = current?.windSpeed ?: nearest?.windSpeedKmh ?: 0.0,
        windDirection = current?.windDirection ?: nearest?.windDirection ?: 0,
        windGustKmh = current?.windGusts ?: nearest?.windSpeedKmh ?: 0.0,
        precipitationMm = current?.precipitation ?: 0.0,
        weatherCode = weatherCode,
        cloudCover = current?.cloudCover ?: nearest?.cloudCover ?: 0,
        pressureHpa = current?.pressureMsl ?: nearest?.pressureHpa ?: 1013.0,
        uvIndex = nearest?.uvIndex ?: 0.0,
        isDay = (current?.isDay ?: 1) == 1
    )

    return WeatherSnapshot(
        location = location,
        timezone = zoneName,
        fetchedAt = fetchedAt,
        fromCache = fromCache,
        current = currentWeather,
        hourly = hourlyPoints,
        daily = dailyPoints
    )
}

private fun nearestHour(hours: List<HourlyForecast>, zone: ZoneId): LocalDateTime? {
    if (hours.isEmpty()) return null
    val now = LocalDateTime.now(zone)
    return hours.minByOrNull { abs(Duration.between(it.time, now).toMinutes()) }?.time
}

private fun HourlyDto.toHourly(): List<HourlyForecast> {
    if (time.isEmpty()) return emptyList()
    return time.indices.mapNotNull { i ->
        val timestamp = time.getOrNull(i)?.parseDateTime() ?: return@mapNotNull null
        val temp = temperature.getOrNull(i) ?: return@mapNotNull null
        HourlyForecast(
            time = timestamp,
            temperatureC = temp,
            feelsLikeC = apparentTemperature.getOrNull(i) ?: temp,
            humidity = humidity.getOrNull(i) ?: 0,
            precipitationProbability = precipitationProbability.getOrNull(i) ?: 0,
            precipitationMm = precipitation.getOrNull(i) ?: 0.0,
            weatherCode = weatherCode.getOrNull(i) ?: 3,
            cloudCover = cloudCover.getOrNull(i) ?: 0,
            visibilityMeters = visibility.getOrNull(i) ?: 0.0,
            windSpeedKmh = windSpeed.getOrNull(i) ?: 0.0,
            windDirection = windDirection.getOrNull(i) ?: 0,
            pressureHpa = pressureMsl.getOrNull(i) ?: 1013.0,
            uvIndex = uvIndex.getOrNull(i) ?: 0.0
        )
    }
}

private fun DailyDto.toDaily(): List<DailyForecast> {
    if (time.isEmpty()) return emptyList()
    return time.indices.mapNotNull { i ->
        val date = runCatching { LocalDate.parse(time[i]) }.getOrNull() ?: return@mapNotNull null
        val max = temperatureMax.getOrNull(i) ?: return@mapNotNull null
        val min = temperatureMin.getOrNull(i) ?: max
        DailyForecast(
            date = date,
            weatherCode = weatherCode.getOrNull(i) ?: 3,
            maxC = max,
            minC = min,
            feelsMaxC = apparentMax.getOrNull(i) ?: max,
            feelsMinC = apparentMin.getOrNull(i) ?: min,
            sunrise = sunrise.getOrNull(i).parseDateTime(),
            sunset = sunset.getOrNull(i).parseDateTime(),
            uvMax = uvIndexMax.getOrNull(i) ?: 0.0,
            precipitationSumMm = precipitationSum.getOrNull(i) ?: 0.0,
            precipitationProbability = precipitationProbabilityMax.getOrNull(i) ?: 0,
            windMaxKmh = windSpeedMax.getOrNull(i) ?: 0.0,
            windDirection = windDirectionDominant.getOrNull(i) ?: 0
        )
    }
}

private fun String?.parseDateTime(): LocalDateTime? {
    if (this.isNullOrBlank()) return null
    return runCatching { LocalDateTime.parse(this) }
        .recoverCatching { LocalDate.parse(this).atStartOfDay() }
        .getOrNull()
}

fun GeoResultDto.toLocation(): GeoLocation? {
    val lat = latitude ?: return null
    val lon = longitude ?: return null
    val place = name?.takeIf { it.isNotBlank() } ?: return null
    return GeoLocation(
        id = id ?: 0L,
        name = place,
        admin1 = admin1,
        country = country,
        countryCode = countryCode,
        latitude = lat,
        longitude = lon,
        timezone = timezone
    )
}
