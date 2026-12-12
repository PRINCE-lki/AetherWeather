<div align="center">

# ☁️ Aether Weather

**Atmosphere, distilled.**

A native Android weather app with a living sky — built from scratch with Kotlin, Jetpack Compose and Material 3.
No WebView. No hybrid framework. No placeholder data.

[![Android](https://img.shields.io/badge/Android-8.0%2B-3DDC84?logo=android&logoColor=white)](https://developer.android.com)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.4-7F52FF?logo=kotlin&logoColor=white)](https://kotlinlang.org)
[![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?logo=jetpackcompose&logoColor=white)](https://developer.android.com/jetpack/compose)
[![License: MIT](https://img.shields.io/badge/License-MIT-blue.svg)](LICENSE)
[![Developer](https://img.shields.io/badge/Developer-PRINCE%20LK-8A2BE2)](https://github.com/PRINCE-lki)

[Screenshots](#-screenshots) · [Download](#-download) · [Features](#-features) · [Build from source](#-build-from-source) · [Contributing](#-contributing)

</div>

---

## ✨ About

Aether pulls live forecasts from [Open-Meteo](https://open-meteo.com), draws every weather condition with
hand-written Canvas artwork, and keeps the last forecast on disk so the app still works offline.
There are no accounts, no ads, no analytics and no API keys.

## 📸 Screenshots

<table>
  <tr>
    <td align="center"><img src="docs/screenshots/today.jpg" width="190" alt="Today screen"><br><sub><b>Today</b></sub></td>
    <td align="center"><img src="docs/screenshots/today-details.jpg" width="190" alt="Today's details"><br><sub><b>Details grid</b></sub></td>
    <td align="center"><img src="docs/screenshots/forecast.jpg" width="190" alt="Seven-day forecast"><br><sub><b>Forecast</b></sub></td>
    <td align="center"><img src="docs/screenshots/details.jpg" width="190" alt="Atmosphere details with charts"><br><sub><b>Charts</b></sub></td>
    <td align="center"><img src="docs/screenshots/settings.jpg" width="190" alt="Settings screen"><br><sub><b>Settings</b></sub></td>
  </tr>
</table>

## 📥 Download

[![Get it on Orion Store](https://raw.githubusercontent.com/RookieEnough/Orion-Store/main/assets/orion-badge.png)](https://rookieenough.github.io/Orion-Data/app/?id=aetherweather)

Grab the latest APK from the **[Releases](../../releases)** page.

[![Get it on Orion Store](https://raw.githubusercontent.com/RookieEnough/Orion-Store/main/assets/orion-badge.png)](https://rookieenough.github.io/Orion-Data/app/?id=aetherweather)

| | |
|---|---|
| Package | `com.aether.weather` |
| Version | 1.0.0 (versionCode 1) |
| Minimum Android | 8.0 (API 26) |
| Size | ~22 MB |

Install it like any sideloaded APK. On Android 8+ you may need to allow installs from your browser or
file manager the first time. You can verify the download against the SHA-256 listed in the
[release notes](docs/releases/v1.0.0.md).

## 📱 Screens

| Screen | What it does |
|---|---|
| **Today** | Current conditions, hourly strip, detail grid, sun path and a four-day preview. |
| **Forecast** | Seven-day outlook with a week temperature chart and expandable day cards. |
| **Explore** | Debounced city search, saved places and popular cities. |
| **Details** | Interactive temperature/humidity charts, precipitation bars, wind compass, UV gauge, pressure sparkline and sun path. |
| **Settings** | Units, theme, motion, location, notifications, cache and about. |

## 🚀 Features

- **Live Open-Meteo data** — forecast and geocoding APIs, no key required.
- **Automatic location** — runtime permission, platform `LocationManager`, reverse geocoding and a
  last-known-fix fallback. City search is always available as an alternative.
- **Saved places** — favourites persisted with DataStore.
- **Dynamic atmosphere** — animated gradients, sun/moon glow, stars, drifting clouds, rain, snow, fog
  and lightning rendered behind every screen.
- **Custom artwork** — weather icons, charts, compass, gauges and skeletons are drawn in Compose; the
  app ships no bitmap weather assets.
- **Offline-first** — per-coordinate JSON cache with a 10-minute freshness window and a clear offline
  state showing the age of the cached forecast.
- **Glass UI** — translucent cards, Sora + Manrope typography, edge-to-edge layout, splash screen and
  animated navigation transitions.
- **Settings that stick** — °C/°F, km/h / m/s / mph, system/light/dark theme and reduce-motion.
- **Weather notifications** — opt-in six-hourly summaries through WorkManager.
- **Accessible by default** — every animation respects reduce-motion, and text uses dynamic type.

## 🧰 Tech stack

| Layer | Choice |
|---|---|
| Language | Kotlin 2.4.21 |
| UI | Jetpack Compose, Material 3 (BOM 2026.09.00) |
| Architecture | MVVM, unidirectional state, repository boundary |
| DI | Manual container (`AppContainer`) — no DI framework |
| Networking | Retrofit 3 + OkHttp 5 + kotlinx.serialization |
| Persistence | DataStore Preferences + on-disk JSON forecast cache |
| Background | WorkManager |
| Build | Gradle Kotlin DSL, AGP 9.5.1 |
| SDK | `minSdk 26`, `compileSdk` / `targetSdk` 37 |

## 🛠 Build from source

**Requirements:** JDK 17+ and the Android SDK with platform 37 installed.

```bash
git clone https://github.com/PRINCE-lki/AetherWeather.git
cd AetherWeather
./gradlew assembleDebug
```

The debug APK is written to `app/build/outputs/apk/debug/app-debug.apk`. Install it with ADB:

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

> You can also open the project in Android Studio and press **Run**.

### Release builds

`app/build.gradle.kts` currently signs the `release` variant with the **debug key** so it installs
anywhere without extra setup. Before publishing to a store, switch to your own keystore and keep it
out of version control (`*.jks` is already in `.gitignore`):

```kotlin
signingConfigs {
    create("release") {
        storeFile = file("keystore.jks")
        storePassword = System.getenv("KEYSTORE_PASSWORD")
        keyAlias = System.getenv("KEY_ALIAS")
        keyPassword = System.getenv("KEY_PASSWORD")
    }
}
buildTypes {
    release {
        isMinifyEnabled = true
        // Create proguard-rules.pro in app/ before enabling minification
        proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        signingConfig = signingConfigs.getByName("release")
    }
}
```

## 🔐 Permissions

| Permission | Why | Required |
|---|---|---|
| `INTERNET`, `ACCESS_NETWORK_STATE` | Fetch forecasts and search cities | Yes |
| `ACCESS_COARSE_LOCATION`, `ACCESS_FINE_LOCATION` | Forecast for your current position | No |
| `POST_NOTIFICATIONS` | Six-hourly weather updates | No |

## 🕶 Privacy

Aether has no accounts, no ads, no analytics and no tracking SDKs. Your location is used on-device to
request a forecast and is sent nowhere except as coordinates in the Open-Meteo request. Settings and
favourites stay in local app storage. Apart from forecast and city-search requests to Open-Meteo,
the app makes no network requests.

## 🗂 Project structure

```
AetherWeather/
├── app/src/main/java/com/aether/weather/
│   ├── AetherApplication.kt      Application + dependency container
│   ├── MainActivity.kt           Edge-to-edge entry point, splash screen
│   ├── data/                     Open-Meteo service, mappers, cache, DataStore, location
│   ├── di/AppContainer.kt        Retrofit, OkHttp, repositories, scheduler
│   ├── domain/model/             Weather models, WMO codes, units
│   ├── notifications/            Channel, worker and scheduler
│   ├── ui/
│   │   ├── AppRoot.kt            Theme, navigation, permissions, snackbars
│   │   ├── components/           Glass surfaces, artwork, charts, bottom bar, skeletons
│   │   ├── home/                 Today screen + WeatherViewModel
│   │   ├── forecast/             Seven-day screen
│   │   ├── explore/              Search, favourites + ExploreViewModel
│   │   ├── details/              Atmospheric detail screen
│   │   ├── settings/             Preferences screen
│   │   └── theme/                Palettes, typography, shapes
│   └── util/                     Date, time and value formatters
├── app/src/main/res/             Resources, adaptive icon, bundled fonts
├── docs/                         Release notes and screenshots
└── gradle/libs.versions.toml     Version catalog
```

State flows one way: UI events call `WeatherViewModel`, which talks to a repository. The repository
serves fresh network data or a cached snapshot, and exposes an immutable `WeatherUiState` to Compose.

## 🙏 Data & attribution

Weather and geocoding data © [Open-Meteo](https://open-meteo.com), licensed under
[CC BY 4.0](https://creativecommons.org/licenses/by/4.0/). Aether is not affiliated with Open-Meteo.

Typography uses **Sora** and **Manrope**, licensed under the SIL Open Font License 1.1. The license
text ships with the app at `app/src/main/res/raw/ofl_license.txt`.

## 🤝 Contributing

Issues and pull requests are welcome. See [CONTRIBUTING.md](CONTRIBUTING.md) for the short version:
fork, branch, keep the existing architecture and style, run `./gradlew assembleDebug`, then open a PR.

## 👤 Author

**Developed by PRINCE LK** — [@PRINCE-lki](https://github.com/PRINCE-lki)

If you like the project, consider giving it a ⭐ — it helps others find it.

## 📄 License

Released under the [MIT License](LICENSE) © 2026 PRINCE LK.
