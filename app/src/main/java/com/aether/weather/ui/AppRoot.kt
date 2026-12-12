package com.aether.weather.ui

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.aether.weather.di.AppContainer
import com.aether.weather.domain.model.Sky
import com.aether.weather.domain.model.ThemeMode
import com.aether.weather.ui.components.AetherBottomBar
import com.aether.weather.ui.components.WeatherBackdrop
import com.aether.weather.ui.details.DetailsScreen
import com.aether.weather.ui.explore.ExploreScreen
import com.aether.weather.ui.explore.ExploreViewModel
import com.aether.weather.ui.forecast.ForecastScreen
import com.aether.weather.ui.home.HomeScreen
import com.aether.weather.ui.home.WeatherViewModel
import com.aether.weather.ui.settings.SettingsScreen
import com.aether.weather.ui.theme.AetherTheme

/**
 * Root of the app: theme, animated atmosphere, navigation and permission hand-off.
 */
@Composable
fun AetherApp(container: AppContainer) {
    val weatherViewModel: WeatherViewModel = viewModel(
        factory = remember(container) {
            ViewModelFactories.weather(
                weatherRepository = container.weatherRepository,
                settingsRepository = container.settingsRepository,
                locationProvider = container.locationProvider,
                notificationScheduler = container.notificationScheduler
            )
        }
    )
    val exploreViewModel: ExploreViewModel = viewModel(
        factory = remember(container) {
            ViewModelFactories.explore(
                weatherRepository = container.weatherRepository,
                settingsRepository = container.settingsRepository
            )
        }
    )

    val weatherState by weatherViewModel.uiState.collectAsStateWithLifecycle()
    val exploreState by exploreViewModel.uiState.collectAsStateWithLifecycle()

    val systemDark = isSystemInDarkTheme()
    val settings = weatherState.settings
    val darkTheme = when (settings.themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val snapshot = weatherState.snapshot

    AetherTheme(
        darkTheme = darkTheme,
        weatherCode = snapshot?.current?.weatherCode ?: 0,
        isDay = snapshot?.current?.isDay ?: true,
        settings = settings
    ) {
        ApplySystemBarStyle(darkTheme)

        val context = LocalContext.current
        val snackbarHostState = remember { SnackbarHostState() }
        val navController = rememberNavController()
        val backStackEntry by navController.currentBackStackEntryAsState()
        val currentRoute = backStackEntry?.destination?.route

        val locationLauncher = rememberLauncherForActivityResult(
            ActivityResultContracts.RequestMultiplePermissions()
        ) { grants ->
            if (grants.values.any { it }) {
                weatherViewModel.useCurrentLocation()
            } else {
                weatherViewModel.onLocationPermissionDenied()
            }
        }
        val notificationLauncher = rememberLauncherForActivityResult(
            ActivityResultContracts.RequestPermission()
        ) { granted ->
            weatherViewModel.setNotificationsEnabled(granted)
        }

        var autoPrompted by rememberSaveable { mutableStateOf(false) }
        LaunchedEffect(weatherState.settingsLoaded, settings.selectedLocation) {
            if (!autoPrompted && weatherState.settingsLoaded && settings.selectedLocation == null) {
                autoPrompted = true
                if (!weatherState.hasLocationPermission) {
                    locationLauncher.launch(
                        arrayOf(
                            Manifest.permission.ACCESS_FINE_LOCATION,
                            Manifest.permission.ACCESS_COARSE_LOCATION
                        )
                    )
                } else {
                    weatherViewModel.useCurrentLocation()
                }
            }
        }

        LaunchedEffect(Unit) {
            weatherViewModel.messages.collect { message ->
                snackbarHostState.showSnackbar(message)
            }
        }
        LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
            weatherViewModel.refreshIfStale()
        }

        val requestLocation: () -> Unit = {
            if (weatherState.hasLocationPermission) {
                weatherViewModel.useCurrentLocation()
            } else {
                locationLauncher.launch(
                    arrayOf(
                        Manifest.permission.ACCESS_FINE_LOCATION,
                        Manifest.permission.ACCESS_COARSE_LOCATION
                    )
                )
            }
        }

        val navigateTo: (String) -> Unit = { route ->
            if (route != currentRoute) {
                runCatching {
                    navController.navigate(route) {
                        popUpTo(navController.graph.findStartDestination().id) {
                            saveState = true
                        }
                        launchSingleTop = true
                        restoreState = true
                    }
                }
            }
        }

        Box(modifier = Modifier.fillMaxSize()) {
            WeatherBackdrop(
                sky = snapshot?.condition?.sky ?: Sky.PARTLY_CLOUDY,
                isDay = snapshot?.current?.isDay ?: true,
                modifier = Modifier.fillMaxSize()
            )

            Scaffold(
                modifier = Modifier.fillMaxSize(),
                containerColor = Color.Transparent,
                snackbarHost = {
                    SnackbarHost(
                        hostState = snackbarHostState,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                },
                bottomBar = {
                    AetherBottomBar(
                        currentRoute = currentRoute,
                        onSelect = navigateTo
                    )
                }
            ) { innerPadding ->
                NavHost(
                    navController = navController,
                    startDestination = "home",
                    modifier = Modifier.padding(bottom = innerPadding.calculateBottomPadding()),
                    enterTransition = {
                        fadeIn(tween(320)) + slideInVertically(tween(360)) { height -> height / 22 }
                    },
                    exitTransition = { fadeOut(tween(160)) },
                    popEnterTransition = { fadeIn(tween(320)) },
                    popExitTransition = { fadeOut(tween(160)) }
                ) {
                    composable("home") {
                        HomeScreen(
                            state = weatherState,
                            onOpenSettings = { navigateTo("settings") },
                            onOpenExplore = { navigateTo("explore") },
                            onUseLocation = requestLocation,
                            onRefresh = weatherViewModel::refresh,
                            onOpenDetails = { navigateTo("details") },
                            onOpenForecast = { navigateTo("forecast") },
                            onToggleFavorite = weatherViewModel::toggleFavorite,
                            onSelectSuggestion = { location ->
                                weatherViewModel.selectLocation(location)
                                navigateTo("home")
                            }
                        )
                    }
                    composable("forecast") {
                        ForecastScreen(
                            state = weatherState,
                            onOpenSettings = { navigateTo("settings") },
                            onRefresh = weatherViewModel::refresh
                        )
                    }
                    composable("explore") {
                        ExploreScreen(
                            state = exploreState,
                            onQueryChange = exploreViewModel::onQueryChange,
                            onClearQuery = exploreViewModel::clearQuery,
                            onToggleFavorite = exploreViewModel::toggleFavorite,
                            onSelectLocation = { location ->
                                weatherViewModel.selectLocation(location)
                                exploreViewModel.clearQuery()
                                navigateTo("home")
                            },
                            onUseLocation = requestLocation,
                            onOpenSettings = { navigateTo("settings") },
                            onRetry = exploreViewModel::retry
                        )
                    }
                    composable("details") {
                        DetailsScreen(
                            state = weatherState,
                            onOpenSettings = { navigateTo("settings") },
                            onRefresh = weatherViewModel::refresh
                        )
                    }
                    composable("settings") {
                        SettingsScreen(
                            state = weatherState,
                            onTempUnit = weatherViewModel::setTempUnit,
                            onWindUnit = weatherViewModel::setWindUnit,
                            onThemeMode = weatherViewModel::setThemeMode,
                            onReduceMotion = weatherViewModel::setReduceMotion,
                            onNotificationsToggle = { enabled ->
                                val needsPermission = enabled &&
                                    Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                    ContextCompat.checkSelfPermission(
                                        context,
                                        Manifest.permission.POST_NOTIFICATIONS
                                    ) != PackageManager.PERMISSION_GRANTED
                                if (needsPermission) {
                                    notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    weatherViewModel.setNotificationsEnabled(enabled)
                                }
                            },
                            onUseLocation = requestLocation,
                            onOpenExplore = { navigateTo("explore") },
                            onClearCache = weatherViewModel::clearCache
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ApplySystemBarStyle(darkTheme: Boolean) {
    val view = LocalView.current
    SideEffect {
        val window = (view.context as? Activity)?.window ?: return@SideEffect
        window.isNavigationBarContrastEnforced = false
        WindowCompat.getInsetsController(window, view).apply {
            isAppearanceLightStatusBars = !darkTheme
            isAppearanceLightNavigationBars = !darkTheme
        }
    }
}
