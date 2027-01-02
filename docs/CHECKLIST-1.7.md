# KOMOREBI full prompt checklist (1.7.0, 2026-12-29)
Skip per user: backend, server admin dashboard.
PASS = implemented in app code; BLOCKED = needs key/licence/account/device proof.
- Native Android Kotlin/Compose, 5 tabs Discover/Explore/Trips/Saved/Profile: PASS
- Reference design (orange hero, floating white cards, pale map, peach pills, black CTA): PASS
- Onboarding, search, detail, save/collections, trips, concierge rules-based: PASS
- Whole-Japan live places (OSM Overpass, 18 categories, clustering, pagination): PASS (completeness = OSM)
- Restaurants/izakaya/drinks/hotels/shopping/electronics/bars/clubs/sports/adventure: PASS live categories
- Curated destinations 184, 47 prefectures, hidden, hiking incl Fuji: PASS
- Deep details story/legend/secret/photo/bring/avoid/wildlife/camping/emergency: PASS
- History super short 3 bullets + expand, complete sentences: PASS
- Images: 184 bundled + 915 gallery, free licence only, attribution: PASS
- Image-location audit: 184 mains checked by filename/title; 6 weak replaced
  (dejima, goshikinuma, hagi, ibusuki-onsen, taketomi, amakusa); rest matched
  incl Japanese-title files verified by subject. Gallery 915 from Commons
  category search per destination. No Google Images/copyrighted photos: PASS
- GPS button, blue dot, accuracy, follow, nearby: PASS (device check pending)
- Map search button + expanding bar, curated/Nominatim/Google, recent, fly-to pin: PASS
- Smooth transitions: keep-alive tabs, 220ms single easing, no scale, cached
  markers/images, signature-guarded map overlays: PASS code; fps BLOCKED (no device)
- No truncation: grep maxLines/Ellipsis = 0 in UI; wrap + auto height: PASS
- AR Explorer sensor-based camera+compass: PASS; ARCore: BLOCKED (not integrated)
- Weather Open-Meteo auto/manual refresh 60s: PASS
- Offline trip pack, local notifications, transport guidance, taxi card: PASS
- Collaborative trips share/import code local: PASS; server sync BLOCKED (backend skipped)
- 3D terrain 97x97 SRTM mesh, adaptive step, hillshade/AO/snow/water/forest
  noise/clouds/camp labels, rotate/zoom inertia: PASS; satellite imagery BLOCKED (licence/key)
- Localization EN/JP UI + details headings + JP summaries: PASS; full long-text JP BLOCKED (partial)
- Parallax hero (graphicsLayer, no recompose), motion system, reduced motion: PASS
- Train/bus/route/route map: guidance + OSRM road routes PASS; live timetables BLOCKED (licensed feeds)
- Hotel/POI details: all OSM tags, hours/phone/website/stars/rooms/fee: PASS where recorded
- Google Places ratings/hours/phone/website/photos/price level: PASS code, BLOCKED until user key
- Google Maps SDK as base map: BLOCKED (key + SDK dependency offline)
- Price amounts: never fabricated; price level / OSM fee only: PASS
- Currency, phrases, safety, accessibility, export/delete, help/legal: PASS
- Play publish: BLOCKED (user upload keystore + Play Console)
- Backend/dashboard/accounts/payments/FCM: BLOCKED/skipped per user
- Device smoothness/install: BLOCKED proof (user phone screenshots are the check)
