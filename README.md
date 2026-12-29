# KOMOREBI — Native Android

**Discover Japan Beyond the Ordinary.**

KOMOREBI is being built as a native Android travel discovery and journey-planning app.

## Current Android foundation

- Kotlin + Jetpack Compose (native Android; not a web wrapper).
- Five primary areas: Discover, Explore, Trips, Saved and Profile.
- Editorial Discover home and destination detail screen.
- Search across destination names, Japanese names, regions, categories and descriptions.
- Save / unsave destinations with on-device persistence.
- Create trip names with on-device persistence.
- GitHub Actions workflow that builds a debug APK and uploads it as an artifact.

## Build locally

Requirements: JDK 17, Android SDK 35 and Gradle 8.9.

```bash
gradle --no-daemon :app:assembleDebug
gradle --no-daemon :app:testDebugUnitTest
```

APK output: `app/build/outputs/apk/debug/app-debug.apk`.

## Download the debug APK from GitHub

1. Open the repository's **Actions** tab.
2. Select **Android debug APK**.
3. Open the latest successful run.
4. Download the `komorebi-debug-apk` artifact.

## Honest implementation status

This is the first Android foundation, not a production release. The initial destination list is a small editorial seed and images are fetched from Unsplash. Saved places and trip names are stored locally on the device.

Not implemented yet: live maps and routing, verified opening hours / transport data, production destination API, PostgreSQL/PostGIS, accounts and cloud sync, full itinerary editing, AI concierge, admin CMS, analytics, release signing and production security review. These are tracked in [docs/IMPLEMENTATION_STATUS.md](docs/IMPLEMENTATION_STATUS.md).

External imagery is illustrative and must be replaced with licensed, destination-verified photography and proper attribution before public release.
