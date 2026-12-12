package com.aether.weather.data

import com.aether.weather.data.remote.ForecastResponse
import com.aether.weather.domain.model.GeoLocation
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File
import java.util.Locale

@Serializable
data class CachedForecast(
    val fetchedAt: Long,
    val forecast: ForecastResponse
)

/**
 * Small, dependency-free forecast cache. One file per coordinate keeps switching between
 * saved cities instant and makes the last forecast available offline.
 */
class WeatherCache(
    private val directory: File,
    private val json: Json
) {
    fun read(location: GeoLocation): CachedForecast? {
        val file = fileFor(location)
        if (!file.exists()) return null
        return runCatching {
            json.decodeFromString<CachedForecast>(file.readText())
        }.getOrNull()
    }

    fun write(location: GeoLocation, value: CachedForecast) {
        runCatching {
            directory.mkdirs()
            val file = fileFor(location)
            val temp = File(directory, "${file.name}.tmp")
            temp.writeText(json.encodeToString(CachedForecast.serializer(), value))
            if (!temp.renameTo(file)) {
                file.writeText(temp.readText())
                temp.delete()
            }
        }
    }

    fun clear() {
        directory.listFiles()?.forEach { it.delete() }
    }

    fun sizeBytes(): Long = directory.listFiles()?.sumOf { it.length() } ?: 0L

    private fun fileFor(location: GeoLocation): File {
        val lat = String.format(Locale.US, "%.3f", location.latitude).replace('-', 'm').replace('.', '_')
        val lon = String.format(Locale.US, "%.3f", location.longitude).replace('-', 'm').replace('.', '_')
        return File(directory, "forecast_${lat}_$lon.json")
    }
}
