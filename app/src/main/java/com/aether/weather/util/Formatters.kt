package com.aether.weather.util

import com.aether.weather.domain.model.DailyForecast
import com.aether.weather.domain.model.WeatherSnapshot
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

private val timeFormatter = DateTimeFormatter.ofPattern("HH:mm", Locale.getDefault())
private val weekdayFormatter = DateTimeFormatter.ofPattern("EEE", Locale.getDefault())
private val dayMonthFormatter = DateTimeFormatter.ofPattern("d MMM", Locale.getDefault())
private val fullDateFormatter = DateTimeFormatter.ofPattern("EEEE, d MMMM", Locale.getDefault())

fun LocalDateTime.clockTime(): String = format(timeFormatter)

fun LocalDate.shortWeekday(): String = format(weekdayFormatter)

fun LocalDate.dayMonth(): String = format(dayMonthFormatter)

fun LocalDate.fullDate(): String = format(fullDateFormatter)

fun dayLabel(date: LocalDate, today: LocalDate = LocalDate.now()): String = when (date) {
    today -> "Today"
    today.plusDays(1) -> "Tomorrow"
    else -> date.shortWeekday()
}

fun updatedLabel(fetchedAt: Long, prefix: String = "Updated"): String {
    val minutes = ((System.currentTimeMillis() - fetchedAt).coerceAtLeast(0L) / 60_000L).toInt()
    return when {
        minutes < 1 -> "$prefix just now"
        minutes < 60 -> "$prefix ${minutes}m ago"
        minutes < 24 * 60 -> "$prefix ${minutes / 60}h ago"
        else -> "$prefix ${minutes / (24 * 60)}d ago"
    }
}

fun Double.formatMm(): String = when {
    this <= 0.0 -> "0 mm"
    this < 0.1 -> "<0.1 mm"
    this < 10 -> "%.1f mm".format(this)
    else -> "%.0f mm".format(this)
}

fun Double.formatVisibility(): String = when {
    this >= 10_000 -> "%.0f km".format(this / 1000)
    this >= 1_000 -> "%.1f km".format(this / 1000)
    else -> "%.0f m".format(this)
}

fun Double.formatPressure(): String = "%.0f hPa".format(this)

fun Double.formatPercent(): String = "${roundToInt()}%"

fun Int.formatPercent(): String = "$this%"

fun DailyForecast.friendlyDate(): String = "${date.dayMonth()} · ${date.shortWeekday()}"

/** Position of the sun between sunrise and sunset, clamped to 0..1. */
fun WeatherSnapshot.sunProgress(): Float {
    val today = today ?: return 0.5f
    val rise = today.sunrise ?: return 0.5f
    val set = today.sunset ?: return 0.5f
    val now = LocalDateTime.now(zone)
    if (set <= rise) return 0.5f
    val total = java.time.Duration.between(rise, set).seconds.toDouble()
    val elapsed = java.time.Duration.between(rise, now).seconds.toDouble()
    return (elapsed / total).coerceIn(0.0, 1.0).toFloat()
}

fun WeatherSnapshot.isDaytime(): Boolean = current.isDay

fun WeatherSnapshot.isDayAt(time: LocalDateTime): Boolean {
    if (hourly.isEmpty()) return current.isDay
    val day = daily.firstOrNull { it.date == time.toLocalDate() }
    if (day?.sunrise == null || day.sunset == null) return current.isDay
    return !time.isBefore(day.sunrise) && time.isBefore(day.sunset)
}
