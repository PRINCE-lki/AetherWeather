package com.aether.weather.domain.model

import kotlinx.serialization.Serializable
import kotlin.math.roundToInt

@Serializable
enum class TempUnit(val label: String, val shortLabel: String) {
    CELSIUS("Celsius", "C"),
    FAHRENHEIT("Fahrenheit", "F")
}

@Serializable
enum class WindUnit(val label: String, val shortLabel: String) {
    KMH("Kilometres per hour", "km/h"),
    MS("Metres per second", "m/s"),
    MPH("Miles per hour", "mph"),
    KNOTS("Knots", "kn")
}

@Serializable
enum class ThemeMode(val label: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark")
}

@Serializable
data class AppSettings(
    val tempUnit: TempUnit = TempUnit.CELSIUS,
    val windUnit: WindUnit = WindUnit.KMH,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val reduceMotion: Boolean = false,
    val notificationsEnabled: Boolean = false,
    val selectedLocation: GeoLocation? = null,
    val favorites: List<GeoLocation> = emptyList()
)

fun Double.temperatureIn(unit: TempUnit): Double =
    if (unit == TempUnit.CELSIUS) this else this * 9.0 / 5.0 + 32.0

fun Double.formatTemperature(unit: TempUnit, includeUnit: Boolean = false, decimals: Int = 0): String {
    val value = temperatureIn(unit)
    val pattern = if (decimals == 0) "%.0f°" else "%.${decimals}f°"
    val base = pattern.format(value)
    return if (includeUnit) "$base${unit.shortLabel}" else base
}

fun Double.roundTemperature(unit: TempUnit): Int = temperatureIn(unit).roundToInt()

fun Int.formatTemperature(unit: TempUnit, includeUnit: Boolean = false): String =
    toDouble().formatTemperature(unit, includeUnit)

fun Double.windIn(unit: WindUnit): Double = when (unit) {
    WindUnit.KMH -> this
    WindUnit.MS -> this / 3.6
    WindUnit.MPH -> this / 1.609344
    WindUnit.KNOTS -> this / 1.852
}

fun Double.formatWind(unit: WindUnit, includeUnit: Boolean = true): String {
    val value = windIn(unit)
    val decimals = if (unit == WindUnit.MS && value < 10) 1 else 0
    val number = if (decimals == 1) "%.1f".format(value) else "%.0f".format(value)
    return if (includeUnit) "$number ${unit.shortLabel}" else number
}

fun windCompassPoint(degrees: Int): String {
    val directions = listOf(
        "N", "NNE", "NE", "ENE",
        "E", "ESE", "SE", "SSE",
        "S", "SSW", "SW", "WSW",
        "W", "WNW", "NW", "NNW"
    )
    val normalized = ((degrees % 360) + 360) % 360
    val index = ((normalized + 11.25) / 22.5).toInt() % 16
    return directions[index]
}

fun uvCategory(index: Double): String = when {
    index < 3 -> "Low"
    index < 6 -> "Moderate"
    index < 8 -> "High"
    index < 11 -> "Very high"
    else -> "Extreme"
}

fun uvAdvice(index: Double): String = when {
    index < 3 -> "No protection needed"
    index < 6 -> "Sunscreen recommended"
    index < 8 -> "Seek shade at midday"
    else -> "Limit sun exposure"
}

fun humidityDescription(humidity: Int): String = when {
    humidity < 30 -> "Dry air"
    humidity < 55 -> "Comfortable"
    humidity < 75 -> "Humid"
    else -> "Very humid"
}

fun pressureDescription(hpa: Double): String = when {
    hpa < 995 -> "Low pressure"
    hpa < 1005 -> "Falling"
    hpa < 1015 -> "Steady"
    hpa < 1025 -> "Rising"
    else -> "High pressure"
}

fun visibilityDescription(meters: Double): String = when {
    meters >= 20_000 -> "Perfect clarity"
    meters >= 10_000 -> "Excellent"
    meters >= 4_000 -> "Moderate"
    meters >= 1_000 -> "Poor"
    else -> "Very poor"
}
