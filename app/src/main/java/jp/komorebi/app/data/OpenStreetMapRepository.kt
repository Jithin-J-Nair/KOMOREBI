package jp.komorebi.app.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URLEncoder
import java.net.URL
import java.util.Locale

/**
 * Read-only OpenStreetMap discovery. Results always retain OSM identity and attribution.
 * The app does not claim OSM coverage is exhaustive or that OSM tags are verified business hours.
 */
data class OsmPlace(
    val id: String,
    val name: String,
    val category: String,
    val latitude: Double,
    val longitude: Double,
    val address: String?,
    val website: String?,
    val phone: String?,
    val openingHours: String?,
    val attribution: String = "© OpenStreetMap contributors"
)

object OpenStreetMapRepository {
    private const val USER_AGENT = "KOMOREBI-Android/0.2 (OpenStreetMap discovery)"
    private const val OVERPASS_ENDPOINT = "https://overpass-api.de/api/interpreter"
    private const val NOMINATIM_ENDPOINT = "https://nominatim.openstreetmap.org/search"

    suspend fun nearby(latitude: Double, longitude: Double, radiusMeters: Int): List<OsmPlace> =
        withContext(Dispatchers.IO) {
            require(latitude in -90.0..90.0 && longitude in -180.0..180.0)
            require(radiusMeters in setOf(3_000, 10_000, 25_000))
            val query = """
                [out:json][timeout:25];
                (
                  node(around:$radiusMeters,$latitude,$longitude)[name];
                  way(around:$radiusMeters,$latitude,$longitude)[name];
                  relation(around:$radiusMeters,$latitude,$longitude)[name];
                );
                out center tags;
            """.trimIndent()
            val encoded = URLEncoder.encode(query, Charsets.UTF_8.name())
            val response = request("$OVERPASS_ENDPOINT?data=$encoded")
            parseOverpassResponse(response)
        }

    suspend fun search(query: String, limit: Int = 12): List<OsmPlace> =
        withContext(Dispatchers.IO) {
            val clean = query.trim()
            if (clean.length < 2) return@withContext emptyList()
            val safeLimit = limit.coerceIn(1, 30)
            val encoded = URLEncoder.encode(clean, Charsets.UTF_8.name())
            val response = request("$NOMINATIM_ENDPOINT?q=$encoded&format=jsonv2&addressdetails=1&limit=$safeLimit&countrycodes=jp")
            parseNominatimResponse(response)
        }

    private fun request(address: String): String {
        val connection = URL(address).openConnection() as HttpURLConnection
        try {
            connection.requestMethod = "GET"
            connection.connectTimeout = 12_000
            connection.readTimeout = 25_000
            connection.setRequestProperty("User-Agent", USER_AGENT)
            connection.setRequestProperty("Accept", "application/json")
            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val body = stream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            if (code !in 200..299) error("OpenStreetMap request failed (HTTP $code)")
            return body
        } finally {
            connection.disconnect()
        }
    }

    internal fun parseOverpassResponse(json: String): List<OsmPlace> {
        val elements = JSONObject(json).optJSONArray("elements") ?: return emptyList()
        val output = LinkedHashMap<String, OsmPlace>()
        for (i in 0 until elements.length()) {
            val element = elements.optJSONObject(i) ?: continue
            val tags = element.optJSONObject("tags") ?: continue
            val name = tags.optString("name").trim()
            if (name.isBlank()) continue
            val lat = if (element.has("lat")) element.optDouble("lat", Double.NaN)
                else element.optJSONObject("center")?.optDouble("lat", Double.NaN) ?: Double.NaN
            val lon = if (element.has("lon")) element.optDouble("lon", Double.NaN)
                else element.optJSONObject("center")?.optDouble("lon", Double.NaN) ?: Double.NaN
            if (!lat.isFinite() || !lon.isFinite()) continue
            val type = listOf("amenity", "tourism", "shop", "leisure", "historic", "natural", "railway")
                .firstOrNull { tags.has(it) } ?: "place"
            val value = tags.optString(type, "place")
            val id = "${element.optString("type")}:${element.optLong("id")}"
            output[id] = OsmPlace(
                id = id, name = name, category = "$type: $value",
                latitude = lat, longitude = lon,
                address = addressFromTags(tags),
                website = tags.optStringOrNull("website") ?: tags.optStringOrNull("contact:website"),
                phone = tags.optStringOrNull("phone") ?: tags.optStringOrNull("contact:phone"),
                openingHours = tags.optStringOrNull("opening_hours")
            )
        }
        return output.values.toList()
    }

    internal fun parseNominatimResponse(json: String): List<OsmPlace> {
        val items = org.json.JSONArray(json)
        return (0 until items.length()).mapNotNull { i ->
            val item = items.optJSONObject(i) ?: return@mapNotNull null
            val lat = item.optString("lat").toDoubleOrNull() ?: return@mapNotNull null
            val lon = item.optString("lon").toDoubleOrNull() ?: return@mapNotNull null
            val id = "${item.optString("osm_type")}:${item.optString("osm_id")}"
            val display = item.optString("display_name").takeIf(String::isNotBlank)
            OsmPlace(
                id = id,
                name = item.optString("name").takeIf(String::isNotBlank)
                    ?: display?.substringBefore(',') ?: "Unnamed OpenStreetMap result",
                category = item.optString("type").ifBlank { item.optString("class", "place") },
                latitude = lat, longitude = lon, address = display,
                website = null, phone = null, openingHours = null
            )
        }
    }

    private fun addressFromTags(tags: JSONObject): String? {
        val parts = listOf("addr:housenumber", "addr:street", "addr:city", "addr:postcode")
            .mapNotNull { tags.optStringOrNull(it) }
        return parts.joinToString(" ").takeIf(String::isNotBlank)
    }

    private fun JSONObject.optStringOrNull(key: String): String? =
        optString(key).takeIf { it.isNotBlank() && it != "null" }
}
