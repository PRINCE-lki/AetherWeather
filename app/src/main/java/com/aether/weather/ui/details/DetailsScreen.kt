package com.aether.weather.ui.details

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.aether.weather.domain.model.WeatherSnapshot
import com.aether.weather.domain.model.formatTemperature
import com.aether.weather.domain.model.formatWind
import com.aether.weather.domain.model.uvAdvice
import com.aether.weather.domain.model.uvCategory
import com.aether.weather.domain.model.windCompassPoint
import com.aether.weather.ui.components.AnimatedWeatherIcon
import com.aether.weather.ui.components.GlassCard
import com.aether.weather.ui.components.HumidityChart
import com.aether.weather.ui.components.IconCircleButton
import com.aether.weather.ui.components.InfoRow
import com.aether.weather.ui.components.MetricLabelRow
import com.aether.weather.ui.components.PrecipitationBars
import com.aether.weather.ui.components.PressureSparkline
import com.aether.weather.ui.components.SkeletonBox
import com.aether.weather.ui.components.SunPathCard
import com.aether.weather.ui.components.TemperatureChart
import com.aether.weather.ui.components.UvGauge
import com.aether.weather.ui.components.WindCompass
import com.aether.weather.ui.components.rememberShimmer
import com.aether.weather.ui.home.WeatherUiState
import com.aether.weather.ui.theme.AetherShape
import com.aether.weather.ui.theme.LocalAetherPalette
import com.aether.weather.ui.theme.LocalUnits
import com.aether.weather.util.clockTime
import com.aether.weather.util.formatMm
import com.aether.weather.util.formatPercent
import com.aether.weather.util.formatPressure
import com.aether.weather.util.formatVisibility
import com.aether.weather.util.updatedLabel

@Composable
fun DetailsScreen(
    state: WeatherUiState,
    onOpenSettings: () -> Unit,
    onRefresh: () -> Unit
) {
    val snapshot = state.snapshot
    val shimmer = rememberShimmer()
    when {
        snapshot == null && state.isLoading -> DetailsSkeleton(shimmer)
        snapshot == null -> DetailsEmpty(
            message = state.error ?: "The details are still forming.",
            onRetry = onRefresh
        )
        else -> DetailsContent(
            snapshot = snapshot,
            onOpenSettings = onOpenSettings
        )
    }
}

@Composable
private fun DetailsContent(
    snapshot: WeatherSnapshot,
    onOpenSettings: () -> Unit
) {
    val palette = LocalAetherPalette.current
    val units = LocalUnits.current
    val hours = snapshot.nextHours(24)
    val current = snapshot.current
    val nearest = hours.firstOrNull()
    val today = snapshot.today

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "header") {
            Column(modifier = Modifier.statusBarsPadding().padding(top = 12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "DETAILS",
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.accent
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Inside the atmosphere",
                            style = MaterialTheme.typography.headlineLarge,
                            color = palette.onBackground
                        )
                    }
                    IconCircleButton(
                        icon = Icons.Rounded.Settings,
                        contentDescription = "Open settings",
                        onClick = onOpenSettings,
                        size = 40.dp
                    )
                }
                Spacer(Modifier.height(7.dp))
                Text(
                    text = "${snapshot.location.name}  ·  ${updatedLabel(snapshot.fetchedAt)}  ·  ${snapshot.timezone}",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.onBackgroundMuted
                )
            }
        }

        item(key = "current") {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AnimatedWeatherIcon(
                        sky = snapshot.condition.sky,
                        isDay = current.isDay,
                        modifier = Modifier.size(92.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = snapshot.condition.label,
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.onBackgroundMuted
                        )
                        Row(verticalAlignment = Alignment.Top) {
                            Text(
                                text = current.temperatureC.formatTemperature(units.temp),
                                style = MaterialTheme.typography.displaySmall,
                                color = palette.onBackground
                            )
                        }
                        Text(
                            text = "Feels like ${current.feelsLikeC.formatTemperature(units.temp)}  ·  " +
                                "${snapshot.highC.formatTemperature(units.temp)} / ${snapshot.lowC.formatTemperature(units.temp)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.onBackgroundMuted
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "HUMIDITY",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.onBackgroundMuted
                        )
                        Text(
                            text = "${current.humidity}%",
                            style = MaterialTheme.typography.titleLarge,
                            color = palette.onBackground
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "CLOUDS",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.onBackgroundMuted
                        )
                        Text(
                            text = "${current.cloudCover}%",
                            style = MaterialTheme.typography.titleLarge,
                            color = palette.onBackground
                        )
                    }
                }
            }
        }

        item(key = "tempChart") {
            ChartCard(
                overline = "TEMPERATURE",
                title = "The next 24 hours",
                trailing = if (hours.isNotEmpty()) {
                    "${hours.minOf { it.temperatureC }.formatTemperature(units.temp)} – " +
                        "${hours.maxOf { it.temperatureC }.formatTemperature(units.temp)}"
                } else null
            ) {
                TemperatureChart(hours = hours)
            }
        }

        item(key = "humidityChart") {
            ChartCard(
                overline = "HUMIDITY",
                title = "Moisture in the air",
                trailing = "${current.humidity}% now"
            ) {
                HumidityChart(hours = hours)
                Spacer(Modifier.height(4.dp))
                MetricLabelRow(
                    first = "Now",
                    mid = "6 h",
                    last = "24 h"
                )
            }
        }

        item(key = "wind") {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                SectionTitle(overline = "WIND", title = "Direction and strength")
                Spacer(Modifier.height(6.dp))
                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    WindCompass(
                        direction = current.windDirection,
                        compassPoint = windCompassPoint(current.windDirection),
                        speedText = current.windSpeedKmh.formatWind(units.wind),
                        gustText = current.windGustKmh.formatWind(units.wind)
                    )
                }
                Spacer(Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth()) {
                    WindStat("SPEED", current.windSpeedKmh.formatWind(units.wind), Modifier.weight(1f))
                    WindStat("GUSTS", current.windGustKmh.formatWind(units.wind), Modifier.weight(1f))
                    WindStat("DIRECTION", "${current.windDirection}° ${windCompassPoint(current.windDirection)}", Modifier.weight(1f))
                }
            }
        }

        item(key = "uv") {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                SectionTitle(overline = "UV INDEX", title = uvCategory(current.uvIndex))
                UvGauge(uv = current.uvIndex)
                Text(
                    text = uvAdvice(current.uvIndex) + if (today != null) {
                        "  ·  peaks at ${"%.1f".format(today.uvMax)} today"
                    } else "",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.onBackgroundMuted,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        item(key = "sun") {
            SunPathCard(snapshot = snapshot)
        }

        item(key = "pressure") {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                SectionTitle(
                    overline = "PRESSURE",
                    title = current.pressureHpa.formatPressure(),
                    trailing = "Sea level"
                )
                Spacer(Modifier.height(4.dp))
                PressureSparkline(hours = hours)
                MetricLabelRow(first = "Now", mid = "12 h", last = "24 h")
                Spacer(Modifier.height(8.dp))
                InfoRow(
                    icon = Icons.Rounded.Speed,
                    label = "Surface pressure",
                    value = "%.0f hPa".format(current.pressureHpa)
                )
            }
        }

        item(key = "precip") {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                SectionTitle(
                    overline = "PRECIPITATION",
                    title = current.precipitationMm.formatMm(),
                    trailing = if (nearest != null) "${nearest.precipitationProbability}% this hour" else null
                )
                Spacer(Modifier.height(10.dp))
                PrecipitationBars(hours = hours)
                Spacer(Modifier.height(10.dp))
                InfoRow(
                    icon = Icons.Rounded.WaterDrop,
                    label = "Chance today",
                    value = today?.precipitationProbability?.formatPercent() ?: "—"
                )
                Spacer(Modifier.height(7.dp))
                InfoRow(
                    icon = Icons.Rounded.WaterDrop,
                    label = "Expected total",
                    value = today?.precipitationSumMm?.formatMm() ?: "—"
                )
            }
        }

        item(key = "visibility") {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                SectionTitle(overline = "ATMOSPHERE", title = "Visibility and cloud")
                Spacer(Modifier.height(8.dp))
                InfoRow(
                    icon = Icons.Rounded.Visibility,
                    label = "Visibility",
                    value = nearest?.visibilityMeters?.formatVisibility() ?: "—"
                )
                Spacer(Modifier.height(8.dp))
                InfoRow(
                    icon = Icons.Rounded.Cloud,
                    label = "Cloud cover",
                    value = "${current.cloudCover}%"
                )
                Spacer(Modifier.height(8.dp))
                InfoRow(
                    icon = Icons.Rounded.Air,
                    label = "Wind gusts",
                    value = current.windGustKmh.formatWind(units.wind)
                )
                Spacer(Modifier.height(8.dp))
                InfoRow(
                    icon = Icons.Rounded.WbSunny,
                    label = "Daylight",
                    value = today?.sunrise?.clockTime()?.let { rise ->
                        val set = today.sunset?.clockTime() ?: "—"
                        "$rise – $set"
                    } ?: "—"
                )
            }
        }

        item(key = "footer") {
            Text(
                text = "Readings are point forecasts for ${snapshot.location.coordinateLabel}.",
                style = MaterialTheme.typography.labelSmall,
                color = palette.onBackgroundMuted.copy(alpha = 0.7f),
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(top = 6.dp, bottom = 6.dp)
            )
        }
    }
}

@Composable
private fun ChartCard(
    overline: String,
    title: String,
    trailing: String? = null,
    content: @Composable () -> Unit
) {
    val palette = LocalAetherPalette.current
    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = overline,
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.accent
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    color = palette.onBackground
                )
            }
            if (trailing != null) {
                Text(
                    text = trailing,
                    style = MaterialTheme.typography.labelLarge,
                    color = palette.onBackgroundMuted
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        content()
    }
}

@Composable
private fun SectionTitle(
    overline: String,
    title: String,
    trailing: String? = null
) {
    val palette = LocalAetherPalette.current
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = overline,
                style = MaterialTheme.typography.labelMedium,
                color = palette.accent
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = palette.onBackground
            )
        }
        if (trailing != null) {
            Text(
                text = trailing,
                style = MaterialTheme.typography.labelSmall,
                color = palette.onBackgroundMuted
            )
        }
    }
}

@Composable
private fun WindStat(label: String, value: String, modifier: Modifier = Modifier) {
    val palette = LocalAetherPalette.current
    Column(modifier = modifier) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = palette.onBackgroundMuted
        )
        Spacer(Modifier.height(3.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            color = palette.onBackground,
            maxLines = 1
        )
    }
}

@Composable
private fun DetailsSkeleton(shimmer: androidx.compose.runtime.State<Float>) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(horizontal = 18.dp, vertical = 18.dp)
    ) {
        SkeletonBox(shimmer, Modifier.width(90.dp).height(12.dp))
        Spacer(Modifier.height(10.dp))
        SkeletonBox(shimmer, Modifier.width(250.dp).height(34.dp))
        Spacer(Modifier.height(24.dp))
        SkeletonBox(shimmer, Modifier.fillMaxWidth().height(150.dp), AetherShape.card)
        Spacer(Modifier.height(14.dp))
        SkeletonBox(shimmer, Modifier.fillMaxWidth().height(260.dp), AetherShape.card)
        Spacer(Modifier.height(14.dp))
        SkeletonBox(shimmer, Modifier.fillMaxWidth().height(180.dp), AetherShape.card)
    }
}

@Composable
private fun DetailsEmpty(message: String, onRetry: () -> Unit) {
    val palette = LocalAetherPalette.current
    Column(
        modifier = Modifier.fillMaxSize().statusBarsPadding().padding(28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        AnimatedWeatherIcon(
            sky = com.aether.weather.domain.model.Sky.CLOUDY,
            isDay = true,
            modifier = Modifier.size(130.dp)
        )
        Spacer(Modifier.height(18.dp))
        Text(
            text = "Details unavailable",
            style = MaterialTheme.typography.headlineMedium,
            color = palette.onBackground
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = palette.onBackgroundMuted,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(22.dp))
        Row(
            modifier = Modifier
                .padding(1.dp)
                .clickable(onClick = onRetry)
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Rounded.Refresh, contentDescription = null, tint = palette.accent, modifier = Modifier.size(17.dp))
            Spacer(Modifier.width(7.dp))
            Text("Try again", style = MaterialTheme.typography.labelLarge, color = palette.accent)
        }
    }
}
