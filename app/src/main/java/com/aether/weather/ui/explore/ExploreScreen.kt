package com.aether.weather.ui.explore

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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusManager
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.aether.weather.domain.model.GeoLocation
import com.aether.weather.domain.model.PopularCities
import com.aether.weather.ui.components.GlassCard
import com.aether.weather.ui.components.GlassPill
import com.aether.weather.ui.components.IconCircleButton
import com.aether.weather.ui.components.SectionHeader
import com.aether.weather.ui.components.SkeletonBox
import com.aether.weather.ui.components.SoftBadge
import com.aether.weather.ui.components.rememberShimmer
import com.aether.weather.ui.theme.LocalAetherPalette
import com.aether.weather.ui.theme.Manrope

@Composable
fun ExploreScreen(
    state: ExploreUiState,
    onQueryChange: (String) -> Unit,
    onClearQuery: () -> Unit,
    onToggleFavorite: (GeoLocation) -> Unit,
    onSelectLocation: (GeoLocation) -> Unit,
    onUseLocation: () -> Unit,
    onOpenSettings: () -> Unit,
    onRetry: () -> Unit
) {
    val palette = LocalAetherPalette.current
    val focusManager = LocalFocusManager.current
    val shimmer = rememberShimmer()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .imePadding(),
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
                            text = "EXPLORE",
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.accent
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Find your sky",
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
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "Search any city, keep the places you love, and move between them in a tap.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.onBackgroundMuted
                )
            }
        }

        item(key = "search") {
            SearchField(
                query = state.query,
                isSearching = state.isSearching,
                onQueryChange = onQueryChange,
                onClear = {
                    onClearQuery()
                    focusManager.clearFocus()
                },
                focusManager = focusManager
            )
        }

        item(key = "locate") {
            GlassPill(
                onClick = onUseLocation,
                contentPadding = PaddingValues(horizontal = 15.dp, vertical = 11.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.MyLocation,
                        contentDescription = null,
                        tint = palette.accent,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(7.dp))
                    Text(
                        text = "Use my current location",
                        style = MaterialTheme.typography.labelLarge,
                        color = palette.onBackground
                    )
                }
            }
        }

        if (state.favorites.isNotEmpty()) {
            item(key = "savedHeader") {
                SectionHeader(
                    overline = "SAVED PLACES",
                    title = "${state.favorites.size} ${if (state.favorites.size == 1) "place" else "places"}",
                    modifier = Modifier.padding(top = 6.dp)
                )
            }
            item(key = "favorites") {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(state.favorites, key = { "${it.latitude},${it.longitude},${it.name}" }) { location ->
                        FavoriteCard(
                            location = location,
                            selected = state.selectedLocation?.matches(location) == true,
                            onSelect = { onSelectLocation(location) },
                            onRemove = { onToggleFavorite(location) }
                        )
                    }
                }
            }
        }

        if (state.query.isBlank()) {
            if (state.favorites.isEmpty()) {
                item(key = "emptyFavorites") {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(CircleShape)
                                    .background(palette.accent.copy(alpha = 0.12f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.FavoriteBorder,
                                    contentDescription = null,
                                    tint = palette.accent,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Spacer(Modifier.width(13.dp))
                            Column {
                                Text(
                                    text = "Keep a few skies close",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = palette.onBackground
                                )
                                Text(
                                    text = "Tap the heart on any search result to save it here.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.onBackgroundMuted
                                )
                            }
                        }
                    }
                }
            }

            item(key = "popularHeader") {
                SectionHeader(
                    overline = "POPULAR RIGHT NOW",
                    title = "Start with a city",
                    modifier = Modifier.padding(top = 6.dp)
                )
            }
            item(key = "popular") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    PopularCities.chunked(2).forEach { rowCities ->
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            rowCities.forEach { city ->
                                GlassPill(
                                    onClick = { onSelectLocation(city) },
                                    modifier = Modifier.weight(1f),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.LocationOn,
                                            contentDescription = null,
                                            tint = palette.accent,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(Modifier.width(7.dp))
                                        Text(
                                            text = city.name,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = palette.onBackground,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                            if (rowCities.size == 1) {
                                Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        } else {
            item(key = "resultsHeader") {
                SectionHeader(
                    overline = "SEARCH RESULTS",
                    title = when {
                        state.isSearching -> "Looking around…"
                        state.error != null -> "Search interrupted"
                        state.results.isEmpty() && state.hasSearched -> "No places found"
                        else -> "${state.results.size} ${if (state.results.size == 1) "place" else "places"}"
                    }
                )
            }

            if (state.isSearching) {
                items(3, key = { "skeleton-$it" }) {
                    SkeletonBox(
                        phase = shimmer,
                        modifier = Modifier.fillMaxWidth().height(78.dp),
                        shape = RoundedCornerShape(22.dp)
                    )
                }
            } else if (state.error != null) {
                item(key = "error") {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = state.error,
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.onBackground
                        )
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = "Try again",
                            style = MaterialTheme.typography.labelLarge,
                            color = palette.accent,
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable(onClick = onRetry)
                                .padding(horizontal = 12.dp, vertical = 7.dp)
                        )
                    }
                }
            } else if (state.results.isEmpty() && state.hasSearched) {
                item(key = "noResults") {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "Nothing matched “${state.query.trim()}”. Try a broader name, or check the spelling.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.onBackgroundMuted
                        )
                    }
                }
            } else {
                items(state.results, key = { "${it.id}-${it.latitude},${it.longitude}" }) { location ->
                    SearchResultCard(
                        location = location,
                        isFavorite = state.isFavorite(location),
                        isSelected = state.selectedLocation?.matches(location) == true,
                        onSelect = { onSelectLocation(location) },
                        onToggleFavorite = { onToggleFavorite(location) }
                    )
                }
            }
        }

        item(key = "footer") {
            Text(
                text = "Place search and forecast data by Open-Meteo",
                style = MaterialTheme.typography.labelSmall,
                color = palette.onBackgroundMuted.copy(alpha = 0.7f),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp),
            )
        }
    }
}

@Composable
private fun SearchField(
    query: String,
    isSearching: Boolean,
    onQueryChange: (String) -> Unit,
    onClear: () -> Unit,
    focusManager: FocusManager
) {
    val palette = LocalAetherPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(58.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(palette.glassStrong)
            .border(1.dp, palette.glassBorder.copy(alpha = 0.7f), RoundedCornerShape(20.dp))
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Rounded.Search,
            contentDescription = null,
            tint = if (query.isBlank()) palette.onBackgroundMuted else palette.accent,
            modifier = Modifier.size(21.dp)
        )
        Spacer(Modifier.width(11.dp))
        BasicTextField(
            value = query,
            onValueChange = onQueryChange,
            modifier = Modifier.weight(1f),
            singleLine = true,
            textStyle = TextStyle(
                fontFamily = Manrope,
                fontWeight = FontWeight.Medium,
                fontSize = MaterialTheme.typography.bodyLarge.fontSize,
                color = palette.onBackground
            ),
            cursorBrush = SolidColor(palette.accent),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
            decorationBox = { innerTextField ->
                Box(contentAlignment = Alignment.CenterStart) {
                    if (query.isBlank()) {
                        Text(
                            text = "City, region or country",
                            style = MaterialTheme.typography.bodyLarge,
                            color = palette.onBackgroundMuted
                        )
                    }
                    innerTextField()
                }
            }
        )
        when {
            isSearching -> CircularProgressIndicator(
                modifier = Modifier.size(18.dp),
                color = palette.accent,
                strokeWidth = 2.dp
            )
            query.isNotEmpty() -> Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onClear),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Clear search",
                    tint = palette.onBackgroundMuted,
                    modifier = Modifier.size(17.dp)
                )
            }
        }
    }
}

@Composable
private fun FavoriteCard(
    location: GeoLocation,
    selected: Boolean,
    onSelect: () -> Unit,
    onRemove: () -> Unit
) {
    val palette = LocalAetherPalette.current
    GlassCard(
        modifier = Modifier.width(212.dp),
        contentPadding = PaddingValues(16.dp),
        onClick = onSelect
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(
                        if (selected) palette.accent.copy(alpha = 0.16f)
                        else palette.onBackground.copy(alpha = 0.08f)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.LocationOn,
                    contentDescription = null,
                    tint = if (selected) palette.accent else palette.onBackgroundMuted,
                    modifier = Modifier.size(17.dp)
                )
            }
            Spacer(Modifier.weight(1f))
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onRemove),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Favorite,
                    contentDescription = "Remove ${location.name} from saved places",
                    tint = palette.warm,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        Text(
            text = location.name,
            style = MaterialTheme.typography.titleLarge,
            color = palette.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = location.subtitle.ifBlank { "Saved place" },
            style = MaterialTheme.typography.bodySmall,
            color = palette.onBackgroundMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (selected) {
            Spacer(Modifier.height(9.dp))
            SoftBadge(text = "CURRENT")
        }
    }
}

@Composable
private fun SearchResultCard(
    location: GeoLocation,
    isFavorite: Boolean,
    isSelected: Boolean,
    onSelect: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    val palette = LocalAetherPalette.current
    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 15.dp, vertical = 13.dp),
        onClick = onSelect
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(palette.accent.copy(alpha = 0.11f)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = location.name.take(1).uppercase(),
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.accent
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = location.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (isSelected) {
                        Spacer(Modifier.width(7.dp))
                        SoftBadge(text = "CURRENT")
                    }
                }
                Text(
                    text = location.subtitle.ifBlank { location.coordinateLabel },
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.onBackgroundMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onToggleFavorite),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    contentDescription = if (isFavorite) "Remove ${location.name} from saved places" else "Save ${location.name}",
                    tint = if (isFavorite) palette.warm else palette.onBackgroundMuted,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}
