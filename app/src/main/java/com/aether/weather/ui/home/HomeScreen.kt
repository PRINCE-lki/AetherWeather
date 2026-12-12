package com.aether.weather.ui.home

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Umbrella
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aether.weather.domain.model.DailyForecast
import com.aether.weather.domain.model.GeoLocation
import com.aether.weather.domain.model.PopularCities
import com.aether.weather.domain.model.Sky
import com.aether.weather.domain.model.WeatherSnapshot
import com.aether.weather.domain.model.formatTemperature
import com.aether.weather.domain.model.formatWind
import com.aether.weather.domain.model.humidityDescription
import com.aether.weather.domain.model.pressureDescription
import com.aether.weather.domain.model.roundTemperature
import com.aether.weather.domain.model.uvCategory
import com.aether.weather.domain.model.windCompassPoint
import com.aether.weather.ui.components.AnimatedWeatherIcon
import com.aether.weather.ui.components.DetailTile
import com.aether.weather.ui.components.GlassCard
import com.aether.weather.ui.components.GlassPill
import com.aether.weather.ui.components.HourlyForecastCard
import com.aether.weather.ui.components.IconCircleButton
import com.aether.weather.ui.components.RangeBar
import com.aether.weather.ui.components.SectionHeader
import com.aether.weather.ui.components.SkeletonBox
import com.aether.weather.ui.components.SoftBadge
import com.aether.weather.ui.components.SunPathCard
import com.aether.weather.ui.components.rememberShimmer
import com.aether.weather.ui.theme.AetherShape
import com.aether.weather.ui.theme.LocalAetherPalette
import com.aether.weather.ui.theme.LocalReduceMotion
import com.aether.weather.ui.theme.LocalUnits
import com.aether.weather.util.clockTime
import com.aether.weather.util.dayLabel
import com.aether.weather.util.formatMm
import com.aether.weather.util.formatPercent
import com.aether.weather.util.formatPressure
import com.aether.weather.util.updatedLabel
import java.time.LocalDate
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    state: WeatherUiState,
    onOpenSettings: () -> Unit,
    onOpenExplore: () -> Unit,
    onUseLocation: () -> Unit,
    onRefresh: () -> Unit,
    onOpenDetails: () -> Unit,
    onOpenForecast: () -> Unit,
    onToggleFavorite: () -> Unit,
    onSelectSuggestion: (GeoLocation) -> Unit
) {
    val palette = LocalAetherPalette.current
    val units = LocalUnits.current

    when {
        state.settingsLoaded && state.settings.selectedLocation == null && state.snapshot == null -> {
            LocationOnboarding(
                message = state.locationMessage,
                isLocating = state.isLocating,
                onUseLocation = onUseLocation,
                onOpenExplore = onOpenExplore,
                onSelectSuggestion = onSelectSuggestion
            )
        }
        state.isLoading && state.snapshot == null -> HomeSkeleton()
        state.snapshot == null -> HomeError(
            message = state.error ?: "The forecast couldn't be loaded.",
            onRetry = onRefresh,
            onOpenExplore = onOpenExplore
        )
        else -> {
            val snapshot = state.snapshot
            val listState = rememberLazyListState()
            val reduceMotion = LocalReduceMotion.current
            val scrollOffset by remember {
                derivedStateOf { listState.firstVisibleItemScrollOffset.toFloat() }
            }
            val temperature by animateIntAsState(
                targetValue = snapshot.current.temperatureC.roundTemperature(units.temp),
                animationSpec = tween(800, easing = FastOutSlowInEasing),
                label = "heroTemperature"
            )

            PullToRefreshBox(
                isRefreshing = state.isRefreshing,
                onRefresh = onRefresh,
                modifier = Modifier.fillMaxSize()
            ) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 18.dp, end = 18.dp, bottom = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    item(key = "header") {
                        HomeHeader(
                            snapshot = snapshot,
                            isFavorite = state.isFavorite,
                            isLocating = state.isLocating,
                            onLocate = onUseLocation,
                            onOpenSettings = onOpenSettings,
                            onToggleFavorite = onToggleFavorite
                        )
                    }

                    item(key = "offline") {
                        AnimatedVisibility(visible = state.offline) {
                            OfflineBanner(cachedAt = snapshot.fetchedAt)
                        }
                    }

                    item(key = "hero") {
                        Hero(
                            snapshot = snapshot,
                            temperature = temperature,
                            parallax = if (reduceMotion) 0f else scrollOffset * 0.18f
                        )
                    }

                    item(key = "hourly") {
                        HourlyForecastCard(snapshot = snapshot)
                    }

                    item(key = "detailsHeader") {
                        SectionHeader(
                            overline = "TODAY'S DETAILS",
                            title = "The atmosphere, decoded",
                            actionLabel = "All details",
                            onAction = onOpenDetails
                        )
                    }

                    item(key = "detailGrid") {
                        DetailGrid(snapshot = snapshot, onOpenDetails = onOpenDetails)
                    }

                    item(key = "sun") {
                        SunPathCard(snapshot = snapshot)
                    }

                    item(key = "weekHeader") {
                        SectionHeader(
                            overline = "7-DAY OUTLOOK",
                            title = "What the week holds",
                            actionLabel = "All days",
                            onAction = onOpenForecast
                        )
                    }

                    item(key = "week") {
                        WeekPreviewCard(
                            days = snapshot.daily.take(4),
                            today = LocalDate.now(snapshot.zone),
                            onOpenForecast = onOpenForecast
                        )
                    }

                    item(key = "footer") {
                        HomeFooter(snapshot = snapshot)
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeHeader(
    snapshot: WeatherSnapshot,
    isFavorite: Boolean,
    isLocating: Boolean,
    onLocate: () -> Unit,
    onOpenSettings: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    val palette = LocalAetherPalette.current
    Column(modifier = Modifier.statusBarsPadding().padding(top = 8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(palette.accent)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "AETHER",
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.onBackground,
                    letterSpacing = 4.5.sp
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "WEATHER",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.onBackgroundMuted,
                    letterSpacing = 2.sp
                )
            }
            IconCircleButton(
                icon = Icons.Rounded.MyLocation,
                contentDescription = "Use my current location",
                onClick = onLocate,
                size = 40.dp,
                tint = if (isLocating) palette.warm else palette.onBackground
            )
            Spacer(Modifier.width(8.dp))
            IconCircleButton(
                icon = Icons.Rounded.Settings,
                contentDescription = "Open settings",
                onClick = onOpenSettings,
                size = 40.dp
            )
        }

        Spacer(Modifier.height(26.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            Icon(
                imageVector = Icons.Rounded.LocationOn,
                contentDescription = null,
                tint = palette.accent,
                modifier = Modifier.size(19.dp)
            )
            Spacer(Modifier.width(5.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = snapshot.location.name,
                    style = MaterialTheme.typography.headlineLarge,
                    color = palette.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (snapshot.location.subtitle.isNotBlank()) {
                    Text(
                        text = snapshot.location.subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.onBackgroundMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            IconCircleButton(
                icon = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                contentDescription = if (isFavorite) "Remove from saved locations" else "Save this location",
                onClick = onToggleFavorite,
                size = 40.dp,
                tint = if (isFavorite) palette.warm else palette.onBackground
            )
        }
        Spacer(Modifier.height(7.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = updatedLabel(snapshot.fetchedAt),
                style = MaterialTheme.typography.labelSmall,
                color = palette.onBackgroundMuted
            )
            if (snapshot.location.isCurrentLocation) {
                Spacer(Modifier.width(8.dp))
                SoftBadge(text = "MY LOCATION")
            }
        }
    }
}

@Composable
private fun Hero(
    snapshot: WeatherSnapshot,
    temperature: Int,
    parallax: Float
) {
    val palette = LocalAetherPalette.current
    val units = LocalUnits.current
    val condition = snapshot.condition

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(if (snapshot.current.isDay) palette.warm else palette.accentSecondary)
                    )
                    Spacer(Modifier.width(7.dp))
                    Text(
                        text = condition.label,
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.onBackground.copy(alpha = 0.9f)
                    )
                }
                Spacer(Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.Top) {
                    Text(
                        text = "$temperature",
                        style = MaterialTheme.typography.displayLarge,
                        color = palette.onBackground,
                        modifier = Modifier.heightIn(max = 104.dp)
                    )
                    Text(
                        text = "°",
                        style = MaterialTheme.typography.displayMedium,
                        color = palette.accent,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
                Text(
                    text = "Feels like ${snapshot.current.feelsLikeC.formatTemperature(units.temp)}",
                    style = MaterialTheme.typography.bodyLarge,
                    color = palette.onBackgroundMuted
                )
            }
            AnimatedContent(
                targetState = Pair(condition.sky, snapshot.current.isDay),
                transitionSpec = {
                    (fadeIn(tween(500)) + scaleIn(tween(600), initialScale = 0.9f))
                        .togetherWith(fadeOut(tween(250)) + scaleOut(tween(300), targetScale = 1.05f))
                        .using(SizeTransform(clip = false))
                },
                label = "heroIcon",
                modifier = Modifier.graphicsLayer { translationY = parallax }
            ) { target ->
                AnimatedWeatherIcon(
                    sky = target.first,
                    isDay = target.second,
                    modifier = Modifier.size(148.dp)
                )
            }
        }

        Spacer(Modifier.height(4.dp))
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            RangePill(
                label = "H",
                value = snapshot.highC.formatTemperature(units.temp),
                tint = palette.warm
            )
            RangePill(
                label = "L",
                value = snapshot.lowC.formatTemperature(units.temp),
                tint = palette.accent
            )
            if (snapshot.current.precipitationMm > 0.0) {
                RangePill(
                    label = "NOW",
                    value = snapshot.current.precipitationMm.formatMm(),
                    tint = palette.accentSecondary
                )
            }
        }
    }
}

@Composable
private fun RangePill(label: String, value: String, tint: Color) {
    val palette = LocalAetherPalette.current
    Row(
        modifier = Modifier
            .clip(CircleShape)
            .background(palette.glass)
            .border(1.dp, palette.glassBorder.copy(alpha = 0.4f), CircleShape)
            .padding(horizontal = 11.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = tint
        )
        Spacer(Modifier.width(5.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge,
            color = palette.onBackground
        )
    }
}

@Composable
private fun DetailGrid(
    snapshot: WeatherSnapshot,
    onOpenDetails: () -> Unit
) {
    val palette = LocalAetherPalette.current
    val units = LocalUnits.current
    val current = snapshot.current
    val nearestHour = snapshot.upcomingHours.firstOrNull()
    val humidity = current.humidity.coerceIn(0, 100)
    val uv = current.uvIndex
    val cloud = current.cloudCover.coerceIn(0, 100)
    val rainChance = nearestHour?.precipitationProbability ?: 0

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            DetailTile(
                icon = Icons.Rounded.WaterDrop,
                label = "Humidity",
                value = "$humidity%",
                caption = humidityDescription(humidity),
                progress = humidity / 100f,
                modifier = Modifier.weight(1f).height(142.dp),
                onClick = onOpenDetails
            )
            DetailTile(
                icon = Icons.Rounded.Air,
                label = "Wind",
                value = current.windSpeedKmh.formatWind(units.wind),
                caption = "${windCompassPoint(current.windDirection)} · gusts ${current.windGustKmh.formatWind(units.wind)}",
                modifier = Modifier.weight(1f).height(142.dp),
                onClick = onOpenDetails
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            DetailTile(
                icon = Icons.Rounded.WbSunny,
                label = "UV index",
                value = "%.1f".format(uv),
                caption = uvCategory(uv),
                progress = (uv / 12.0).toFloat(),
                accent = palette.warm,
                modifier = Modifier.weight(1f).height(142.dp),
                onClick = onOpenDetails
            )
            DetailTile(
                icon = Icons.Rounded.Speed,
                label = "Pressure",
                value = current.pressureHpa.formatPressure(),
                caption = pressureDescription(current.pressureHpa),
                modifier = Modifier.weight(1f).height(142.dp),
                onClick = onOpenDetails
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            DetailTile(
                icon = Icons.Rounded.Cloud,
                label = "Cloud cover",
                value = "$cloud%",
                caption = if (cloud > 70) "Mostly covered" else if (cloud > 30) "Broken clouds" else "Mostly clear",
                progress = cloud / 100f,
                modifier = Modifier.weight(1f).height(142.dp),
                onClick = onOpenDetails
            )
            DetailTile(
                icon = Icons.Rounded.Umbrella,
                label = "Precipitation",
                value = current.precipitationMm.formatMm(),
                caption = if (rainChance > 0) "$rainChance% chance this hour" else "No rain expected",
                progress = (rainChance / 100f),
                accent = palette.accentSecondary,
                modifier = Modifier.weight(1f).height(142.dp),
                onClick = onOpenDetails
            )
        }
    }
}

@Composable
private fun WeekPreviewCard(
    days: List<DailyForecast>,
    today: LocalDate,
    onOpenForecast: () -> Unit
) {
    val palette = LocalAetherPalette.current
    if (days.isEmpty()) return
    val units = LocalUnits.current
    val min = days.minOf { it.minC }
    val max = days.maxOf { it.maxC }

    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(vertical = 6.dp, horizontal = 10.dp),
        onClick = onOpenForecast
    ) {
        days.forEachIndexed { index, day ->
            if (index > 0) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp)
                        .height(1.dp)
                        .background(palette.glassBorder.copy(alpha = 0.25f))
                )
            }
            CompactDayRow(day = day, weekMin = min, weekMax = max, today = today)
        }
    }
}

@Composable
private fun CompactDayRow(
    day: DailyForecast,
    weekMin: Double,
    weekMax: Double,
    today: LocalDate
) {
    val palette = LocalAetherPalette.current
    val units = LocalUnits.current
    val label = dayLabel(day.date, today)
    val sky = com.aether.weather.domain.model.conditionFor(day.weatherCode).sky

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.width(72.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall,
                color = palette.onBackground
            )
            Text(
                text = day.date.format(java.time.format.DateTimeFormatter.ofPattern("d MMM")),
                style = MaterialTheme.typography.labelSmall,
                color = palette.onBackgroundMuted
            )
        }
        AnimatedWeatherIcon(
            sky = sky,
            isDay = true,
            animated = false,
            modifier = Modifier.size(30.dp)
        )
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.width(38.dp)) {
            if (day.precipitationProbability >= 10) {
                Text(
                    text = day.precipitationProbability.formatPercent(),
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.accent
                )
            }
        }
        RangeBar(
            start = day.minC,
            end = day.maxC,
            weekMin = weekMin,
            weekMax = weekMax,
            modifier = Modifier
                .weight(1f)
                .height(8.dp)
                .padding(horizontal = 4.dp)
        )
        Spacer(Modifier.width(10.dp))
        Row(modifier = Modifier.width(82.dp), horizontalArrangement = Arrangement.End) {
            Text(
                text = day.minC.formatTemperature(units.temp),
                style = MaterialTheme.typography.titleSmall,
                color = palette.onBackgroundMuted
            )
            Text(
                text = " / ",
                style = MaterialTheme.typography.titleSmall,
                color = palette.onBackgroundMuted.copy(alpha = 0.5f)
            )
            Text(
                text = day.maxC.formatTemperature(units.temp),
                style = MaterialTheme.typography.titleSmall,
                color = palette.onBackground,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun OfflineBanner(cachedAt: Long) {
    val palette = LocalAetherPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(AetherShape.tile)
            .background(palette.warm.copy(alpha = 0.12f))
            .border(1.dp, palette.warm.copy(alpha = 0.25f), AetherShape.tile)
            .padding(horizontal = 14.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Rounded.CloudOff,
            contentDescription = null,
            tint = palette.warm,
            modifier = Modifier.size(17.dp)
        )
        Spacer(Modifier.width(9.dp))
        Column {
            Text(
                text = "Showing your saved forecast",
                style = MaterialTheme.typography.titleSmall,
                color = palette.onBackground
            )
            Text(
                text = updatedLabel(cachedAt, prefix = "Last updated"),
                style = MaterialTheme.typography.labelSmall,
                color = palette.onBackgroundMuted
            )
        }
    }
}

@Composable
private fun HomeFooter(snapshot: WeatherSnapshot) {
    val palette = LocalAetherPalette.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp, bottom = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "Forecast for ${snapshot.current.time.clockTime()} local time",
            style = MaterialTheme.typography.labelSmall,
            color = palette.onBackgroundMuted
        )
        Spacer(Modifier.height(5.dp))
        Text(
            text = "Weather data by Open-Meteo  ·  Aether Weather",
            style = MaterialTheme.typography.labelSmall,
            color = palette.onBackgroundMuted.copy(alpha = 0.75f)
        )
    }
}

@Composable
private fun LocationOnboarding(
    message: String?,
    isLocating: Boolean,
    onUseLocation: () -> Unit,
    onOpenExplore: () -> Unit,
    onSelectSuggestion: (GeoLocation) -> Unit
) {
    val palette = LocalAetherPalette.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 18.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(palette.accent)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = "AETHER WEATHER",
                style = MaterialTheme.typography.labelMedium,
                color = palette.onBackground,
                letterSpacing = 4.sp
            )
        }

        Spacer(Modifier.height(46.dp))
        AnimatedWeatherIcon(
            sky = Sky.CLEAR,
            isDay = true,
            modifier = Modifier.size(190.dp)
        )
        Spacer(Modifier.height(26.dp))
        Text(
            text = "Weather,\nbeautifully precise.",
            style = MaterialTheme.typography.displaySmall,
            color = palette.onBackground,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(14.dp))
        Text(
            text = "A calmer way to read the sky. Aether needs a place to begin — use your location, or choose any city in the world.",
            style = MaterialTheme.typography.bodyLarge,
            color = palette.onBackgroundMuted,
            textAlign = TextAlign.Center
        )

        if (!message.isNullOrBlank()) {
            Spacer(Modifier.height(18.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(AetherShape.tile)
                    .background(palette.warm.copy(alpha = 0.12f))
                    .border(1.dp, palette.warm.copy(alpha = 0.24f), AetherShape.tile)
                    .padding(13.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.LocationOn,
                    contentDescription = null,
                    tint = palette.warm,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(9.dp))
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.onBackground
                )
            }
        }

        Spacer(Modifier.height(30.dp))
        OnboardingButton(
            text = if (isLocating) "Finding the sky above you…" else "Use my location",
            icon = Icons.Rounded.MyLocation,
            enabled = !isLocating,
            primary = true,
            onClick = onUseLocation
        )
        Spacer(Modifier.height(11.dp))
        OnboardingButton(
            text = "Search for a city",
            icon = Icons.Rounded.Search,
            enabled = true,
            primary = false,
            onClick = onOpenExplore
        )

        Spacer(Modifier.height(24.dp))
        Text(
            text = "OR START WITH",
            style = MaterialTheme.typography.labelSmall,
            color = palette.onBackgroundMuted
        )
        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
        ) {
            PopularCities.take(3).forEach { location ->
                GlassPill(
                    onClick = { onSelectSuggestion(location) },
                    contentPadding = PaddingValues(horizontal = 15.dp, vertical = 10.dp)
                ) {
                    Text(
                        text = location.name,
                        style = MaterialTheme.typography.labelLarge,
                        color = palette.onBackground
                    )
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
        ) {
            PopularCities.drop(3).forEach { location ->
                GlassPill(
                    onClick = { onSelectSuggestion(location) },
                    contentPadding = PaddingValues(horizontal = 15.dp, vertical = 10.dp)
                ) {
                    Text(
                        text = location.name,
                        style = MaterialTheme.typography.labelLarge,
                        color = palette.onBackground
                    )
                }
            }
        }

        Spacer(Modifier.height(32.dp))
        Text(
            text = "Location is used only to find your local forecast.\nIt never leaves this device.",
            style = MaterialTheme.typography.labelSmall,
            color = palette.onBackgroundMuted.copy(alpha = 0.8f),
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(18.dp))
    }
}

@Composable
private fun OnboardingButton(
    text: String,
    icon: ImageVector,
    enabled: Boolean,
    primary: Boolean,
    onClick: () -> Unit
) {
    val palette = LocalAetherPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp)
            .clip(CircleShape)
            .then(
                if (primary) {
                    Modifier.background(
                        Brush.horizontalGradient(
                            listOf(palette.accent, palette.accentSecondary)
                        )
                    )
                } else {
                    Modifier
                        .background(palette.glass)
                        .border(1.dp, palette.glassBorder, CircleShape)
                }
            )
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (primary) Color(0xFF031421) else palette.onBackground,
            modifier = Modifier.size(19.dp)
        )
        Spacer(Modifier.width(9.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            color = if (primary) Color(0xFF031421) else palette.onBackground
        )
    }
}

@Composable
private fun HomeSkeleton() {
    val palette = LocalAetherPalette.current
    val shimmer = rememberShimmer()
    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(horizontal = 18.dp, vertical = 18.dp)
    ) {
        SkeletonBox(shimmer, Modifier.width(130.dp).height(12.dp))
        Spacer(Modifier.height(34.dp))
        Row(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.weight(1f)) {
                SkeletonBox(shimmer, Modifier.width(150.dp).height(30.dp))
                Spacer(Modifier.height(10.dp))
                SkeletonBox(shimmer, Modifier.width(110.dp).height(14.dp))
                Spacer(Modifier.height(26.dp))
                SkeletonBox(shimmer, Modifier.width(180.dp).height(84.dp), AetherShape.tile)
                Spacer(Modifier.height(12.dp))
                SkeletonBox(shimmer, Modifier.width(130.dp).height(14.dp))
            }
            Spacer(Modifier.width(16.dp))
            SkeletonBox(shimmer, Modifier.size(130.dp), CircleShape)
        }
        Spacer(Modifier.height(34.dp))
        SkeletonBox(shimmer, Modifier.fillMaxWidth().height(156.dp), AetherShape.card)
        Spacer(Modifier.height(22.dp))
        SkeletonBox(shimmer, Modifier.width(180.dp).height(22.dp))
        Spacer(Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            SkeletonBox(shimmer, Modifier.weight(1f).height(132.dp), AetherShape.tile)
            SkeletonBox(shimmer, Modifier.weight(1f).height(132.dp), AetherShape.tile)
        }
        Spacer(Modifier.height(22.dp))
        SkeletonBox(shimmer, Modifier.fillMaxWidth().height(120.dp), AetherShape.card)
        Spacer(Modifier.height(20.dp))
        SkeletonBox(shimmer, Modifier.fillMaxWidth(0.7f).height(12.dp))
    }
}

@Composable
private fun HomeError(
    message: String,
    onRetry: () -> Unit,
    onOpenExplore: () -> Unit
) {
    val palette = LocalAetherPalette.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(horizontal = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        AnimatedWeatherIcon(
            sky = Sky.CLOUDY,
            isDay = true,
            modifier = Modifier.size(150.dp)
        )
        Spacer(Modifier.height(20.dp))
        Text(
            text = "The sky is out of reach",
            style = MaterialTheme.typography.headlineMedium,
            color = palette.onBackground,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(9.dp))
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = palette.onBackgroundMuted,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(26.dp))
        OnboardingButton(
            text = "Try again",
            icon = Icons.Rounded.Refresh,
            enabled = true,
            primary = true,
            onClick = onRetry
        )
        Spacer(Modifier.height(10.dp))
        OnboardingButton(
            text = "Change city",
            icon = Icons.Rounded.Search,
            enabled = true,
            primary = false,
            onClick = onOpenExplore
        )
    }
}
