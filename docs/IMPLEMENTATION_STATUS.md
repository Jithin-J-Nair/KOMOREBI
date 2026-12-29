# KOMOREBI Android implementation status

## First milestone
- [x] Native Android project foundation (Kotlin + Jetpack Compose)
- [x] Discover / Explore / Trips / Saved / Profile navigation
- [x] Editorial Discover home and destination detail
- [x] Local destination search
- [x] Saved places persisted on-device
- [x] Trip-name creation persisted on-device
- [x] GitHub Actions debug APK build workflow
- [ ] Verify latest Japan Atlas map revision builds and tests on GitHub
- [x] Verify initial Android foundation build and unit-test workflow
- [x] Cinematic Discover hero with slow native image drift and animated editorial reveal
- [x] Shared motion timing token for the hero entrance
- [ ] Replace remote demo imagery with licensed, attributed destination photography

## Not implemented yet
Production destination API and PostGIS backend, cloud accounts and sync, full itinerary editor, RAG-based AI concierge, admin CMS, verified transport/opening data, analytics, release signing and production security review.

Nothing in the unfinished list is represented as production-ready.


## Cinematic experience milestone (in progress)
- The Discover hero now uses a restrained 15-second image-scale drift, dark readability overlay, and a delayed fade/slide reveal.
- Motion is implemented with Jetpack Compose animation APIs; no React-only packages or additional animation framework was added to the native app.
- The hero remains a normal tappable destination entry point, and its save control remains available.
- This is a first focused motion pass, not a claim that every screen has been redesigned or that reduced-motion behavior has been fully audited.


## Japan Atlas milestone (in progress)
- Added MapLibre Native Android SDK and lifecycle-aware MapView hosting inside Jetpack Compose.
- Replaced the Explore destination list with a real pan/zoom vector map centered on Japan.
- Uses the OpenFreeMap Liberty style; map labels and roads are rendered from OpenStreetMap-derived vector tiles. Attribution is supplied by the map renderer and the UI also labels the provider.
- Added geographic GeoJSON point features for the six currently curated sample destinations and marker hit-testing.
- Added name/Japanese-name/region/category/description search and category filters that update the visible map markers.
- Added destination preview, detail navigation and an external Google Maps directions handoff.
- Current markers are a small editorial seed, not a nationwide destination database. No live transit, current-location tracking, offline map packs, turn-by-turn routing or server-side spatial search is claimed.
- OpenFreeMap is a public hosted service. Production deployment should evaluate self-hosting or a contracted provider, availability expectations, caching and attribution requirements.
