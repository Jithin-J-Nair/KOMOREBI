# KOMOREBI implementation status

## Verified native foundation
- [x] Kotlin + Jetpack Compose Android application
- [x] Discover / Explore / Trips / Saved / Profile navigation
- [x] Editorial Discover and destination detail screens
- [x] Discover and Explore search across English/Japanese names, region, category and description
- [x] Saved-place persistence via SharedPreferences
- [x] Local trip-name and destination-link persistence
- [x] Local itinerary detail screen with add/remove curated destinations
- [x] MapLibre Native Explore map with OpenFreeMap style
- [x] Six curated destination point records with coordinates
- [x] Cinematic Discover hero with native Compose animation
- [x] Reduced-motion fallback for hero scale animation
- [x] Testable destination search function and focused unit tests
- [x] GitHub Actions debug APK, unit test and Android Lint workflow

## Partial / prototype functionality
- Search is local to six bundled records; no nationwide index or server search.
- Saved destinations and trip data are device-local SharedPreferences values; no Room schema, cloud sync, conflict resolution or export.
- Itinerary editor currently supports a list of destinations only. Dates, day sections, activity scheduling, drag ordering, notes, budgets, routing, sharing and offline sync are not implemented.
- Map markers are not clustered. There is no live location, route overlay, offline map pack or in-app directions engine.
- Destination photography is illustrative remote imagery and is not licensed/verified for commercial use.
- Profile content is placeholder UI; settings are not functional.

## Not implemented
Backend, PostgreSQL/PostGIS, authentication, cloud synchronization, destination ingestion, verified nationwide content, admin CMS, AI/RAG concierge, weather and transport feeds, notifications, travel wallet, collaborative trips, safety center, analytics, production observability, release signing and Play Store submission.

## Latest development milestone
Work is isolated on `develop/production-foundation`, tracked in [PR #1](https://github.com/Jithin-J-Nair/KOMOREBI/pull/1). See [REPOSITORY_AUDIT.md](REPOSITORY_AUDIT.md) for the source-level feature matrix, risks and prioritized roadmap. Merge only after review and CI verification.

## Verification
- Development commit `d93a748`: Android unit tests, Android Lint and debug APK assembly passed in GitHub Actions.
- Development commit `1e45d59`: Android unit tests, Android Lint and debug APK assembly passed in GitHub Actions.
- Emulator/device runtime, offline behavior, accessibility and real network-failure testing remain outstanding.
