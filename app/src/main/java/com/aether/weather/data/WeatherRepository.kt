package com.aether.weather.data

import com.aether.weather.data.remote.OpenMeteoService
import com.aether.weather.data.remote.toLocation
import com.aether.weather.data.remote.toSnapshot
import com.aether.weather.domain.model.GeoLocation
import com.aether.weather.domain.model.WeatherSnapshot
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import retrofit2.HttpException
import java.io.File
import java.io.IOException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

class WeatherDataException(
    override val message: String,
    cause: Throwable? = null
) : IOException(message, cause)

class WeatherRepository(
    cacheDir: File,
    private val service: OpenMeteoService,
    private val json: Json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
        explicitNulls = false
    }
) {
    private val cache = WeatherCache(File(cacheDir, "aether_forecasts"), json)

    /**
     * Returns the freshest available forecast. A recently fetched response is served locally to avoid
     * needless API calls; if the network fails, the previous forecast is returned with [WeatherSnapshot.fromCache].
     */
    suspend fun load(location: GeoLocation, force: Boolean = false): WeatherSnapshot {
        val cached = withContext(Dispatchers.IO) { cache.read(location) }
        val now = System.currentTimeMillis()

        if (!force && cached != null && now - cached.fetchedAt < FRESH_WINDOW_MS) {
            return cached.forecast.toSnapshot(location, cached.fetchedAt, fromCache = false)
        }

        return try {
            val response = service.forecast(
                latitude = location.latitude,
                longitude = location.longitude,
                current = OpenMeteoService.CURRENT_VARIABLES,
                hourly = OpenMeteoService.HOURLY_VARIABLES,
                daily = OpenMeteoService.DAILY_VARIABLES
            )
            val fetchedAt = System.currentTimeMillis()
            withContext(Dispatchers.IO) {
                cache.write(location, CachedForecast(fetchedAt, response))
            }
            response.toSnapshot(location, fetchedAt, fromCache = false)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            if (cached != null) {
                cached.forecast.toSnapshot(location, cached.fetchedAt, fromCache = true)
            } else {
                throw WeatherDataException(friendlyMessage(error), error)
            }
        }
    }

    suspend fun searchLocations(query: String): List<GeoLocation> {
        val trimmed = query.trim()
        if (trimmed.length < 2) return emptyList()
        return try {
            service.searchLocations(
                url = OpenMeteoService.GEOCODING_URL,
                name = trimmed
            ).results.orEmpty().mapNotNull { it.toLocation() }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            throw WeatherDataException(
                when {
                    error is UnknownHostException || error is ConnectException -> "No connection. Check your network and try again."
                    error is HttpException && error.code() == 429 -> "Too many searches for now. Please try again in a moment."
                    else -> "City search is unavailable right now."
                },
                error
            )
        }
    }

    suspend fun clearCache() = withContext(Dispatchers.IO) { cache.clear() }

    suspend fun cacheSizeBytes(): Long = withContext(Dispatchers.IO) { cache.sizeBytes() }

    private fun friendlyMessage(error: Throwable): String = when (error) {
        is UnknownHostException, is ConnectException ->
            "You're offline. Connect to the internet to fetch the forecast."
        is SocketTimeoutException ->
            "The atmosphere is taking too long to answer. Try again."
        is HttpException ->
            if (error.code() == 429) "Open-Meteo is busy. Please try again shortly."
            else "The weather service returned an error (${error.code()})."
        else -> "The forecast couldn't be loaded. Try again."
    }

    companion object {
        private const val FRESH_WINDOW_MS = 10 * 60 * 1000L
    }
}
