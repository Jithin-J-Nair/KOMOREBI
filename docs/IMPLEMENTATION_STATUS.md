# KOMOREBI Android implementation status

## First milestone
- [x] Native Android project foundation (Kotlin + Jetpack Compose)
- [x] Discover / Explore / Trips / Saved / Profile navigation
- [x] Editorial Discover home and destination detail
- [x] Local destination search
- [x] Saved places persisted on-device
- [x] Trip-name creation persisted on-device
- [x] GitHub Actions debug APK build workflow
- [ ] Verify latest cinematic UI revision builds and tests on GitHub
- [x] Verify initial Android foundation build and unit-test workflow
- [x] Cinematic Discover hero with slow native image drift and animated editorial reveal
- [x] Shared motion timing token for the hero entrance
- [ ] Replace remote demo imagery with licensed, attributed destination photography

## Not implemented yet
Live map SDK/routing, destination API, Postgres/PostGIS backend, cloud accounts and sync, full itinerary editor, RAG-based AI concierge, admin CMS, verified transport/opening data, analytics, release signing and production security review.

Nothing in the unfinished list is represented as production-ready.


## Cinematic experience milestone (in progress)
- The Discover hero now uses a restrained 15-second image-scale drift, dark readability overlay, and a delayed fade/slide reveal.
- Motion is implemented with Jetpack Compose animation APIs; no React-only packages or additional animation framework was added to the native app.
- The hero remains a normal tappable destination entry point, and its save control remains available.
- This is a first focused motion pass, not a claim that every screen has been redesigned or that reduced-motion behavior has been fully audited.
