package com.aether.weather.domain.model

/** Broad visual families used by the animated weather artwork and dynamic backgrounds. */
enum class Sky {
    CLEAR,
    PARTLY_CLOUDY,
    CLOUDY,
    FOG,
    RAIN,
    SNOW,
    THUNDER
}

data class WeatherCondition(
    val code: Int,
    val label: String,
    val sky: Sky
) {
    val isWet: Boolean
        get() = sky == Sky.RAIN || sky == Sky.THUNDER || sky == Sky.SNOW
}

private fun condition(code: Int, label: String, sky: Sky) = WeatherCondition(code, label, sky)

/**
 * WMO weather interpretation codes used by Open-Meteo.
 * https://open-meteo.com/en/docs#weathervariables
 */
fun conditionFor(code: Int): WeatherCondition = when (code) {
    0 -> condition(code, "Clear sky", Sky.CLEAR)
    1 -> condition(code, "Mainly clear", Sky.CLEAR)
    2 -> condition(code, "Partly cloudy", Sky.PARTLY_CLOUDY)
    3 -> condition(code, "Overcast", Sky.CLOUDY)
    45 -> condition(code, "Fog", Sky.FOG)
    48 -> condition(code, "Rime fog", Sky.FOG)
    51 -> condition(code, "Light drizzle", Sky.RAIN)
    53 -> condition(code, "Drizzle", Sky.RAIN)
    55 -> condition(code, "Dense drizzle", Sky.RAIN)
    56 -> condition(code, "Freezing drizzle", Sky.RAIN)
    57 -> condition(code, "Freezing drizzle", Sky.RAIN)
    61 -> condition(code, "Light rain", Sky.RAIN)
    63 -> condition(code, "Rain", Sky.RAIN)
    65 -> condition(code, "Heavy rain", Sky.RAIN)
    66 -> condition(code, "Freezing rain", Sky.RAIN)
    67 -> condition(code, "Freezing rain", Sky.RAIN)
    71 -> condition(code, "Light snow", Sky.SNOW)
    73 -> condition(code, "Snow", Sky.SNOW)
    75 -> condition(code, "Heavy snow", Sky.SNOW)
    77 -> condition(code, "Snow grains", Sky.SNOW)
    80 -> condition(code, "Light showers", Sky.RAIN)
    81 -> condition(code, "Rain showers", Sky.RAIN)
    82 -> condition(code, "Violent showers", Sky.RAIN)
    85 -> condition(code, "Snow showers", Sky.SNOW)
    86 -> condition(code, "Heavy snow showers", Sky.SNOW)
    95 -> condition(code, "Thunderstorm", Sky.THUNDER)
    96 -> condition(code, "Thunderstorm, hail", Sky.THUNDER)
    99 -> condition(code, "Severe thunderstorm", Sky.THUNDER)
    else -> condition(code, "Variable sky", Sky.CLOUDY)
}
