package com.aether.weather.ui.forecast

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.aether.weather.domain.model.DailyForecast
import com.aether.weather.domain.model.WeatherSnapshot
import com.aether.weather.domain.model.conditionFor
import com.aether.weather.domain.model.formatTemperature
import com.aether.weather.domain.model.formatWind
import com.aether.weather.domain.model.uvCategory
import com.aether.weather.domain.model.windCompassPoint
import com.aether.weather.ui.components.AnimatedWeatherIcon
import com.aether.weather.ui.components.AetherDivider
import com.aether.weather.ui.components.GlassCard
import com.aether.weather.ui.components.IconCircleButton
import com.aether.weather.ui.components.InfoRow
import com.aether.weather.ui.components.RangeBar
import com.aether.weather.ui.components.SkeletonBox
import com.aether.weather.ui.components.rememberShimmer
import com.aether.weather.ui.home.WeatherUiState
import com.aether.weather.ui.theme.AetherShape
import com.aether.weather.ui.theme.LocalAetherPalette
import com.aether.weather.ui.theme.LocalUnits
import com.aether.weather.util.clockTime
import com.aether.weather.util.dayLabel
import com.aether.weather.util.formatMm
import com.aether.weather.util.updatedLabel
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ForecastScreen(
    state: WeatherUiState,
    onOpenSettings: () -> Unit,
    onRefresh: () -> Unit
) {
    val snapshot = state.snapshot
    val shimmer = rememberShimmer()

    when {
        snapshot == null && state.isLoading -> ForecastSkeleton(shimmer)
        snapshot == null -> ForecastEmpty(
            message = state.error ?: "The week ahead is still out of reach.",
            onRetry = onRefresh
        )
        else -> PullToRefreshBox(
            isRefreshing = state.isRefreshing,
            onRefresh = onRefresh,
            modifier = Modifier.fillMaxSize()
        ) {
            ForecastContent(state = state, snapshot = snapshot, onOpenSettings = onOpenSettings)
        }
    }
}

@Composable
private fun ForecastContent(
    state: WeatherUiState,
    snapshot: WeatherSnapshot,
    onOpenSettings: () -> Unit
) {
    val palette = LocalAetherPalette.current
    val units = LocalUnits.current
    val days = snapshot.daily
    if (days.isEmpty()) return
    val today = LocalDate.now(snapshot.zone)
    val weekMin = days.minOf { it.minC }
    val weekMax = days.maxOf { it.maxC }
    var expanded by rememberSaveable {
        mutableStateOf(days.firstOrNull()?.date?.toString())
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, bottom = 18.dp),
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
                            text = "SEVEN DAYS",
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.accent
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "The week ahead",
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
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = snapshot.location.name,
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.onBackground,
                    )
                    Text(
                        text = "  ·  ${updatedLabel(snapshot.fetchedAt)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.onBackgroundMuted
                    )
                }
            }
        }

        item(key = "summary") {
            WeekSummary(
                days = days,
                weekMin = weekMin,
                weekMax = weekMax
            )
        }

        itemsIndexed(days, key = { _, day -> day.date.toString() }) { index, day ->
            ForecastDayCard(
                day = day,
                weekMin = weekMin,
                weekMax = weekMax,
                today = today,
                isToday = index == 0,
                expanded = expanded == day.date.toString(),
                onToggle = {
                    expanded = if (expanded == day.date.toString()) null else day.date.toString()
                }
            )
        }

        item(key = "footer") {
            Text(
                text = "Forecast and geocoding by Open-Meteo · Times shown in ${snapshot.timezone}",
                style = MaterialTheme.typography.labelSmall,
                color = palette.onBackgroundMuted.copy(alpha = 0.75f),
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp, bottom = 8.dp)
            )
        }
    }
}

@Composable
private fun WeekSummary(
    days: List<DailyForecast>,
    weekMin: Double,
    weekMax: Double
) {
    val palette = LocalAetherPalette.current
    val units = LocalUnits.current
    val hottest = days.maxByOrNull { it.maxC }
    val wettest = days.maxByOrNull { it.precipitationSumMm }
    val wetDays = days.count { it.precipitationProbability >= 50 }
    val reveal = remember(days) { Animatable(0f) }
    LaunchedEffect(days) {
        reveal.snapTo(0f)
        reveal.animateTo(1f, tween(1_000))
    }

    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = "WEEK AT A GLANCE",
            style = MaterialTheme.typography.labelMedium,
            color = palette.accent
        )
        Spacer(Modifier.height(7.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                text = weekMin.formatTemperature(units.temp),
                style = MaterialTheme.typography.headlineMedium,
                color = palette.onBackgroundMuted
            )
            Text(
                text = "  →  ",
                style = MaterialTheme.typography.titleLarge,
                color = palette.onBackgroundMuted.copy(alpha = 0.6f)
            )
            Text(
                text = weekMax.formatTemperature(units.temp),
                style = MaterialTheme.typography.displaySmall,
                color = palette.onBackground
            )
            Spacer(Modifier.weight(1f))
            Text(
                text = if (wetDays == 0) "Mostly dry" else "$wetDays wet ${if (wetDays == 1) "day" else "days"}",
                style = MaterialTheme.typography.labelLarge,
                color = palette.accent
            )
        }
        Spacer(Modifier.height(18.dp))

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(96.dp)
        ) {
            val gap = 8f * density
            val count = days.size
            val barWidth = (size.width - gap * (count - 1)) / count
            val range = (weekMax - weekMin).coerceAtLeast(1.0)
            days.forEachIndexed { index, day ->
                val x = index * (barWidth + gap)
                val startFraction = ((day.minC - weekMin) / range).toFloat()
                val endFraction = ((day.maxC - weekMin) / range).toFloat()
                val animatedStart = startFraction * reveal.value
                val animatedEnd = endFraction * reveal.value
                val top = size.height * (1f - animatedEnd)
                val height = (size.height * (animatedEnd - animatedStart)).coerceAtLeast(10f * density)
                drawRoundRect(
                    color = palette.onBackground.copy(alpha = 0.06f),
                    size = Size(barWidth, size.height),
                    topLeft = Offset(x, 0f),
                    cornerRadius = CornerRadius(barWidth / 2f)
                )
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        listOf(palette.warm, palette.accent),
                        startY = top,
                        endY = top + height
                    ),
                    size = Size(barWidth, height),
                    topLeft = Offset(x, top),
                    cornerRadius = CornerRadius(barWidth / 2f)
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            days.forEachIndexed { index, day ->
                Text(
                    text = if (index == 0) "Today" else day.date.dayOfWeek.name.take(3).lowercase()
                        .replaceFirstChar { it.uppercase() },
                    style = MaterialTheme.typography.labelSmall,
                    color = if (index == 0) palette.accent else palette.onBackgroundMuted
                )
            }
        }

        Spacer(Modifier.height(16.dp))
        AetherDivider()
        Spacer(Modifier.height(12.dp))
        Row(modifier = Modifier.fillMaxWidth()) {
            SummaryStat(
                label = "Warmest",
                value = hottest?.let { "${it.date.dayOfWeek.name.take(3).lowercase().replaceFirstChar { c -> c.uppercase() }} ${it.maxC.formatTemperature(units.temp)}" } ?: "—",
                modifier = Modifier.weight(1f)
            )
            SummaryStat(
                label = "Wettest",
                value = wettest?.let { "${it.precipitationSumMm.formatMm()}" } ?: "—",
                modifier = Modifier.weight(1f)
            )
            SummaryStat(
                label = "Coolest",
                value = days.minByOrNull { it.minC }?.minC?.formatTemperature(units.temp) ?: "—",
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun SummaryStat(label: String, value: String, modifier: Modifier = Modifier) {
    val palette = LocalAetherPalette.current
    Column(modifier = modifier) {
        Text(
            text = label.uppercase(),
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
private fun ForecastDayCard(
    day: DailyForecast,
    weekMin: Double,
    weekMax: Double,
    today: LocalDate,
    isToday: Boolean,
    expanded: Boolean,
    onToggle: () -> Unit
) {
    val palette = LocalAetherPalette.current
    val units = LocalUnits.current
    val condition = conditionFor(day.weatherCode)
    val chevronRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "chevron"
    )

    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize(spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMediumLow)),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 15.dp),
        onClick = onToggle
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.width(74.dp)) {
                Text(
                    text = dayLabel(day.date, today),
                    style = MaterialTheme.typography.titleMedium,
                    color = if (isToday) palette.accent else palette.onBackground
                )
                Text(
                    text = day.date.format(java.time.format.DateTimeFormatter.ofPattern("d MMM")),
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.onBackgroundMuted
                )
            }
            AnimatedWeatherIcon(
                sky = condition.sky,
                isDay = true,
                animated = false,
                modifier = Modifier.size(38.dp)
            )
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = condition.label,
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.onBackground,
                    maxLines = 1
                )
                if (day.precipitationProbability >= 10) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.WaterDrop,
                            contentDescription = null,
                            tint = palette.accent,
                            modifier = Modifier.size(10.dp)
                        )
                        Spacer(Modifier.width(2.dp))
                        Text(
                            text = "${day.precipitationProbability}%",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.accent
                        )
                    }
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = day.maxC.formatTemperature(units.temp),
                    style = MaterialTheme.typography.titleLarge,
                    color = palette.onBackground
                )
                Text(
                    text = day.minC.formatTemperature(units.temp),
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.onBackgroundMuted
                )
            }
            Spacer(Modifier.width(8.dp))
            Icon(
                imageVector = Icons.Rounded.ExpandMore,
                contentDescription = if (expanded) "Collapse day" else "Expand day",
                tint = palette.onBackgroundMuted,
                modifier = Modifier
                    .size(20.dp)
                    .graphicsLayer { rotationZ = chevronRotation }
            )
        }

        Spacer(Modifier.height(12.dp))
        RangeBar(
            start = day.minC,
            end = day.maxC,
            weekMin = weekMin,
            weekMax = weekMax,
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
        )

        AnimatedVisibility(
            visible = expanded,
            enter = fadeIn(tween(220)) + expandVertically(tween(260)),
            exit = fadeOut(tween(160)) + shrinkVertically(tween(220))
        ) {
            Column {
                Spacer(Modifier.height(14.dp))
                AetherDivider()
                Spacer(Modifier.height(12.dp))
                InfoRow(
                    icon = Icons.Rounded.WbSunny,
                    label = "Feels like",
                    value = "${day.feelsMinC.formatTemperature(units.temp)} to ${day.feelsMaxC.formatTemperature(units.temp)}"
                )
                Spacer(Modifier.height(9.dp))
                InfoRow(
                    icon = Icons.Rounded.Air,
                    label = "Wind",
                    value = "${day.windMaxKmh.formatWind(units.wind)} ${windCompassPoint(day.windDirection)}"
                )
                Spacer(Modifier.height(9.dp))
                InfoRow(
                    icon = Icons.Rounded.WbSunny,
                    label = "UV index",
                    value = "${"%.1f".format(day.uvMax)} · ${uvCategory(day.uvMax)}"
                )
                Spacer(Modifier.height(9.dp))
                InfoRow(
                    icon = Icons.Rounded.WaterDrop,
                    label = "Precipitation",
                    value = "${day.precipitationSumMm.formatMm()} · ${day.precipitationProbability}% chance"
                )
                Spacer(Modifier.height(9.dp))
                InfoRow(
                    icon = Icons.Rounded.WbSunny,
                    label = "Sunrise",
                    value = day.sunrise?.clockTime() ?: "—"
                )
                Spacer(Modifier.height(9.dp))
                InfoRow(
                    icon = Icons.Rounded.NightsStay,
                    label = "Sunset",
                    value = day.sunset?.clockTime() ?: "—"
                )
            }
        }
    }
}

@Composable
private fun ForecastSkeleton(shimmer: androidx.compose.runtime.State<Float>) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(horizontal = 18.dp, vertical = 18.dp)
    ) {
        SkeletonBox(shimmer, Modifier.width(100.dp).height(12.dp))
        Spacer(Modifier.height(10.dp))
        SkeletonBox(shimmer, Modifier.width(210.dp).height(34.dp))
        Spacer(Modifier.height(30.dp))
        SkeletonBox(shimmer, Modifier.fillMaxWidth().height(250.dp), AetherShape.card)
        Spacer(Modifier.height(18.dp))
        repeat(3) {
            SkeletonBox(shimmer, Modifier.fillMaxWidth().height(88.dp), AetherShape.card)
            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
private fun ForecastEmpty(message: String, onRetry: () -> Unit) {
    val palette = LocalAetherPalette.current
    Column(
        modifier = Modifier.fillMaxSize().statusBarsPadding().padding(28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        AnimatedWeatherIcon(sky = com.aether.weather.domain.model.Sky.CLOUDY, isDay = true, modifier = Modifier.size(130.dp))
        Spacer(Modifier.height(18.dp))
        Text(
            text = "No week to show yet",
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
                .clip(CircleShape)
                .background(palette.accent)
                .clickable(onClick = onRetry)
                .padding(horizontal = 22.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Rounded.Refresh, contentDescription = null, tint = palette.gradientBottom, modifier = Modifier.size(17.dp))
            Spacer(Modifier.width(7.dp))
            Text("Try again", style = MaterialTheme.typography.labelLarge, color = palette.gradientBottom)
        }
    }
}
