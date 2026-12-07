<div align="center">
  <img src="app/src/main/ic_launcher-playstore.png" width="128" height="128" alt="Project Asteria Logo">

  <h1>Project Asteria</h1>

  <img src="https://img.shields.io/badge/License-MIT-yellow.svg?style=for-the-badge" alt="License: MIT">
  <img src="https://img.shields.io/badge/F--Droid-Ready-blue.svg?style=for-the-badge" alt="F-Droid Ready">
  <img src="https://img.shields.io/badge/API-NASA-red.svg?style=for-the-badge" alt="NASA API">
  <img src="https://img.shields.io/badge/Min%20API-31-green.svg?style=for-the-badge" alt="Min API 31">
  <img src="https://img.shields.io/badge/dynamic/json?url=https%3A%2F%2Fgithub.com%2Fkitswas%2Ffdroid-metrics-dashboard%2Fraw%2Frefs%2Fheads%2Fmain%2Fprocessed%2Fmonthly%2Fspace.o4bit.projectasteria.foss.json&query=%24.total_downloads&logo=fdroid&label=Downloads%20last%20month&style=for-the-badge" alt="Downloads last month">
  <a href="https://discord.gg/ZRvqsPgMZ5"><img src="https://img.shields.io/discord/1553814965918367784?style=for-the-badge&logo=discord&logoColor=white&label=Discord&color=5865F2" alt="Discord Server"></a>

  <br>

  <a href="https://f-droid.org/packages/space.o4bit.projectasteria.foss">
    <img src="https://f-droid.org/badge/get-it-on.png" alt="Get it on F-Droid" height="80">
  </a>
</div>

A Free and Open Source (FOSS) Android application for space exploration using official NASA APIs.

## Screenshots

<p align="center">
  <img src="images/screenshot_apod_home.png" width="240" alt="APOD Home Screen">
  <img src="images/screenshot_space_news.png" width="240" alt="Space News Reader">
  <img src="images/screenshot_satellites_3d.png" width="240" alt="3D Satellites Globe">
</p>

<p align="center">
  <img src="images/screenshot_planet_db.png" width="240" alt="Celestial Objects Database">
  <img src="images/screenshot_launches.png" width="240" alt="Rocket Launches Tracker">
  <img src="images/screenshot_appearance_settings.png" width="240" alt="Appearance Settings & Cosmic Themes">
</p>

## Features

- **Astronomy Picture of the Day (APOD)** — daily NASA image with high-resolution support, explanations, video handling, and shareable content.
- **Space News Reader** — articles, blogs, and ISS mission reports with offline saved bookmarks, Home preview card, frosted floating search with collapsible filters, and searchable sources popup.
- **3D Satellites Tracker & Widgets** — interactive 3D Earth globe with real-time day/night lighting, orbiting stations/telescopes/weather satellites, spacecraft details, Open in Maps, and modular single-satellite home screen widgets.
- **Celestial Objects Database** — searchable catalog of over 1,200 planets, moons, stars, exoplanets, and deep-sky targets with frosted floating search and collapsible category filters.
- **Space Launch Tracker & Widget** — upcoming launch schedule with live countdowns, collapsible filters, launch reminders, pinned launches, and configurable home screen widgets.
- **Near-Earth Object (NEO) Tracking** — real-time asteroid data with miss-distance, velocity, and hazard classification.
- **Cosmic Customization & APOD History** — searchable past astronomy pictures with a date picker, frosted floating surfaces, customizable cosmic themes, Hyperdrive effects, and smooth animated backgrounds.
- **Flavor Separation (FOSS vs. Play)** — the F-Droid (`foss`) build is 100% telemetry-free with zero trackers or Google Play Services; the Google Play (`play`) build includes anonymous Firebase Analytics and Crashlytics only for stability and feature insights.

## Installation

1. Clone the repository:
   ```bash
   git clone https://github.com/O4bit/Project-Asteria.git
   ```
2. Open the project in Android Studio (Ladybug or newer recommended).
3. Sync Gradle and build the project.
4. Run the `app` module on a device or emulator running Android 12 (API 31) or higher.

> **F-Droid:** The app is distributed on F-Droid. Reproducible builds are configured via `app/build.gradle.kts`.


## Building

```bash
# Debug
./gradlew assembleDebug

# Release (requires signing config)
./gradlew assembleRelease

# Unit tests
./gradlew testDebugUnitTest

# Lint (with baseline — only new violations will fail the build)
./gradlew lintRelease
```

### Lint Baseline

The project maintains a `app/lint-baseline.xml` that captures all pre-existing lint warnings so that only **new** violations block the release build. When you fix existing warnings, regenerate the baseline with:

```bash
./gradlew updateLintBaseline
```

## Contributing

Contributions are welcome via GitHub Pull Requests.

1. Open an issue first for major changes.
2. Follow the Kotlin coding standards already in the project.
3. Add or update unit tests in `app/src/test/` for any business logic you change.
4. Run `./gradlew testDebugUnitTest lintRelease` before submitting your PR.
5. Do not introduce new dependencies that require non-free network services without a discussion.

## Security

To report a security vulnerability, please use [GitHub's private vulnerability reporting](https://github.com/O4bit/Project-Asteria/security/advisories/new).  
See [SECURITY.md](SECURITY.md) for the full disclosure policy.

## License

This project is licensed under the MIT License. See the [LICENSE](LICENSE) file for details.
