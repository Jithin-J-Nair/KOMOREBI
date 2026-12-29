# KOMOREBI repository audit

**Audit baseline:** `main` at `453d6d8886e6681b93543c95215fd1b9d503c83a`  
**Audit method:** GitHub repository tree and direct source inspection of the Android entry point, map integration, manifest, Gradle configuration, README, implementation status and Actions workflow.  
**Scope note:** This is a source-level audit. No physical-device/emulator runtime session or backend deployment is available from this repository inspection.

## Feature matrix

| Area | Status | Evidence / finding |
|---|---|---|
| Native Android foundation | IMPLEMENTED | Kotlin, Android Gradle Plugin, Jetpack Compose, Material 3 and Coil. |
| Primary navigation | IMPLEMENTED | Discover, Explore, Trips, Saved and Profile tabs. |
| Discover / destination detail | PARTIALLY IMPLEMENTED | Editorial UI and detail screen exist; image URLs are illustrative Unsplash assets, not destination-verified licensed media. |
| Destination search | IMPLEMENTED | Local filtering across English/Japanese names, region, category and description. Automated domain tests are being added in this milestone. |
| Explore map | PARTIALLY IMPLEMENTED | MapLibre Native with OpenFreeMap style and six curated point records. No clustering, live location, spatial API, route overlays or offline packs. |
| Map lifecycle / runtime behavior | UNVERIFIED | Lifecycle observer exists and CI compilation can validate API usage; device lifecycle, network failure and memory behavior still need emulator/device testing. |
| Saved places | PARTIALLY IMPLEMENTED | SharedPreferences persistence. No migration/versioning, cloud sync or conflict resolution. |
| Trips | PARTIALLY IMPLEMENTED | Trip names and destination links persist locally; prior UI lacked an itinerary detail/editor. This branch adds a local destination-list editor. Dates, day planning, ordering, notes, budgets, sharing and sync remain absent. |
| Profile / preferences | NOT IMPLEMENTED | Current screen is informational placeholder content; settings rows are not functional. |
| Authentication / account recovery | NOT IMPLEMENTED | No identity provider or session layer. |
| Backend / API | NOT IMPLEMENTED | No server module, API contract or deployment infrastructure in repository. |
| PostgreSQL / PostGIS | NOT IMPLEMENTED | No schema, migrations, spatial index or ingestion pipeline. |
| AI concierge / RAG | NOT IMPLEMENTED | No backend AI service, retrieval corpus, tool calling or evaluation suite. |
| Admin dashboard / CMS | NOT IMPLEMENTED | No web application or editorial API. |
| Notifications / weather / safety / wallet | NOT IMPLEMENTED | No integrations or verified data sources. |
| Accessibility / reduced motion | PARTIALLY IMPLEMENTED | Hero motion now respects Android's animator-enabled setting; full semantics, contrast, font scaling and touch-target audit remains. |
| Automated Android build | IMPLEMENTED | `.github/workflows/android-debug.yml` builds a debug APK and uploads it as an artifact. |
| Automated tests | PARTIALLY IMPLEMENTED | Existing repository had a unit-test task; this branch adds focused destination-search tests. Coverage remains limited. |
| Release readiness | NOT IMPLEMENTED | No release signing, privacy policy, Play listing, production environment or security review. |

## Defects and risks found

0. **Discover search behavior:** the Discover search field accepted text but originally left the editorial list unchanged. Fixed on this branch so search switches to filtered results and presents an explicit empty state.\n1. **Trip discoverability:** a journey row displayed its name and destination count but did not open an itinerary screen. Addressed on this branch with a local trip detail/editor view.
2. **Trip editing gap:** the existing model allowed adding a destination while creating a journey from a place detail, but there was no general add/remove workflow. Addressed for the current curated place set; no dates or day scheduling are claimed.
3. **Reduced-motion gap:** the hero used an infinite scale animation regardless of the Android animator setting. Addressed by disabling the scale animation when system animations are disabled.
4. **Search testability:** filtering was embedded in a composable. Extracted to a pure domain function so it can be unit tested.
5. **Local data limitations:** SharedPreferences string sets are a prototype persistence mechanism, not a durable itinerary database. Names are also used as part of the trip-place key, so schema migration to stable trip IDs is required before expanding trip functionality.
6. **Remote imagery:** destination image URLs are illustrative and are not verified as licensed or accurately depicting each named destination.
7. **Map dependency:** OpenFreeMap is a public hosted map service. Production reliability, caching, attribution and usage terms require a provider decision.
8. **External directions:** map directions are handed off to Google Maps with a web fallback; KOMOREBI does not calculate routes.
9. **Backend/security:** there are no server endpoints, authorization boundaries, secret-management design or data-retention controls to audit yet.

## Critical next milestones

1. Establish stable local domain models and a versioned persistence layer (Room), migrating existing saved IDs and trip names without data loss.
2. Expand itinerary editing to travel dates, day sections, notes, ordering and explicit schedule validation.
3. Introduce a typed destination repository/API boundary before connecting a backend.
4. Build the NestJS + PostgreSQL/PostGIS service, migrations, validation, authorization, rate limiting and API tests.
5. Create a source-attributed destination ingestion pipeline for the 47-prefecture coverage target.
6. Build the admin dashboard against the same API and verify published content reaches Android.
7. Add RAG/AI only after verified destination content and server-side policy controls exist.
8. Add device-level tests, accessibility checks, profiling, release signing and Play compliance work.

## Verification policy

- PASS means a named command or workflow actually completed successfully.
- FAIL means an executed check returned a failure.
- BLOCKED means a required credential, service or environment is unavailable.
- NOT TESTED means no execution evidence exists.

Do not infer runtime correctness from a successful compile. Do not describe the product as production-ready until the required functionality and release checks are complete.
