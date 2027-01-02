# KOMOREBI 1.8.0 quality checklist (2026-12-30)
Standing rule: always check alignment, theme, tabs, animation, creativity and everything; implement properly; each version 10x better.
Reference: Dribbble images supplied 2026-12-28 (pale map, floating white cards, orange halo, vermilion/orange hero, peach pills, black pill CTAs, minimal white bottom nav). No device/render proof in this environment; user phone is visual proof.

## Audit
- Alignment: 20dp page gutter, 28dp cards, exact-height editorial cards, compact live cards, no ellipsis/maxLines in UI, bottom safe padding. 1.8 adds design tokens + Studio grid + selected-tab semantics/touch target.
- Theme: light reference theme only; stale Profile version 1.3.0 found and fixed to 1.8.0.
- Tabs: keep-alive visited tabs, 220ms crossfade/slide, morph dot; 1.8 keeps system, adds semantics.
- Animation: graphicsLayer, press compression, Reveal, reduced motion; no fps claim without device.
- Creativity: 1.8 Japan Studio hub (seasonal living home, weather-aware picks, photo missions, stamp rally, offline packs, transit official links, wallet/collab shortcuts).

## Items
- Google Maps SDK base map: BLOCKED. Dependency AAR reachable by curl, but Maps SDK needs a manifest API key; user's key is stored encrypted in-app for Places REST and cannot be injected into manifest meta-data at runtime. Shipping SDK with placeholder would show blank map. OSM base + Google Places data remains.
- ARCore: BLOCKED. Dependency AAR reachable, but proper ARCore session/plane rendering + device verification (Note9) cannot be proven here; sensor AR remains honestly labelled.
- Satellite terrain: PARTIAL. No licensed satellite tile source/key; 1.8 improves satellite-style colour/contour/texture treatment of SRTM mesh, not real satellite imagery.
- Full JP long text: PARTIAL. 1.8 adds long Japanese stories for 12 top destinations; other destinations keep JP summary + translated UI.
- Hut/camp enrichment: PASS where Google/OSM/Wikimedia data exists; exact fees/photos only where recorded.
- Transit: PARTIAL. Official operator links + guidance/estimates; live timetables BLOCKED (licensed feeds).
- Seasonal living home / weather-aware / photography / railways / culture / wallet / hidden / stamp rally / collaborative share / offline packs: PASS in Studio hub + existing screens.
- Backend/dashboard: skipped per user. Play publish: BLOCKED user keystore/console.
- Device smoothness/visual match: BLOCKED proof until user screenshots.
