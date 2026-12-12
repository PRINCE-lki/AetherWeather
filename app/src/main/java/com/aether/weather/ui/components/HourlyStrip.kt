package com.aether.weather.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.aether.weather.domain.model.WeatherSnapshot
import com.aether.weather.domain.model.conditionFor
import com.aether.weather.domain.model.formatTemperature
import com.aether.weather.ui.theme.LocalAetherPalette
import com.aether.weather.ui.theme.LocalUnits
import com.aether.weather.ui.theme.Manrope
import com.aether.weather.util.clockTime
import com.aether.weather.util.isDayAt

@Composable
fun HourlyForecastCard(
    snapshot: WeatherSnapshot,
    modifier: Modifier = Modifier
) {
    val palette = LocalAetherPalette.current
    val units = LocalUnits.current
    val hours = snapshot.nextHours(24)

    GlassCard(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(vertical = 16.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    text = "HOURLY FORECAST",
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.accent
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = "The next 24 hours",
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.onBackground
                )
            }
            Text(
                text = if (snapshot.current.precipitationMm > 0.0) "Now ${snapshot.current.precipitationMm.formatPrecipShort()}" else "Live",
                style = MaterialTheme.typography.labelLarge,
                color = palette.onBackgroundMuted
            )
        }
        Spacer(Modifier.height(14.dp))
        LazyRow(
            contentPadding = PaddingValues(horizontal = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            itemsIndexed(hours, key = { _, item -> item.time.toString() }) { index, hour ->
                val isDay = snapshot.isDayAt(hour.time)
                Column(
                    modifier = Modifier
                        .width(62.dp)
                        .padding(vertical = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = if (index == 0) "Now" else hour.time.clockTime(),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (index == 0) palette.accent else palette.onBackgroundMuted,
                        fontWeight = if (index == 0) FontWeight.Bold else FontWeight.Medium
                    )
                    Spacer(Modifier.height(8.dp))
                    AnimatedWeatherIcon(
                        sky = conditionFor(hour.weatherCode).sky,
                        isDay = isDay,
                        animated = false,
                        modifier = Modifier.size(32.dp)
                    )
                    Spacer(Modifier.height(7.dp))
                    Text(
                        text = hour.temperatureC.formatTemperature(units.temp),
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.onBackground
                    )
                    Spacer(Modifier.height(4.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.height(14.dp)
                    ) {
                        if (hour.precipitationProbability >= 10) {
                            Icon(
                                imageVector = Icons.Rounded.WaterDrop,
                                contentDescription = "Chance of precipitation",
                                tint = palette.accent.copy(alpha = 0.85f),
                                modifier = Modifier.size(9.dp)
                            )
                            Spacer(Modifier.width(2.dp))
                            Text(
                                text = "${hour.precipitationProbability}%",
                                fontFamily = Manrope,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = MaterialTheme.typography.labelSmall.fontSize,
                                color = palette.accent.copy(alpha = 0.9f)
                            )
                        }
                    }
                }
                if (index != hours.lastIndex) {
                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .height(68.dp)
                            .padding(top = 16.dp, bottom = 8.dp)
                            .then(
                                Modifier.background(palette.glassBorder.copy(alpha = 0.35f))
                            )
                    )
                }
            }
        }
    }
}

private fun Double.formatPrecipShort(): String = if (this < 0.1) "<0.1 mm" else "%.1f mm".format(this)
