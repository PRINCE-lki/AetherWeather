# Contributing to Aether Weather

Thanks for taking the time to improve Aether Weather, created and maintained by **PRINCE LK**.
Keep it small, focused and in the same style as the surrounding code.

## Before you start

- Open an issue for anything larger than a bug fix so we can agree on the approach first.
- One topic per pull request. Keep diffs reviewable.
- Never commit API keys, keystores, `local.properties` or build output.

## Set up

```bash
git clone https://github.com/PRINCE-lki/AetherWeather.git
cd AetherWeather
./gradlew assembleDebug
```

You need JDK 17+ and Android SDK platform 37.

## Code guidelines

- Kotlin only, 4-space indentation, trailing commas, no wildcard imports.
- Keep the MVVM flow: UI → ViewModel → repository → data source. No network calls from composables.
- All user-visible strings belong in `strings.xml`; formatting helpers live in `util/`.
- Compose: stateless composables where practical, state hoisted, previews free of real network access.
- Respect reduce-motion for every animation and keep contrast readable on the glass surfaces.
- No new dependencies without a reason; prefer the platform and existing libraries.

## Before opening a PR

1. `./gradlew assembleDebug` passes with no warnings you introduced.
2. The app launches and the five screens still work on a clean install.
3. Rotate the device, toggle dark mode and airplane mode; nothing should crash or go blank.
4. Update `CHANGELOG.md` under **Unreleased** if behaviour changed.

## Commit messages

Use short imperative subjects, e.g. `Fix hourly strip overflow on narrow screens`. Reference issues
with `Fixes #12` in the body when relevant.

## Reporting bugs

Include the app version, Android version, device model, the exact steps and what you expected to
happen. A screenshot or screen recording helps a lot.
