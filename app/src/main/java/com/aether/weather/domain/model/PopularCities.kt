package com.aether.weather.domain.model

/** Real coordinates for the starter cities shown before the user has saved their own places. */
val PopularCities: List<GeoLocation> = listOf(
    GeoLocation(
        name = "New York",
        admin1 = "New York",
        country = "United States",
        countryCode = "US",
        latitude = 40.7128,
        longitude = -74.0060,
        timezone = "America/New_York"
    ),
    GeoLocation(
        name = "London",
        admin1 = "England",
        country = "United Kingdom",
        countryCode = "GB",
        latitude = 51.5074,
        longitude = -0.1278,
        timezone = "Europe/London"
    ),
    GeoLocation(
        name = "Tokyo",
        country = "Japan",
        countryCode = "JP",
        latitude = 35.6762,
        longitude = 139.6503,
        timezone = "Asia/Tokyo"
    ),
    GeoLocation(
        name = "Paris",
        admin1 = "Île-de-France",
        country = "France",
        countryCode = "FR",
        latitude = 48.8566,
        longitude = 2.3522,
        timezone = "Europe/Paris"
    ),
    GeoLocation(
        name = "Sydney",
        admin1 = "New South Wales",
        country = "Australia",
        countryCode = "AU",
        latitude = -33.8688,
        longitude = 151.2093,
        timezone = "Australia/Sydney"
    )
)
