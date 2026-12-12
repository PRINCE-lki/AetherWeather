package com.aether.weather.ui.settings

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.SettingsBrightness
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.aether.weather.BuildConfig
import com.aether.weather.domain.model.TempUnit
import com.aether.weather.domain.model.ThemeMode
import com.aether.weather.domain.model.WindUnit
import com.aether.weather.ui.components.AetherSegmented
import com.aether.weather.ui.components.AetherSectionLabel
import com.aether.weather.ui.components.GlassCard
import com.aether.weather.ui.components.GlassPill
import com.aether.weather.ui.components.SettingRow
import com.aether.weather.ui.components.SettingsCard
import com.aether.weather.ui.home.WeatherUiState
import com.aether.weather.ui.theme.LocalAetherPalette
import com.aether.weather.ui.theme.Manrope
import com.aether.weather.util.updatedLabel
import java.time.ZoneId

@Composable
fun SettingsScreen(
    state: WeatherUiState,
    onTempUnit: (TempUnit) -> Unit,
    onWindUnit: (WindUnit) -> Unit,
    onThemeMode: (ThemeMode) -> Unit,
    onReduceMotion: (Boolean) -> Unit,
    onNotificationsToggle: (Boolean) -> Unit,
    onUseLocation: () -> Unit,
    onOpenExplore: () -> Unit,
    onClearCache: () -> Unit
) {
    val palette = LocalAetherPalette.current
    val settings = state.settings
    val uriHandler = LocalUriHandler.current
    val location = settings.selectedLocation ?: state.snapshot?.location

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, bottom = 22.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item(key = "header") {
            Column(modifier = Modifier.statusBarsPadding().padding(top = 12.dp, bottom = 10.dp)) {
                Text(
                    text = "SETTINGS",
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.accent
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Make it yours",
                    style = MaterialTheme.typography.headlineLarge,
                    color = palette.onBackground
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "Aether adapts to your units, your light, and your way of reading the weather.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.onBackgroundMuted
                )
            }
        }

        item(key = "unitsLabel") { AetherSectionLabel("Units") }
        item(key = "units") {
            SettingsCard(title = "Measurement") {
                SettingRow(
                    title = "Temperature",
                    subtitle = "Applies across every screen",
                    icon = Icons.Rounded.Thermostat
                )
                Spacer(Modifier.height(8.dp))
                AetherSegmented(
                    options = listOf("Celsius  °C", "Fahrenheit  °F"),
                    selectedIndex = if (settings.tempUnit == TempUnit.CELSIUS) 0 else 1,
                    onSelect = { index ->
                        onTempUnit(if (index == 0) TempUnit.CELSIUS else TempUnit.FAHRENHEIT)
                    }
                )
                Spacer(Modifier.height(18.dp))
                SettingRow(
                    title = "Wind speed",
                    subtitle = "Pick the unit you read fastest",
                    icon = Icons.Rounded.Air
                )
                Spacer(Modifier.height(8.dp))
                AetherSegmented(
                    options = listOf("km/h", "m/s", "mph", "kn"),
                    selectedIndex = WindUnit.entries.indexOf(settings.windUnit),
                    onSelect = { index -> onWindUnit(WindUnit.entries[index]) }
                )
            }
        }

        item(key = "appearanceLabel") { AetherSectionLabel("Appearance") }
        item(key = "theme") {
            SettingsCard(title = "Theme") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    ThemeTile(
                        mode = ThemeMode.SYSTEM,
                        icon = Icons.Rounded.SettingsBrightness,
                        selected = settings.themeMode == ThemeMode.SYSTEM,
                        onClick = { onThemeMode(ThemeMode.SYSTEM) },
                        modifier = Modifier.weight(1f)
                    )
                    ThemeTile(
                        mode = ThemeMode.LIGHT,
                        icon = Icons.Rounded.LightMode,
                        selected = settings.themeMode == ThemeMode.LIGHT,
                        onClick = { onThemeMode(ThemeMode.LIGHT) },
                        modifier = Modifier.weight(1f)
                    )
                    ThemeTile(
                        mode = ThemeMode.DARK,
                        icon = Icons.Rounded.DarkMode,
                        selected = settings.themeMode == ThemeMode.DARK,
                        onClick = { onThemeMode(ThemeMode.DARK) },
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(Modifier.height(14.dp))
                SettingRow(
                    title = "Reduce motion",
                    subtitle = "Calmer transitions and still skies",
                    icon = Icons.Rounded.AutoAwesome,
                    trailing = {
                        Switch(
                            checked = settings.reduceMotion,
                            onCheckedChange = onReduceMotion,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = palette.gradientBottom,
                                checkedTrackColor = palette.accent
                            )
                        )
                    }
                )
            }
        }

        item(key = "locationLabel") { AetherSectionLabel("Location") }
        item(key = "location") {
            SettingsCard(title = "Your place") {
                SettingRow(
                    title = location?.name ?: "No location selected",
                    subtitle = location?.subtitle?.ifBlank { "Search for a city to begin" } ?: "Use your location or search a city",
                    icon = Icons.Rounded.LocationOn
                )
                if (!state.locationMessage.isNullOrBlank()) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = state.locationMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.warm
                    )
                }
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GlassPill(
                        onClick = onUseLocation,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 11.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.MyLocation,
                                contentDescription = null,
                                tint = palette.accent,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Use my location",
                                style = MaterialTheme.typography.labelLarge,
                                color = palette.onBackground
                            )
                        }
                    }
                    GlassPill(
                        onClick = onOpenExplore,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 11.dp)
                    ) {
                        Text(
                            text = "Find a city",
                            style = MaterialTheme.typography.labelLarge,
                            color = palette.onBackground
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "Local time: ${runCatching { ZoneId.of(location?.timezone ?: ZoneId.systemDefault().id) }.getOrDefault(ZoneId.systemDefault()).id}",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.onBackgroundMuted
                )
            }
        }

        item(key = "notificationsLabel") { AetherSectionLabel("Notifications") }
        item(key = "notifications") {
            SettingsCard(title = "Weather updates") {
                SettingRow(
                    title = "Quiet forecast updates",
                    subtitle = "A calm summary every six hours",
                    icon = Icons.Rounded.Notifications,
                    trailing = {
                        Switch(
                            checked = settings.notificationsEnabled,
                            onCheckedChange = onNotificationsToggle,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = palette.gradientBottom,
                                checkedTrackColor = palette.accent
                            )
                        )
                    }
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Updates use your selected location and only run when a network is available.",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.onBackgroundMuted
                )
            }
        }

        item(key = "dataLabel") { AetherSectionLabel("Data") }
        item(key = "data") {
            SettingsCard(title = "Storage") {
                SettingRow(
                    title = "Clear forecast cache",
                    subtitle = "Remove saved forecasts for offline use",
                    icon = Icons.Rounded.DeleteOutline,
                    onClick = onClearCache
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = (state.snapshot?.takeIf { it.fromCache })
                        ?.let { "Showing a saved forecast · ${updatedLabel(it.fetchedAt)}" }
                        ?: "Fresh forecasts are cached for 10 minutes and kept for offline reading.",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.onBackgroundMuted
                )
            }
        }

        item(key = "aboutLabel") { AetherSectionLabel("About") }
        item(key = "about") {
            SettingsCard(title = "Aether Weather") {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(
                                Brush.linearGradient(
                                    listOf(palette.accent, palette.accentSecondary)
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "A",
                            style = MaterialTheme.typography.headlineMedium,
                            color = Color(0xFF041421)
                        )
                    }
                    Spacer(Modifier.width(13.dp))
                    Column {
                        Text(
                            text = "Aether Weather",
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.onBackground
                        )
                        Text(
                            text = "Version ${BuildConfig.VERSION_NAME}",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.onBackgroundMuted
                        )
                    }
                }
                Spacer(Modifier.height(14.dp))
                AboutRow(
                    icon = Icons.Rounded.Language,
                    title = "Weather data by Open-Meteo",
                    subtitle = "Free, open weather API",
                    onClick = { uriHandler.openUri("https://open-meteo.com/") }
                )
                Spacer(Modifier.height(8.dp))
                AboutRow(
                    icon = Icons.Rounded.Palette,
                    title = "Typography: Manrope & Sora",
                    subtitle = "SIL Open Font License",
                    onClick = null
                )
                Spacer(Modifier.height(8.dp))
                AboutRow(
                    icon = Icons.Rounded.Info,
                    title = "Privacy",
                    subtitle = "Location is used on-device only",
                    onClick = null
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    text = "Designed and built as a native Android experience with Kotlin and Jetpack Compose. No trackers, no accounts, no advertising.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.onBackgroundMuted
                )
            }
        }

        item(key = "footer") {
            Text(
                text = "AETHER WEATHER · ATMOSPHERE, DISTILLED",
                style = MaterialTheme.typography.labelSmall,
                color = palette.onBackgroundMuted.copy(alpha = 0.6f),
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 18.dp, bottom = 8.dp)
            )
        }
    }
}

@Composable
private fun ThemeTile(
    mode: ThemeMode,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalAetherPalette.current
    val background by animateColorAsState(
        targetValue = if (selected) palette.accent.copy(alpha = 0.15f) else palette.onBackground.copy(alpha = 0.04f),
        label = "themeTile"
    )
    val border by animateColorAsState(
        targetValue = if (selected) palette.accent.copy(alpha = 0.65f) else palette.glassBorder.copy(alpha = 0.3f),
        label = "themeBorder"
    )
    Column(
        modifier = modifier
            .height(84.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(background)
            .border(1.dp, border, RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (selected) palette.accent else palette.onBackgroundMuted,
            modifier = Modifier.size(22.dp)
        )
        Spacer(Modifier.height(7.dp))
        Text(
            text = mode.label,
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) palette.onBackground else palette.onBackgroundMuted
        )
        Spacer(Modifier.height(4.dp))
        Box(
            modifier = Modifier
                .size(4.dp)
                .clip(CircleShape)
                .background(if (selected) palette.accent else Color.Transparent)
        )
    }
}

@Composable
private fun AboutRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: (() -> Unit)?
) {
    val palette = LocalAetherPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = palette.onBackgroundMuted,
            modifier = Modifier.size(17.dp)
        )
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                color = palette.onBackground
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = palette.onBackgroundMuted
            )
        }
        if (onClick != null) {
            Text(
                text = "Open",
                style = MaterialTheme.typography.labelSmall,
                color = palette.accent
            )
        }
    }
}
