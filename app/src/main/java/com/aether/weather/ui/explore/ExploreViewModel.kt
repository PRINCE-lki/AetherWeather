package com.aether.weather.ui.explore

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aether.weather.data.SettingsRepository
import com.aether.weather.data.WeatherRepository
import com.aether.weather.domain.model.GeoLocation
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ExploreUiState(
    val query: String = "",
    val results: List<GeoLocation> = emptyList(),
    val favorites: List<GeoLocation> = emptyList(),
    val selectedLocation: GeoLocation? = null,
    val isSearching: Boolean = false,
    val error: String? = null,
    val hasSearched: Boolean = false
) {
    fun isFavorite(location: GeoLocation): Boolean = favorites.any { it.matches(location) }
}

private data class SearchState(
    val query: String = "",
    val results: List<GeoLocation> = emptyList(),
    val searching: Boolean = false,
    val error: String? = null,
    val hasSearched: Boolean = false
)

@OptIn(FlowPreview::class)
class ExploreViewModel(
    private val weatherRepository: WeatherRepository,
    private val settingsRepository: SettingsRepository
) : ViewModel() {

    private val searchState = MutableStateFlow(SearchState())

    val uiState = combine(settingsRepository.settings, searchState) { settings, search ->
        ExploreUiState(
            query = search.query,
            results = search.results,
            favorites = settings.favorites,
            selectedLocation = settings.selectedLocation,
            isSearching = search.searching,
            error = search.error,
            hasSearched = search.hasSearched
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ExploreUiState()
    )

    init {
        viewModelScope.launch {
            searchState
                .map { it.query }
                .debounce(350)
                .distinctUntilChanged()
                .collect { query ->
                    runSearch(query)
                }
        }
    }

    fun onQueryChange(query: String) {
        searchState.update { it.copy(query = query) }
        if (query.isBlank()) {
            searchState.update {
                it.copy(results = emptyList(), error = null, hasSearched = false, searching = false)
            }
        }
    }

    fun clearQuery() = onQueryChange("")

    fun toggleFavorite(location: GeoLocation) {
        viewModelScope.launch { settingsRepository.toggleFavorite(location) }
    }

    fun removeFavorite(location: GeoLocation) {
        viewModelScope.launch { settingsRepository.removeFavorite(location) }
    }

    fun retry() {
        val query = searchState.value.query
        viewModelScope.launch { runSearch(query) }
    }

    private suspend fun runSearch(rawQuery: String) {
        val query = rawQuery.trim()
        if (query.length < 2) return

        searchState.update { it.copy(searching = true, error = null, hasSearched = true) }
        try {
            val results = weatherRepository.searchLocations(query)
            searchState.update {
                it.copy(results = results, searching = false, error = null)
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            searchState.update {
                it.copy(
                    searching = false,
                    results = emptyList(),
                    error = error.message ?: "Search is unavailable right now."
                )
            }
        }
    }
}
