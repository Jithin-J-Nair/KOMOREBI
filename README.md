<div align="center">

# KOMOREBI

**Discover Japan Beyond the Ordinary.**

A native Android travel app for exploring all of Japan — 184 curated destinations across all 47 prefectures, live places near you, mountain terrain in 3D, and a Japan Studio with stamps, offline packs and transit links.

[![Kotlin](https://img.shields.io/badge/Kotlin-2.0-7F52FF?logo=kotlin&logoColor=white)](https://kotlinlang.org/)
[![Jetpack Compose](https://img.shields.io/badge/Jetpack_Compose-Material_3-4285F4?logo=jetpackcompose&logoColor=white)](https://developer.android.com/compose)
[![Android](https://img.shields.io/badge/Android-10%2B-3DDC84?logo=android&logoColor=white)](https://developer.android.com/)
[![Version](https://img.shields.io/badge/version-1.8.1-orange.svg)]()
[![License: MIT](https://img.shields.io/badge/License-MIT-green.svg)](LICENSE)

</div>

---

## What it does

- **Discover** — editorial home with vermilion-gradient hero, seasonal picks and hidden Japan
- **Explore** — pale full-screen OpenStreetMap with floating cards, orange halo markers, clustering and live search
- **184 curated destinations** — all 47 prefectures, deep stories, sub-places, legends, 915 licence-verified photos
- **Live places** — restaurants, hotels, izakaya, bars, shops, campsites near your GPS position, auto-refreshing, enriched with Google ratings, hours, phone, website and photos through your own Places API key
- **Mountain Terrain 3D** — real SRTM elevation mesh with snowline, contours, fog, camp and hut markers with detail pages
- **Japan Studio** — Today (weather-aware picks), Stamps rally, Offline region packs, Transit operator links, Create shortcuts
- **Trips & Saved** — collections and trip planning persisted on-device with Room
- **Motion everywhere** — spring buttons, staggered reveals, shared-element-style detail opens, reduced-motion respected
- **English / Japanese** toggle across the UI

## Tech stack

| Layer | Tools |
|---|---|
| Language | Kotlin |
| UI | Jetpack Compose, Material 3 |
| Persistence | Room |
| Maps | OpenStreetMap (osmdroid), live Overpass places |
| Places data | Google Places API (New), user-supplied key stored encrypted on-device |
| Terrain | AWS Terrarium SRTM tiles, custom Compose canvas mesh |
| Weather | Open-Meteo |
| Images | Wikimedia Commons, licence-verified (CC0 / PD / CC BY / CC BY-SA) |

## Build

Requirements: JDK 17, Android SDK 35.

```bash
git clone https://github.com/Jithin-J-Nair/KOMOREBI.git
cd KOMOREBI
./gradlew :app:assembleRelease
./gradlew :app:testDebugUnitTest
```

Open the project in Android Studio and let Gradle sync. The Google Places key is optional: paste your own key in the app under Profile to enable ratings, hours and Google photos. Never commit a key.

## Honest status

Version 1.8.1 is a working, installable app, not yet a Play Store release.

Known limits: base map is OpenStreetMap rather than Google Maps, AR is sensor-based rather than ARCore, train timetables link to official operators (licensed feeds), destination data is bundled rather than served by a backend, and Play publishing still needs an upload keystore and Play Console account. See [docs/PLAY_CHECKLIST.md](docs/PLAY_CHECKLIST.md).

## Author

**Jithin** — based in Japan.

[Portfolio](https://jithinjnair.com) · [GitHub](https://github.com/Jithin-J-Nair) · [LinkedIn](https://www.linkedin.com/in/jithin-j-nair/)

## License

[MIT](LICENSE)
