# Release checklist & acceptance status

## Acceptance (evidence-based)
| Item | Status | Evidence / note |
|---|---|---|
| Android project builds (debug) | PASS | assembleDebug OK, APK 16 MB |
| Unit tests pass | PASS | JUnitCore direct run: OK (5 tests). Gradle test executor crashed in sandbox |
| Release build (unsigned) | PASS | assembleRelease + bundleRelease OK, APK 1.3 MB, AAB 3.1 MB, aapt verified com.komorebi.japan v1.0.0 minSdk26 target35 |
| Onboarding / guest mode | PASS (code) | Onboarding flow, skip, guest default |
| Discover / Search / Detail / Save / Trips / Collections | PASS (code) | Compose screens, Room persistence |
| Explore map + attribution | PASS (code) | osmdroid MAPNIK, © OSM contributors shown |
| Concierge grounded in seed | PASS (test) | Logic.conciergeTrip + unit test |
| Admin-lite publish/unpublish | PASS (code) | local content manager |
| Safety official links | PASS (code) | JNTO/JMA/NHK links, no fake alerts |
| Emulator/device run | NOT TESTED | no emulator in build environment |
| Backend / server CMS / auth / RAG AI | BLOCKED | needs hosting, accounts, API keys |
| Push notifications, payments | BLOCKED | needs Firebase / Play merchant setup |
| Licensed photography / production tiles | BLOCKED | needs licences; generated art used |
| Signed AAB + Play submission | BLOCKED | needs your keystore + Play Console account |

## Before publishing
- [ ] Test on a real Android device (install debug APK), check map tiles, back navigation, dark theme
- [ ] Decide final applicationId (currently com.komorebi.japan) — cannot change after publishing
- [ ] Create upload keystore, configure signing, build signed AAB (`gradle bundleRelease`)
- [ ] Host privacy policy at a public URL; add support email; legal review
- [ ] Play Console: app creation, Data safety form (no data collected; OSM tile requests), content rating, target audience, ads declaration (none)
- [x] Store listing assets: icon 512×512 and feature graphic 1024×500 in `docs/store-assets/`
- [ ] ≥2 phone screenshots (take from the installed app on a real device)
- [ ] Internal testing track first; then closed/open testing; then production
- [ ] If map usage grows: switch to a tile provider with a commercial plan (OSM tile policy)
- [ ] Backend phase: NestJS + PostGIS, admin CMS + RBAC, auth, RAG concierge, FCM — separate project
