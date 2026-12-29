# KOMOREBI implementation status

## Verified native foundation
- [x] Kotlin + Jetpack Compose Android application
- [x] Discover / Explore / Trips / Saved / Profile navigation
- [x] Editorial Discover and destination detail screens
- [x] Local destination search
- [x] Saved-place persistence via SharedPreferences
- [x] Local trip-name and destination-link persistence
- [x] MapLibre Native Explore map with OpenFreeMap style
- [x] Six curated destination point records with coordinates
- [x] GitHub Actions debug APK build and artifact upload workflow
- [x] Cinematic Discover hero with native Compose animation
- [x] Reduced-motion fallback for hero scale animation (development branch)
- [x] Testable destination search function and focused unit tests (development branch)
- [x] Local itinerary detail screen with add/remove curated destinations (development branch)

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
See [REPOSITORY_AUDIT.md](REPOSITORY_AUDIT.md) for the source-level feature matrix, risks and prioritized roadmap. Development work is isolated on `develop/production-foundation`; merge only after review and CI verification.

## Verification
The previous main-branch CI run built a debug APK and passed its unit-test task. The current development-branch changes must pass a new workflow run before they are considered verified. Emulator/device runtime and accessibility testing remain outstanding.
