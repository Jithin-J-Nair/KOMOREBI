# KOMOREBI — Reference Spec (1.2.0 UI rebuild)

Written 2026-12-28 before rebuilding, per `reference_driven_builds` skill.
Sources actually viewed in full:
- Reference: `workspace/user/media_library/image/13457f261c44b4c1b201bdde67dfc206.webp`
  (3 panels: orange hero home / map+detail / events+e-card) and
  `58f9c67e595f930a28f753cffefaa9b7.webp` (home / detail-over-map / full map with floating cards).
- Failed 1.1.0 device screenshots: `Screenshot_20261228-233126/233128/233132_KOMOREBI_*.jpg`
  (cream background, serif titles, dark teal mountain art, green osmdroid hand pins,
  map strip under vertically-clipped outlined chips, outlined rectangular inputs,
  pink bottom-nav indicator pill). Every one of those traits is a FAIL below.

## Visual language (checkable)
- Background: soft warm grey `#F4F4F2`. Cards: white, 28dp radius, soft shadow, floating.
- Hero: vibrant orange-vermilion diagonal gradient (`#FF3D00 → #FF6A00 → #FF9E57 → #FFC08A`)
  with soft abstract light blobs. It is the dominant colour of Discover's top ~45%.
- Type: bold SANS everywhere (`FontFamily.SansSerif`), ExtraBold titles, tight tracking.
  NO serif anywhere (greeting, titles, cards, nav).
- Category tags: peach pill (`#F9C29B` fill, black semibold text) or translucent-white pill on art.
- Primary CTA: black pill (`#161616`), white bold text, ↗ arrow. Secondary actions:
  circular grey (`#EFEFEC`) or white icon buttons.
- Chips: white filled pills with a small icon, soft shadow; selected = black pill, white text.
  Wrapped with FlowRow or LazyRow + contentPadding — never clipped, never outlined rectangles.
- Inputs: filled pills (white / `#EFEFEC`, fully rounded, no outline, no rectangle).
- Metadata: small grey pin / clock icon + grey text rows.
- Bottom nav: white bar, grey inactive icon+label, BLACK active icon+label, NO indicator pill.
- Destination art: generated warm gradient art (orange/peach/rose/amber sky, pale sun disc,
  layered warm terracotta/rust hills). NO dark teal/green/ink mountain art, no light-ray stripes.

## Screen-by-screen
### Discover
1. Top ~45%: full-bleed orange-vermilion gradient hero, rounded bottom corners.
2. White bold sans greeting centred-ish: small "Welcome Back"-style line, then the
   traveller's name ExtraBold ~36sp white (reference: "Welcome Back / Willie Schulist"),
   season/date line under it. Circular white search button top-right.
3. Translucent white pill status bar overlapping the hero's lower area: orange count
   circle + "N trips in progress · M saved places" + chevron.
4. White summary card overlapping the hero bottom edge (28dp radius, soft shadow):
   bold featured title, grey clock metadata, 2-line description, divider, then
   black pill CTA + circular button.
5. Below: bold sans "Services" heading; white pill chips WITH icons, FlowRow-wrapped
   (Concierge, Living Atlas, Photography, Railways, Cultural Stories, Wallet, Search).
6. Editorial sections ("Discover by mood", seasonal, for-you, hidden, recent): large
   rounded (28dp) art cards, translucent pill tag top-left, white bold title over art;
   and/or white row cards (art thumb, peach pill, bold name, grey pin row).
   LazyRows carry horizontal contentPadding; titles maxLines + ellipsis.

### Explore (Living Japan Atlas)
1. FULL-SCREEN pale desaturated map: osmdroid MAPNIK tiles through a saturation≈0.12 +
   brightness-lift `ColorMatrixColorFilter` on `TilesOverlay` — map fills the screen,
   it is never a strip under a header.
2. Floating top bar over the map: circular white back button, bold sans title,
   white pill map/list toggle (selected side black circle).
3. Region chips (and category chips) as white pills floating over the map,
   LazyRow with contentPadding; selected = black pill.
4. Floating destination cards over the map bottom: white 28dp, soft shadow, art thumb
   left with rounded clip, peach category pill, bold sans name (1 line, ellipsis),
   grey pin + prefecture/region. Marker tap selects + scrolls to its card; card tap opens detail.
5. Custom orange dot markers with halo rings, generated Bitmap drawable in code
   (halo + white ring + orange core; selected = larger/black ring). The green default
   osmdroid hand pins must not exist. Small "© OpenStreetMap contributors" attribution.
6. List mode: same top bar/chips on `#F4F4F2`, same cards as a full-width list.

### Destination detail
Large rounded (32dp) warm art at top fading to white at its bottom edge; circular white
back button; peach pill; ExtraBold sans title; Japanese name grey; grey pin/clock
metadata rows (place, best season, verify-on-official-site note); black pill
"↗ Direction" CTA + circular grey icon buttons (save / share / more→trip picker);
story + plan + tags in a white 28dp card; nearby places as white row cards with distance pill.

### Trips / Saved / Profile / Search / Concierge / Wallet / Admin / Safety / Onboarding
`#F4F4F2` background, bold sans headings, white floating 28dp cards, pill filled inputs,
black pill CTAs, peach/white/black pill chips (FlowRow), grey metadata. Profile gets an
orange-gradient identity card (reference e-Card). Onboarding gets the orange hero +
overlapping white card. No outlined text fields, no outlined buttons, no FilterChip rectangles.

## Preserved (do not touch)
`data/` + `model/` logic and Room persistence, seed destinations, search/concierge/nearby
logic, trips/collections/wallet/admin CRUD, deep link, share/direction intents, reduced motion.

## Explicitly absent in 1.2.0 (grep-verifiable)
`FontFamily.Serif`, cream `#F5F1E8` page background, teal/forest hero palettes,
`OutlinedTextField`, `OutlinedButton`, `FilterChip`, `AssistChip`, default osmdroid marker
icon, pink nav indicator.

## Honest limits
Art is generated gradient art, not photography (no licensed photos bundled). Map tiles
need network. Visual match cannot be claimed from code alone — no emulator/device in this
environment; the user screenshot on a real phone is the check.
