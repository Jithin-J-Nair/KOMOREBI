package com.komorebi.japan.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import kotlin.math.*

/**
 * Live open-data layer (1.4). Sources, all keyless unless the user adds a key:
 *  - OpenStreetMap Overpass API: POIs (restaurants, bars, clubs, shopping,
 *    electronics, hotels, stations, toilets, parking, viewpoints, campsites…)
 *    with opening_hours / phone / website / address tags when mappers added them.
 *  - Nominatim: place search.  - Open-Meteo: weather + elevation grid.
 *  - OSRM: road routes (in Net.kt).  - Google Places: ONLY with the user's own
 *    API key from Settings (ratings/hours are licence-restricted, never scraped).
 * Missing fields stay empty and the UI prints "Not listed in open data" —
 * hours, prices, ratings and timetables are never fabricated.
 */
data class Poi(
    val id: String, val name: String, val kind: String, val category: String,
    val lat: Double, val lon: Double, val distanceM: Double,
    val openingHours: String = "", val phone: String = "", val website: String = "",
    val address: String = "", val cuisine: String = "", val fee: String = "",
    val charge: String = "", val operator: String = "", val wheelchair: String = "",
    val rating: Double? = null, val ratingCount: Int? = null, val source: String = "OpenStreetMap",
    val stars: String = "", val brand: String = "", val tags: Map<String, String> = emptyMap()
)

object Live {
    /** Explore live categories -> Overpass tag filters. */
    val categories: Map<String, List<String>> = linkedMapOf(
        "Eat" to listOf("amenity~\"restaurant|cafe|fast_food|food_court|ice_cream|bakery|bbq\"",
            "shop~\"bakery|confectionery|deli|seafood|butcher\"", "craft~\"brewery|distillery\""),
        "Izakaya & Drinks" to listOf("amenity~\"bar|pub|nightclub|biergarten|karaoke_box\"",
            "amenity=\"restaurant\"][cuisine~\"izakaya|yakitori|sake\"", "shop~\"alcohol|wine|beverages\""),
        "Top Hotels" to listOf("tourism~\"hotel|resort\""),
        "Stay" to listOf("tourism~\"hotel|hostel|guest_house|ryokan|apartment|motel|chalet|alpine_hut|wilderness_hut\""),
        "Shopping" to listOf("shop"),
        "Electronics" to listOf("shop~\"electronics|computer|mobile_phone|hifi|camera|video_games|anime|appliance\""),
        "Onsen & Spa" to listOf("amenity~\"public_bath|spa\"", "natural=\"hot_spring\"",
            "leisure~\"sauna|spa\"", "tourism=\"onsen\""),
        "Sightseeing" to listOf("tourism~\"attraction|viewpoint|museum|gallery|zoo|aquarium|theme_park|artwork|information\"",
            "historic", "man_made~\"lighthouse|tower|bridge|observatory|windmill|water_wheel\""),
        "Adventure & Sports" to listOf("leisure~\"sports_centre|stadium|pitch|golf_course|swimming_pool|water_park|marina|fishing|horse_riding|ice_rink|skateboard_park\"",
            "sport", "tourism~\"theme_park|zoo\"", "natural~\"peak|cliff|cave_entrance|beach\""),
        "Transport" to listOf("railway~\"station|halt|tram_stop|subway_entrance\"",
            "amenity~\"bus_station|taxi|ferry_terminal|bicycle_rental|car_rental|parking|charging_station|fuel\"",
            "public_transport", "aerialway", "aeroway~\"aerodrome|terminal\"", "highway=\"bus_stop\""),
        "Nature" to listOf("tourism~\"viewpoint|camp_site|picnic_site|attraction\"",
            "natural", "leisure~\"park|garden|nature_reserve|common|dog_park\"",
            "waterway=\"waterfall\"", "boundary=\"national_park|protected_area\""),
        "Culture & History" to listOf("tourism~\"museum|gallery|zoo|aquarium|theme_park\"",
            "amenity~\"place_of_worship|theatre|cinema|library|arts_centre|community_centre|townhall\"",
            "historic", "religion", "building~\"shrine|temple|church|mosque|castle\""),
        "Services" to listOf("amenity~\"toilets|parking|post_office|bank|atm|bureau_de_change|police|fire_station|drinking_water|shower|laundry|post_box|telephone|recycling|vending_machine|marketplace\"",
            "office", "craft", "emergency"),
        "Health" to listOf("amenity~\"hospital|clinic|pharmacy|dentist|doctors|veterinary|nursing_home\"",
            "healthcare"),
        "Education" to listOf("amenity~\"school|university|college|kindergarten|library|language_school|music_school|driving_school|research_institute\"",
            "education"),
        "Work & Offices" to listOf("office", "craft", "industrial", "man_made~\"works|factory\""),
        "Camping" to listOf("tourism~\"camp_site|caravan_site|wilderness_hut|alpine_hut\""),
        "Everything" to listOf("amenity", "shop", "tourism", "leisure", "historic",
            "natural~\"peak|waterfall|beach|hot_spring|cave_entrance|spring\"", "office", "craft",
            "healthcare", "sport", "man_made", "railway~\"station|halt\"", "public_transport=\"station\"")
    )

    private suspend fun request(url: String, postBody: String? = null,
                                contentType: String = "application/x-www-form-urlencoded",
                                headers: Map<String, String> = emptyMap()): String? =
        withContext(Dispatchers.IO) {
            runCatching {
                val c = URL(url).openConnection() as HttpURLConnection
                c.connectTimeout = 10000; c.readTimeout = 30000
                c.setRequestProperty("User-Agent", "KOMOREBI/1.6.1 (Android; Japan tourism)")
                headers.forEach { (k, v) -> c.setRequestProperty(k, v) }
                if (postBody != null) {
                    c.requestMethod = "POST"; c.doOutput = true
                    c.setRequestProperty("Content-Type", contentType)
                    c.outputStream.use { it.write(postBody.toByteArray()) }
                }
                if (c.responseCode !in 200..299) null
                else c.inputStream.bufferedReader().use { it.readText() }
            }.getOrNull()
        }

    fun haversineM(aLat: Double, aLon: Double, bLat: Double, bLon: Double): Double {
        val r = 6371000.0; val dLat = Math.toRadians(bLat - aLat); val dLon = Math.toRadians(bLon - aLon)
        val h = sin(dLat / 2).pow(2) + cos(Math.toRadians(aLat)) * cos(Math.toRadians(bLat)) * sin(dLon / 2).pow(2)
        return 2 * r * asin(sqrt(h))
    }

    /** Live POIs around a point from Overpass. Null = network/server failure (UI shows error). */
    suspend fun pois(category: String, lat: Double, lon: Double, radiusM: Int = 10000,
                     limit: Int = 120): List<Poi>? {
        val filters = categories[category] ?: return emptyList()
        val cacheKey = PoiCache.key(category, lat, lon, radiusM)
        PoiCache.get(cacheKey)?.let { return it }
        val parts = filters.joinToString("") { f ->
            "node[$f](around:$radiusM,$lat,$lon);way[$f](around:$radiusM,$lat,$lon);relation[$f](around:$radiusM,$lat,$lon);" }
        val q = "[out:json][timeout:60];($parts);out center ${limit * 3};"
        val body = "data=" + URLEncoder.encode(q, "UTF-8")
        val s = listOf("https://overpass-api.de/api/interpreter",
            "https://overpass.kumi.systems/api/interpreter",
            "https://overpass.private.coffee/api/interpreter",
            "https://maps.mail.ru/osm/tools/overpass/api/interpreter")
            .firstNotNullOfOrNull { request(it, body) } ?: return null
        return runCatching {
            val els = JSONObject(s).optJSONArray("elements") ?: return@runCatching emptyList()
            val out = mutableListOf<Poi>()
            for (i in 0 until els.length()) {
                val e = els.getJSONObject(i); val tags = e.optJSONObject("tags") ?: continue
                val name = tags.optString("name:en").ifBlank { tags.optString("name") }
                if (name.isBlank()) continue
                val center = e.optJSONObject("center")
                val pLat = if (e.has("lat")) e.getDouble("lat") else center?.optDouble("lat") ?: continue
                val pLon = if (e.has("lon")) e.getDouble("lon") else center?.optDouble("lon") ?: continue
                val kind = listOf("amenity", "shop", "tourism", "leisure", "natural", "railway", "historic",
                    "sport", "office", "craft", "healthcare", "man_made", "public_transport", "emergency")
                    .firstNotNullOfOrNull { k -> tags.optString(k).takeIf { it.isNotBlank() } } ?: category
                val addr = listOf(tags.optString("addr:full"),
                    listOf(tags.optString("addr:city"), tags.optString("addr:suburb"),
                        tags.optString("addr:street"), tags.optString("addr:housenumber"))
                        .filter { it.isNotBlank() }.joinToString(" "))
                    .firstOrNull { it.isNotBlank() } ?: ""
                out += Poi(
                    id = "osm-${e.optString("type")}-${e.optLong("id")}", name = name,
                    kind = kind.replace('_', ' '), category = category, lat = pLat, lon = pLon,
                    distanceM = haversineM(lat, lon, pLat, pLon),
                    openingHours = tags.optString("opening_hours"),
                    phone = tags.optString("phone").ifBlank { tags.optString("contact:phone") },
                    website = tags.optString("website").ifBlank { tags.optString("contact:website") },
                    address = addr, cuisine = tags.optString("cuisine").replace(';', ','),
                    fee = tags.optString("fee"), charge = tags.optString("charge"),
                    operator = tags.optString("operator"),
                    wheelchair = tags.optString("wheelchair"),
                    stars = tags.optString("stars"), brand = tags.optString("brand"),
                    tags = tags.keys().asSequence().associateWith { tags.optString(it) }
                        .filterValues { it.isNotBlank() })
            }
            if (category == "Top Hotels") out += TopHotels.near(lat, lon, radiusM)
            out.distinctBy { it.id }
                .sortedWith(if (category == "Top Hotels")
                    compareByDescending<Poi> { it.stars.toDoubleOrNull() ?: 0.0 }.thenBy { it.distanceM }
                    else compareBy { it.distanceM }).take(limit).also { if (it.isNotEmpty()) PoiCache.put(cacheKey, it) }
        }.getOrNull()
    }

    /** POIs with auto-widening radius: start -> 10km -> 25km until non-empty.
     *  Returns (places, radiusUsedM); null only if every attempt failed. */
    suspend fun poisExpanding(category: String, lat: Double, lon: Double,
                              startRadiusM: Int = 5000, limit: Int = 120): Pair<List<Poi>, Int>? {
        val radii = listOf(startRadiusM, 10000, 25000).filter { it >= startRadiusM }.distinct()
        var sawEmpty = false
        for (r in radii) {
            val res = pois(category, lat, lon, r, limit)
            if (res == null) continue
            if (res.isNotEmpty()) return res to r
            sawEmpty = true
        }
        return if (sawEmpty) emptyList<Poi>() to radii.last() else null
    }

    /** Nominatim place search (Japan). Returns name to lat/lon. */
    suspend fun searchPlace(query: String): List<Pair<String, Pair<Double, Double>>> {
        val url = "https://nominatim.openstreetmap.org/search?format=jsonv2&limit=8&countrycodes=jp&q=" +
            URLEncoder.encode(query, "UTF-8")
        val s = request(url) ?: return emptyList()
        return runCatching {
            val a = org.json.JSONArray(s)
            List(a.length()) { i -> val o = a.getJSONObject(i)
                o.optString("display_name") to (o.getDouble("lat") to o.getDouble("lon")) }
        }.getOrDefault(emptyList())
    }

    private val elevCache = mutableMapOf<String, List<Double>>()
    /** Elevation grid (metres), row-major north->south.
     *  Primary: AWS Terrarium terrain tiles (SRTM-derived, keyless, one tile
     *  fetch). Fallback: Open-Meteo elevation chunked one row per request —
     *  a single 21x21 URL is ~8.4k chars and answers 414, and its free quota
     *  429s; both were root causes of the 1.4 mesh not loading. */
    suspend fun elevationGrid(lat: Double, lon: Double, spanKm: Double = 14.0,
                              n: Int = 21): List<Double>? {
        val key = "%.4f|%.4f|$spanKm|$n".format(lat, lon)
        elevCache[key]?.let { return it }
        val dLat = spanKm / 2 / 111.0; val dLon = spanKm / 2 / (111.0 * cos(Math.toRadians(lat)))
        val pts = mutableListOf<Pair<Double, Double>>()
        for (r in 0 until n) for (c in 0 until n)
            pts += (lat + dLat - 2 * dLat * r / (n - 1)) to (lon - dLon + 2 * dLon * c / (n - 1))
        terrariumGrid(pts)?.let { elevCache[key] = it; return it }
        val out = mutableListOf<Double>()
        for (r in 0 until n) {
            val row = pts.subList(r * n, (r + 1) * n)
            val url = "https://api.open-meteo.com/v1/elevation?latitude=" +
                row.joinToString(",") { "%.5f".format(it.first) } + "&longitude=" +
                row.joinToString(",") { "%.5f".format(it.second) }
            var vals: List<Double>? = null
            repeat(2) { if (vals == null) {
                vals = request(url)?.let { resp -> runCatching {
                    val a = JSONObject(resp).getJSONArray("elevation")
                    List(a.length()) { i -> a.getDouble(i) }.takeIf { it.size == n }
                }.getOrNull() }
                if (vals == null) kotlinx.coroutines.delay(600)
            } }
            out += vals ?: return null
        }
        return out.takeIf { it.size == n * n }?.also { elevCache[key] = it }
    }

    /** Sample AWS Terrarium tiles: elevation = R*256 + G + B/256 - 32768. */
    private suspend fun terrariumGrid(pts: List<Pair<Double, Double>>): List<Double>? =
        withContext(Dispatchers.IO) {
            runCatching {
                val z = 12; val scale = (1 shl z).toDouble()
                fun tileXY(lat: Double, lon: Double): Pair<Double, Double> {
                    val x = (lon + 180.0) / 360.0 * scale
                    val latR = Math.toRadians(lat)
                    val y = (1 - ln(tan(latR) + 1 / cos(latR)) / PI) / 2 * scale
                    return x to y
                }
                val tiles = mutableMapOf<Pair<Int, Int>, android.graphics.Bitmap?>()
                fun tile(tx: Int, ty: Int): android.graphics.Bitmap? = tiles.getOrPut(tx to ty) {
                    runCatching {
                        val c = URL("https://s3.amazonaws.com/elevation-tiles-prod/terrarium/$z/$tx/$ty.png")
                            .openConnection() as HttpURLConnection
                        c.connectTimeout = 8000; c.readTimeout = 15000
                        c.setRequestProperty("User-Agent", "KOMOREBI/1.6.1 (Android)")
                        if (c.responseCode !in 200..299) null
                        else c.inputStream.use { android.graphics.BitmapFactory.decodeStream(it) }
                    }.getOrNull()
                }
                fun elevAt(la: Double, lo: Double): Double? {
                    val (fx, fy) = tileXY(la, lo)
                    // Bilinear interpolation in tile-pixel space (smooth mesh,
                    // Three.js heightmap-style) instead of nearest-pixel steps.
                    val gx = fx * 256.0; val gy = fy * 256.0
                    fun sample(px: Int, py: Int): Double? {
                        val tx = floor(px / 256.0).toInt(); val ty = floor(py / 256.0).toInt()
                        val bmp = tile(tx, ty) ?: return null
                        val col = bmp.getPixel(px - tx * 256, py - ty * 256)
                        return android.graphics.Color.red(col) * 256.0 +
                            android.graphics.Color.green(col) +
                            android.graphics.Color.blue(col) / 256.0 - 32768.0
                    }
                    val x0 = floor(gx).toInt(); val y0 = floor(gy).toInt()
                    val dx = gx - x0; val dy = gy - y0
                    val a = sample(x0, y0) ?: return null; val b = sample(x0 + 1, y0) ?: return null
                    val c = sample(x0, y0 + 1) ?: return null; val d = sample(x0 + 1, y0 + 1) ?: return null
                    return a * (1 - dx) * (1 - dy) + b * dx * (1 - dy) + c * (1 - dx) * dy + d * dx * dy
                }
                val out = pts.map { (la, lo) -> elevAt(la, lo) ?: return@runCatching null }
                out.takeIf { it.size == pts.size && it.max() > it.min() }
            }.getOrNull()
        }

    // ---- Google Places API (New) — user's own key only ----
    // Legacy Places endpoints cannot be enabled on new Google Cloud projects
    // (legacy since 2025-03-01), so all calls use places.googleapis.com/v1
    // with X-Goog-Api-Key + X-Goog-FieldMask. The key is never logged or
    // hardcoded; it comes from encrypted on-device prefs. Field masks ask
    // only for fields the UI shows; rating/userRatingCount/opening hours are
    // Enterprise-tier fields, kept because the user explicitly wants
    // ratings/hours (billed at the highest SKU in the mask).
    private const val GOOGLE_SEARCH_MASK =
        "places.id,places.displayName,places.location,places.shortFormattedAddress," +
        "places.formattedAddress,places.rating,places.userRatingCount," +
        "places.primaryType,places.types,places.currentOpeningHours," +
        "places.regularOpeningHours,places.nationalPhoneNumber," +
        "places.internationalPhoneNumber,places.websiteUri,places.priceLevel,places.photos"
    private const val GOOGLE_DETAILS_MASK =
        "id,displayName,rating,userRatingCount,currentOpeningHours,regularOpeningHours," +
        "nationalPhoneNumber,internationalPhoneNumber,websiteUri," +
        "formattedAddress,photos,priceLevel"

    private fun googleHeaders(key: String, fieldMask: String) = mapOf(
        "X-Goog-Api-Key" to key, "X-Goog-FieldMask" to fieldMask)

    /** Parse a Places API (New) search response. Null = API/error response,
     *  empty list = zero results. */
    private fun parseGooglePlaces(body: String, fromLat: Double?, fromLon: Double?): List<Poi>? =
        runCatching {
            val o = JSONObject(body)
            if (o.has("error")) return@runCatching null
            val a = o.optJSONArray("places") ?: return@runCatching emptyList()
            (0 until a.length()).mapNotNull { i ->
                val r = a.optJSONObject(i) ?: return@mapNotNull null
                val id = r.optString("id"); val loc = r.optJSONObject("location")
                val name = r.optJSONObject("displayName")?.optString("text") ?: ""
                if (id.isBlank() || loc == null || name.isBlank()) return@mapNotNull null
                val pLat = loc.optDouble("latitude", Double.NaN)
                val pLon = loc.optDouble("longitude", Double.NaN)
                if (pLat.isNaN() || pLon.isNaN()) return@mapNotNull null
                val kind = r.optString("primaryType").ifBlank {
                    r.optJSONArray("types")?.optString(0) ?: "" }.ifBlank { "place" }
                Poi(id = "g-$id", name = name, kind = kind.replace('_', ' '),
                    category = "Google Places", lat = pLat, lon = pLon,
                    distanceM = if (fromLat != null && fromLon != null)
                        haversineM(fromLat, fromLon, pLat, pLon) else 0.0,
                    openingHours = r.optJSONObject("regularOpeningHours")
                        ?.optJSONArray("weekdayDescriptions")
                        ?.let { a -> List(a.length()) { a.optString(it) }
                            .filter { it.isNotBlank() }.joinToString(" · ") }
                        ?.ifBlank { null }
                        ?: if (r.optJSONObject("currentOpeningHours")
                            ?.optBoolean("openNow") == true) "Open now (Google)" else "",
                    phone = r.optString("nationalPhoneNumber")
                        .ifBlank { r.optString("internationalPhoneNumber") },
                    website = r.optString("websiteUri"),
                    address = r.optString("shortFormattedAddress")
                        .ifBlank { r.optString("formattedAddress") },
                    rating = if (r.has("rating")) r.optDouble("rating") else null,
                    ratingCount = if (r.has("userRatingCount"))
                        r.optInt("userRatingCount") else null,
                    source = "Google Places (your API key)",
                    tags = mapOf(
                        "price_level" to when (r.optString("priceLevel")) {
                            "PRICE_LEVEL_FREE" -> "0"; "PRICE_LEVEL_INEXPENSIVE" -> "1"
                            "PRICE_LEVEL_MODERATE" -> "2"; "PRICE_LEVEL_EXPENSIVE" -> "3"
                            "PRICE_LEVEL_VERY_EXPENSIVE" -> "4"; else -> "" },
                        "google_photo_ref" to (r.optJSONArray("photos")
                            ?.optJSONObject(0)?.optString("name") ?: ""),
                        "google_photo_attribution" to (r.optJSONArray("photos")
                            ?.optJSONObject(0)?.optJSONArray("authorAttributions")
                            ?.optJSONObject(0)?.optString("displayName") ?: ""),
                        "open_now" to (r.optJSONObject("currentOpeningHours")
                            ?.let { if (it.has("openNow")) it.optBoolean("openNow").toString() else "" } ?: "")
                    ).filterValues { it.isNotBlank() })
            }
        }.getOrNull()

    /** Text Search biased to a point: enrich an OSM POI by name+coords. */
    suspend fun googleTextSearchNear(key: String, query: String,
                                     lat: Double, lon: Double): List<Poi>? {
        if (key.isBlank() || query.isBlank()) return null
        val body = JSONObject().put("textQuery", query.trim())
            .put("regionCode", "JP").put("pageSize", 5)
            .put("locationBias", JSONObject().put("circle", JSONObject()
                .put("center", JSONObject().put("latitude", lat)
                    .put("longitude", lon))
                .put("radius", 3000.0))).toString()
        val r = request("https://places.googleapis.com/v1/places:searchText", body,
            contentType = "application/json",
            headers = googleHeaders(key, GOOGLE_SEARCH_MASK)) ?: return null
        return parseGooglePlaces(r, lat, lon)
    }

    /** Optional Places API (New) Text Search (user key) — pinned on OSM map.
     *  Google Maps scraping is prohibited and never done. */
    suspend fun googleTextSearch(key: String, query: String): List<Poi>? {
        if (key.isBlank() || query.isBlank()) return null
        val body = JSONObject().put("textQuery", query.trim())
            .put("regionCode", "JP").put("pageSize", 20).toString()
        val s = request("https://places.googleapis.com/v1/places:searchText", body,
            contentType = "application/json",
            headers = googleHeaders(key, GOOGLE_SEARCH_MASK)) ?: return null
        return parseGooglePlaces(s, null, null)
    }

    /**
     * Optional Places API (New) Nearby Search (user's own key only).
     * Ratings/hours from Google are licence-restricted; KOMOREBI never
     * scrapes them. With a key, returns rated POIs near the point; without,
     * returns null and UI explains how to enable. Nearby Search (New) has no
     * free-text keyword, so known keywords map to includedTypes; an unknown
     * keyword is dropped rather than sent as an invalid type.
     */
    suspend fun googlePlaces(key: String, lat: Double, lon: Double,
                             radiusM: Int = 2500, keyword: String = ""): List<Poi>? {
        if (key.isBlank()) return null
        val typeByKeyword = mapOf(
            "restaurant" to "restaurant", "cafe" to "cafe", "coffee" to "cafe",
            "bar" to "bar", "izakaya" to "bar", "hotel" to "hotel",
            "lodging" to "lodging", "shopping" to "shopping_mall",
            "museum" to "museum", "park" to "park", "spa" to "spa",
            "pharmacy" to "pharmacy", "hospital" to "hospital",
            "station" to "train_station", "bakery" to "bakery",
            "nightclub" to "night_club", "supermarket" to "supermarket",
            "attraction" to "tourist_attraction")
        val body = JSONObject()
            .put("maxResultCount", 20)
            .put("rankPreference", "DISTANCE")
            .put("locationRestriction", JSONObject().put("circle", JSONObject()
                .put("center", JSONObject().put("latitude", lat).put("longitude", lon))
                .put("radius", radiusM.coerceIn(1, 50000).toDouble())))
        typeByKeyword[keyword.trim().lowercase()]?.let {
            body.put("includedTypes", org.json.JSONArray().put(it)) }
        val s = request("https://places.googleapis.com/v1/places:searchNearby",
            body.toString(), contentType = "application/json",
            headers = googleHeaders(key, GOOGLE_SEARCH_MASK)) ?: return null
        return parseGooglePlaces(s, lat, lon)?.sortedBy { it.distanceM }
    }

    /** Places API (New) Place Details (user key): rating, hours, phone,
     *  website, photo resource name (places/{id}/photos/{ref}). */
    suspend fun googleDetails(key: String, poi: Poi): Poi? {
        if (key.isBlank() || !poi.id.startsWith("g-")) return null
        val url = "https://places.googleapis.com/v1/places/" +
            URLEncoder.encode(poi.id.removePrefix("g-"), "UTF-8")
        val s = request(url, headers = googleHeaders(key, GOOGLE_DETAILS_MASK))
            ?: return null
        return runCatching {
            val r = JSONObject(s); if (r.has("error")) return@runCatching null
            val hours = r.optJSONObject("regularOpeningHours")
                ?.optJSONArray("weekdayDescriptions")
                ?.let { a -> List(a.length()) { a.optString(it) }
                    .filter { it.isNotBlank() }.joinToString(" · ") } ?: ""
            val photosArr = r.optJSONArray("photos")
            val photo = photosArr?.optJSONObject(0)
            val photoName = photo?.optString("name") ?: ""
            val allPhotoRefs = photosArr?.let { a ->
                List(minOf(a.length(), 5)) { a.optJSONObject(it)?.optString("name") ?: "" }
                    .filter { it.isNotBlank() }.joinToString("|") } ?: ""
            val attribution = photo?.optJSONArray("authorAttributions")
                ?.optJSONObject(0)?.optString("displayName") ?: ""
            val priceLevel = when (r.optString("priceLevel")) {
                "PRICE_LEVEL_FREE" -> "0"; "PRICE_LEVEL_INEXPENSIVE" -> "1"
                "PRICE_LEVEL_MODERATE" -> "2"; "PRICE_LEVEL_EXPENSIVE" -> "3"
                "PRICE_LEVEL_VERY_EXPENSIVE" -> "4"; else -> "" }
            poi.copy(openingHours = hours.ifBlank { poi.openingHours },
                phone = r.optString("nationalPhoneNumber")
                    .ifBlank { r.optString("internationalPhoneNumber") }
                    .ifBlank { poi.phone },
                website = r.optString("websiteUri").ifBlank { poi.website },
                address = r.optString("formattedAddress").ifBlank { poi.address },
                rating = if (r.has("rating")) r.optDouble("rating") else poi.rating,
                ratingCount = if (r.has("userRatingCount"))
                    r.optInt("userRatingCount") else poi.ratingCount,
                tags = poi.tags + mapOf("google_photo_ref" to photoName,
                    "google_photo_refs" to allPhotoRefs,
                    "google_photo_attribution" to attribution,
                    "price_level" to priceLevel,
                    "open_now" to (r.optJSONObject("currentOpeningHours")
                        ?.let { if (it.has("openNow")) it.optBoolean("openNow").toString() else "" } ?: "")
                    ).filterValues { it.isNotBlank() })
        }.getOrNull()
    }

    /** Place Photos (New) media URL. [ref] is the photo resource name from
     *  details photos[].name, e.g. places/{placeId}/photos/{photoRef}. */
    fun googlePhotoUrl(key: String, ref: String): String =
        if (key.isBlank() || !ref.startsWith("places/") || "/photos/" !in ref) ""
        else "https://places.googleapis.com/v1/$ref/media?maxWidthPx=900&key=" +
            URLEncoder.encode(key, "UTF-8")
}

/** Whole-Japan live coverage helpers: cache, clustering, pagination.
 * Coverage equals OpenStreetMap completeness, fetched live per viewport —
 * not a finite bundled list. Dense areas paginate progressively. */
/** Session cache of Google-enriched POIs by OSM id (1.7.1): reopening a
 *  place does not re-bill the user's Google quota. */
object EnrichCache {
    private val cache = mutableMapOf<String, Poi>()
    fun get(id: String): Poi? = cache[id]
    fun put(poi: Poi) {
        if (cache.size > 120) cache.remove(cache.keys.first())
        cache[poi.id] = poi
    }
}

object PoiCache {
    private val cache = mutableMapOf<String, Pair<Long, List<Poi>>>()
    fun key(cat: String, lat: Double, lon: Double, radius: Int) =
        "v2|$cat|${"%.3f".format(lat)}|${"%.3f".format(lon)}|$radius"
    fun get(k: String): List<Poi>? =
        cache[k]?.takeIf { System.currentTimeMillis() - it.first < 10 * 60_000 }?.second
    fun put(k: String, v: List<Poi>) {
        if (cache.size > 40) cache.remove(cache.keys.first())
        cache[k] = System.currentTimeMillis() to v
    }
}

data class PoiCluster(val lat: Double, val lon: Double, val items: List<Poi>)

/** Grid clustering for dense viewports; expands as user zooms (smaller cell). */
fun clusterPois(pois: List<Poi>, cellDeg: Double): List<PoiCluster> =
    pois.groupBy { (it.lat / cellDeg).toInt() to (it.lon / cellDeg).toInt() }
        .values.map { items -> PoiCluster(
            items.map { it.lat }.average(), items.map { it.lon }.average(), items) }

/** Curated famous hotels (name/city/official site only — no invented price,
 *  rating or hours; live OSM/Google fields fill those when present). */
object TopHotels {
    private data class H(val name: String, val city: String, val lat: Double,
                         val lon: Double, val site: String)
    private val hotels = listOf(
        H("Imperial Hotel Tokyo", "Tokyo", 35.6733, 139.7578, "https://www.imperialhotel.co.jp"),
        H("Hotel Okura Tokyo", "Tokyo", 35.6694, 139.7445, "https://www.hotelokura.co.jp"),
        H("Park Hyatt Tokyo", "Tokyo", 35.6855, 139.6907, "https://www.hyatt.com"),
        H("Aman Tokyo", "Tokyo", 35.6868, 139.7661, "https://www.aman.com"),
        H("Hotel Chinzanso Tokyo", "Tokyo", 35.7126, 139.7264, "https://www.hotel-chinzanso-tokyo.com"),
        H("The Ritz-Carlton Kyoto", "Kyoto", 35.0116, 135.7715, "https://www.ritzcarlton.com"),
        H("Gora Kadan", "Hakone", 35.2497, 139.0447, "https://www.gorakadan.com"),
        H("Benesse House", "Naoshima", 34.4497, 133.9910, "https://benesse-artsite.jp"),
        H("Halekulani Okinawa", "Okinawa", 26.5108, 127.8776, "https://okinawa.halekulani.com"),
        H("The Windsor Hotel Toya", "Hokkaido", 42.5953, 140.8233, "https://www.windsor-hotels.co.jp")
    )
    fun near(lat: Double, lon: Double, radiusM: Int): List<Poi> = hotels.mapNotNull { h ->
        val d = Live.haversineM(lat, lon, h.lat, h.lon)
        if (d > radiusM) null else Poi(
            id = "curated-hotel-" + h.name.lowercase().replace(Regex("[^a-z0-9]+"), "-"),
            name = h.name, kind = "hotel", category = "Top Hotels",
            lat = h.lat, lon = h.lon, distanceM = d, website = h.site,
            address = h.city, source = "Curated top hotel (official site linked)",
            tags = mapOf("tourism" to "hotel", "curated" to "top-hotel"))
    }
}
