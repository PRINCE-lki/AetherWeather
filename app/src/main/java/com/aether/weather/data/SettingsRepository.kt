package com.aether.weather.data

import android.content.Context
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.aether.weather.domain.model.AppSettings
import com.aether.weather.domain.model.GeoLocation
import com.aether.weather.domain.model.TempUnit
import com.aether.weather.domain.model.ThemeMode
import com.aether.weather.domain.model.WindUnit
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import java.io.IOException

private val Context.aetherDataStore by preferencesDataStore(name = "aether_settings")

class SettingsRepository(private val context: Context) {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        explicitNulls = false
    }

    val settings: Flow<AppSettings> = context.aetherDataStore.data
        .catch { error ->
            if (error is IOException) emit(emptyPreferences()) else throw error
        }
        .map { preferences -> preferences.toSettings() }

    suspend fun setTempUnit(unit: TempUnit) = edit { it[Keys.TEMP_UNIT] = unit.name }

    suspend fun setWindUnit(unit: WindUnit) = edit { it[Keys.WIND_UNIT] = unit.name }

    suspend fun setThemeMode(mode: ThemeMode) = edit { it[Keys.THEME_MODE] = mode.name }

    suspend fun setReduceMotion(enabled: Boolean) = edit { it[Keys.REDUCE_MOTION] = enabled }

    suspend fun setNotificationsEnabled(enabled: Boolean) = edit { it[Keys.NOTIFICATIONS] = enabled }

    suspend fun setSelectedLocation(location: GeoLocation?) = edit {
        if (location == null) {
            it.remove(Keys.SELECTED_LOCATION)
        } else {
            it[Keys.SELECTED_LOCATION] = json.encodeToString(GeoLocation.serializer(), location)
        }
    }

    suspend fun clearSelectedLocation() = setSelectedLocation(null)

    suspend fun toggleFavorite(location: GeoLocation) {
        val current = settings.first()
        val existing = current.favorites.firstOrNull { it.matches(location) }
        val updated = if (existing != null) {
            current.favorites.filterNot { it.matches(location) }
        } else {
            current.favorites + location.copy(isCurrentLocation = false)
        }
        edit { it[Keys.FAVORITES] = json.encodeToString(ListSerializer(GeoLocation.serializer()), updated) }
    }

    suspend fun removeFavorite(location: GeoLocation) {
        val current = settings.first()
        val updated = current.favorites.filterNot { it.matches(location) }
        edit { it[Keys.FAVORITES] = json.encodeToString(ListSerializer(GeoLocation.serializer()), updated) }
    }

    private suspend fun edit(block: (MutablePreferences) -> Unit) {
        context.aetherDataStore.edit { preferences -> block(preferences) }
    }

    private fun Preferences.toSettings(): AppSettings {
        val selected = this[Keys.SELECTED_LOCATION]?.let(::decodeLocation)
        val favorites = this[Keys.FAVORITES]?.let(::decodeFavorites).orEmpty()
        return AppSettings(
            tempUnit = enumOr(this[Keys.TEMP_UNIT], TempUnit.CELSIUS),
            windUnit = enumOr(this[Keys.WIND_UNIT], WindUnit.KMH),
            themeMode = enumOr(this[Keys.THEME_MODE], ThemeMode.SYSTEM),
            reduceMotion = this[Keys.REDUCE_MOTION] ?: false,
            notificationsEnabled = this[Keys.NOTIFICATIONS] ?: false,
            selectedLocation = selected,
            favorites = favorites
        )
    }

    private fun decodeLocation(raw: String): GeoLocation? =
        runCatching { json.decodeFromString(GeoLocation.serializer(), raw) }.getOrNull()

    private fun decodeFavorites(raw: String): List<GeoLocation> =
        runCatching {
            json.decodeFromString(ListSerializer(GeoLocation.serializer()), raw)
        }.getOrDefault(emptyList())

    private inline fun <reified T : Enum<T>> enumOr(raw: String?, fallback: T): T {
        if (raw == null) return fallback
        return runCatching { enumValueOf<T>(raw) }.getOrDefault(fallback)
    }

    private object Keys {
        val TEMP_UNIT = stringPreferencesKey("temp_unit")
        val WIND_UNIT = stringPreferencesKey("wind_unit")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val REDUCE_MOTION = booleanPreferencesKey("reduce_motion")
        val NOTIFICATIONS = booleanPreferencesKey("notifications")
        val SELECTED_LOCATION = stringPreferencesKey("selected_location")
        val FAVORITES = stringPreferencesKey("favorites")
    }
}
