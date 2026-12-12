package com.aether.weather.data

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Address
import android.location.Geocoder
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import android.os.Looper
import androidx.core.content.ContextCompat
import com.aether.weather.domain.model.GeoLocation
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale
import java.util.TimeZone
import kotlin.coroutines.resume

/**
 * Lightweight native location helper. Uses the platform LocationManager so the app does not depend on
 * Google Play Services, and falls back to the last known fix when a fresh one is unavailable.
 */
class LocationProvider(private val context: Context) {

    private val manager: LocationManager? =
        context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager

    fun hasPermission(): Boolean {
        val coarse = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val fine = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        return coarse || fine
    }

    fun isLocationEnabled(): Boolean {
        val lm = manager ?: return false
        return runCatching {
            lm.isProviderEnabled(LocationManager.GPS_PROVIDER) ||
                lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER)
        }.getOrDefault(false)
    }

    suspend fun currentLocation(): GeoLocation? {
        if (!hasPermission()) return null
        val lm = manager ?: return null

        val lastKnown = lastKnownLocation(lm)
        if (lastKnown != null && System.currentTimeMillis() - lastKnown.time < RECENT_FIX_MS) {
            return reverseGeocode(lastKnown)
        }

        val fresh = withTimeoutOrNull(14_000L) { awaitFix(lm) }
        val best = fresh ?: lastKnown
        return best?.let { reverseGeocode(it) }
    }

    private fun enabledProviders(lm: LocationManager): List<String> {
        return listOf(LocationManager.NETWORK_PROVIDER, LocationManager.GPS_PROVIDER)
            .filter { provider ->
                runCatching { lm.isProviderEnabled(provider) }.getOrDefault(false)
            }
    }

    @SuppressLint("MissingPermission")
    private fun lastKnownLocation(lm: LocationManager): Location? {
        if (!hasPermission()) return null
        return enabledProviders(lm)
            .mapNotNull { provider ->
                runCatching { lm.getLastKnownLocation(provider) }.getOrNull()
            }
            .maxByOrNull { it.time }
    }

    @SuppressLint("MissingPermission")
    private suspend fun awaitFix(lm: LocationManager): Location? {
        if (!hasPermission()) return null
        val providers = enabledProviders(lm)
        if (providers.isEmpty()) return null

        return suspendCancellableCoroutine { continuation ->
            var delivered = false

            val listener = object : LocationListener {
                override fun onLocationChanged(location: Location) {
                    if (delivered) return
                    delivered = true
                    runCatching { lm.removeUpdates(this) }
                    if (continuation.isActive) continuation.resume(location)
                }

                override fun onProviderDisabled(provider: String) = Unit

                override fun onProviderEnabled(provider: String) = Unit

                @Deprecated("Deprecated in Android")
                override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) = Unit
            }

            try {
                providers.forEach { provider ->
                    lm.requestLocationUpdates(
                        provider,
                        0L,
                        0f,
                        listener,
                        Looper.getMainLooper()
                    )
                }
            } catch (_: SecurityException) {
                if (continuation.isActive) continuation.resume(null)
                return@suspendCancellableCoroutine
            } catch (_: IllegalArgumentException) {
                if (continuation.isActive) continuation.resume(null)
                return@suspendCancellableCoroutine
            }

            continuation.invokeOnCancellation {
                runCatching { lm.removeUpdates(listener) }
            }
        }
    }

    @Suppress("DEPRECATION")
    private suspend fun reverseGeocode(location: Location): GeoLocation = withContext(Dispatchers.IO) {
        val fallback = GeoLocation(
            name = "My location",
            latitude = location.latitude,
            longitude = location.longitude,
            timezone = TimeZone.getDefault().id,
            isCurrentLocation = true
        )

        if (!Geocoder.isPresent()) return@withContext fallback

        val address: Address? = runCatching {
            Geocoder(context, Locale.getDefault())
                .getFromLocation(location.latitude, location.longitude, 1)
                ?.firstOrNull()
        }.getOrNull()

        if (address == null) {
            fallback
        } else {
            val placeName = sequenceOf(
                address.locality,
                address.subAdminArea,
                address.adminArea,
                address.featureName
            ).firstOrNull { !it.isNullOrBlank() } ?: "My location"

            GeoLocation(
                name = placeName,
                admin1 = address.subAdminArea?.takeIf { it != placeName } ?: address.adminArea,
                country = address.countryName,
                countryCode = address.countryCode,
                latitude = location.latitude,
                longitude = location.longitude,
                timezone = TimeZone.getDefault().id,
                isCurrentLocation = true
            )
        }
    }

    private companion object {
        const val RECENT_FIX_MS = 30 * 60 * 1000L
    }
}
