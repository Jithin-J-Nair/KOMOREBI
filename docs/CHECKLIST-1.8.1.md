# KOMOREBI 1.8.1 design + animation checklist (2026-12-30)
Standing rule: always check alignment, theme, tabs, animation, creativity and everything; implement properly; each version 10x better.
Reference: Dribbble images supplied 2026-12-28 (pale map, floating white cards, orange halo, vermilion/orange hero, peach pills, black pill CTAs, minimal white bottom nav). No device/render proof in this environment; user phone (Galaxy Note9, Android 10) is visual proof. No fps claim without device measurement.

## Audit before build
- Alignment: 20dp gutter, 28dp cards, exact-height editorial cards, compact live cards, no ellipsis/maxLines in UI, bottom safe padding (1.8 tokens).
- Theme: light reference theme only; orange/peach/black palette.
- Tabs: keep-alive visited tabs, 220ms crossfade/slide, morph dot.
- Animation gaps found: press scale only 0.985 with no ripple; chips snap colour; CTA flat black, no shine; nav icon/label snap; search expand plain fade/slide; save has no burst/confirmation; hero light sweep only on generated art, not photo hero; sheets default; terrain idle loop recomposes at ~30Hz.

## 1.8.1 items
- Button press ripple + spring scale/lift (shared pressable, every button/chip/card): PASS (code; device proof pending)
- CTA shine sweep + arrow nudge on tap, gradient ink: PASS (code; device proof pending)
- Chip selection morph (animated colour, scale, expanding dot): PASS (code; device proof pending)
- Card entrance stagger + scroll reveals (Reveal spring, LazyRow/LazyColumn stagger): PASS (code; device proof pending)
- Hero parallax (existing, kept) + light sweep on photo hero + greeting reveal: PASS (code; device proof pending)
- Bottom nav indicator pill morph + icon lift/scale + label colour animation; directional tab slide: PASS (code; device proof pending)
- Sheet spring (explicit sheet state) + staggered sheet content: PASS (code; device proof pending)
- Map marker pulse (selected/GPS halo pulse frames, direct overlay mutation, no overlay rebuild) + pulse rings on search/GPS buttons: PASS (code; device proof pending)
- Search expand from button corner (scale/expand/fade): PASS (code; device proof pending)
- Favorite heart burst + save confirmation badge/toast: PASS (code; device proof pending)
- Loading shimmer (diagonal, staggered skeleton): PASS (code; device proof pending)
- Pull-to-refresh on Discover with custom indicator: PASS (code; device proof pending)
- Shared-element-style detail open (scale+fade+rise hero, parallax detail hero): PASS (code; device proof pending)
- Terrain idle motion gentler + slower loop: PASS (code; device proof pending)
- Reduced motion respected everywhere; graphicsLayer-only animation; no new infinite loops except small indicators.
- Honest gaps carried: Google Maps SDK base map BLOCKED (manifest key), ARCore BLOCKED (device verification), satellite terrain PARTIAL, live timetables BLOCKED (licensed), backend/dashboard skipped per user, Play publish needs user keystore/console, device smoothness/visual match unproven until user screenshots.
