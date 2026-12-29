# KOMOREBI — Native Android

**Discover Japan Beyond the Ordinary.**

KOMOREBI is a native Android travel discovery and early-stage itinerary-planning application.

## Current Android foundation

- Kotlin + Jetpack Compose + Material 3 (native Android, not a web wrapper).
- Five primary areas: Discover, Explore, Trips, Saved and Profile.
- Editorial Discover home and destination detail screen.
- Functional Discover and Explore search across English/Japanese names, regions, categories and descriptions.
- MapLibre Native map using OpenFreeMap's Liberty vector style.
- Six curated destination records with coordinates.
- Save / unsave destinations with on-device persistence.
- Create journeys and open a local itinerary editor to add or remove curated destinations.
- Discover hero motion respects the Android animator-enabled setting.
- GitHub Actions runs unit tests, Android Lint and debug APK assembly, then uploads the APK artifact.

## Build locally

Requirements: JDK 17, Android SDK 35 and Gradle 8.9.

```bash
gradle --no-daemon :app:testDebugUnitTest
gradle --no-daemon :app:lintDebug
gradle --no-daemon :app:assembleDebug
```

APK output: `app/build/outputs/apk/debug/app-debug.apk`.

## Download the debug APK from GitHub

1. Open the repository's **Actions** tab.
2. Select **Android quality and debug APK**.
3. Open the latest successful run for the development branch or main.
4. Download the `komorebi-debug-apk` artifact.

## Honest implementation status

This is an early native foundation, not a production release. The initial destination list is a small editorial seed. Destination photography is illustrative remote imagery and must be replaced with licensed, destination-verified assets and attribution before commercial publication. Saved places and itinerary data currently use local SharedPreferences storage.

Not implemented yet: nationwide verified destination coverage, production destination API, PostgreSQL/PostGIS, accounts and cloud sync, date-based/day-by-day itinerary planning, transport and route services, offline maps, AI concierge, admin CMS, analytics, production security review, release signing and Play Store submission. Profile preference rows are not yet functional.

See [docs/REPOSITORY_AUDIT.md](docs/REPOSITORY_AUDIT.md) for the source-level feature matrix, known risks and roadmap, and [docs/IMPLEMENTATION_STATUS.md](docs/IMPLEMENTATION_STATUS.md) for milestone tracking.

## Map data and attribution

The Explore map uses MapLibre Native Android and the OpenFreeMap Liberty vector style. Map data is OpenStreetMap-derived. Keep the renderer's attribution visible; OpenFreeMap's published attribution is "OpenFreeMap © OpenMapTiles Data from OpenStreetMap". See [OpenFreeMap's mobile quick start](https://openfreemap.org/quick_start/) and [MapLibre Native Android](https://github.com/maplibre/maplibre-native). The current six marker locations are curated app seed records, not a comprehensive Japan gazetteer.
