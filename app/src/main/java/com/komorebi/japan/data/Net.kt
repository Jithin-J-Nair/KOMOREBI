package com.komorebi.japan.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/** No-key public data sources. Every result carries source + fetch time;
 *  failures return null — weather/rates/routes are never fabricated. */
object Net {
    data class Weather(val tempC: Double, val code: Int, val windKmh: Double,
                       val observedAt: String, val fetchedAt: Long)
    data class RoadRoute(val km: Double, val minutes: Double,
                         val points: List<Pair<Double, Double>>)

    private suspend fun get(url: String): String? = withContext(Dispatchers.IO) {
        runCatching {
            val c = URL(url).openConnection() as HttpURLConnection
            c.connectTimeout = 8000; c.readTimeout = 12000
            c.setRequestProperty("User-Agent", "KOMOREBI/1.8 (Android)")
            c.inputStream.bufferedReader().use { it.readText() }
        }.getOrNull()
    }

    /** Open-Meteo current weather (no API key). */
    suspend fun weather(lat: Double, lon: Double): Weather? {
        val s = get("https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lon" +
            "&current=temperature_2m,weather_code,wind_speed_10m&timezone=Asia%2FTokyo") ?: return null
        return runCatching {
            val cur = JSONObject(s).getJSONObject("current")
            Weather(cur.getDouble("temperature_2m"), cur.getInt("weather_code"),
                cur.getDouble("wind_speed_10m"), cur.optString("time"),
                System.currentTimeMillis())
        }.getOrNull()
    }

    fun weatherLabel(code: Int): String = when (code) {
        0 -> "Clear sky"; 1, 2 -> "Partly cloudy"; 3 -> "Overcast"
        45, 48 -> "Fog"; in 51..57 -> "Drizzle"; in 61..67 -> "Rain"
        in 71..77 -> "Snow"; in 80..82 -> "Rain showers"; in 85..86 -> "Snow showers"
        in 95..99 -> "Thunderstorm"; else -> "Weather code $code"
    }

    /** OSRM public demo router — road route geometry. Null offline/failure. */
    suspend fun roadRoute(aLat: Double, aLon: Double, bLat: Double, bLon: Double): RoadRoute? {
        val s = get("https://router.project-osrm.org/route/v1/driving/" +
            "$aLon,$aLat;$bLon,$bLat?overview=simplified&geometries=geojson") ?: return null
        return runCatching {
            val r = JSONObject(s).getJSONArray("routes").getJSONObject(0)
            val coords = r.getJSONObject("geometry").getJSONArray("coordinates")
            val pts = List(coords.length()) { i ->
                val c = coords.getJSONArray(i); c.getDouble(1) to c.getDouble(0)
            }
            RoadRoute(r.getDouble("distance") / 1000.0, r.getDouble("duration") / 60.0, pts)
        }.getOrNull()
    }

    /** Wikimedia Commons free-licence photos for a named place (hut/camp
     *  fallback when Google photos absent). Returns url to attribution.
     *  Only CC0/PD/CC BY/CC BY-SA kept; NC/ND rejected. */
    suspend fun commonsPhotos(name: String): List<Pair<String,String>> {
        val q = java.net.URLEncoder.encode(name + " Japan", "UTF-8")
        val url = "https://commons.wikimedia.org/w/api.php?action=query&format=json" +
            "&generator=search&gsrsearch=" + q + "&gsrnamespace=6&gsrlimit=8" +
            "&prop=imageinfo&iiprop=url%7Cextmetadata&iiurlwidth=900"
        val body = get(url) ?: return emptyList()
        return runCatching {
            val pages = JSONObject(body).optJSONObject("query")
                ?.optJSONObject("pages") ?: return emptyList()
            val out = mutableListOf<Pair<String,String>>()
            val keys = pages.keys()
            while (keys.hasNext()) {
                val page = pages.optJSONObject(keys.next()) ?: continue
                val info = page.optJSONArray("imageinfo")?.optJSONObject(0) ?: continue
                val thumb = info.optString("thumburl").ifBlank { info.optString("url") }
                if (!thumb.endsWith(".jpg", true) && !thumb.endsWith(".jpeg", true) &&
                    !thumb.endsWith(".png", true)) continue
                val meta = info.optJSONObject("extmetadata")
                val lic = meta?.optJSONObject("LicenseShortName")?.optString("value") ?: ""
                val ok = lic.startsWith("CC0") || lic.contains("Public domain", true) ||
                    lic.startsWith("CC BY ") || lic.startsWith("CC BY-SA") || lic == "CC BY"
                if (!ok) continue
                val artist = (meta?.optJSONObject("Artist")?.optString("value") ?: "")
                    .replace(Regex("<[^>]+>"), "").trim()
                out += thumb to listOf(artist, lic, "Wikimedia Commons")
                    .filter { it.isNotBlank() }.joinToString(" · ")
                if (out.size >= 5) break
            }
            out
        }.getOrDefault(emptyList())
    }

    /** Frankfurter (ECB reference rates, no key): JPY per 1 unit of [code]. */
    suspend fun jpyPer(code: String): Pair<Double, String>? {
        val s = get("https://api.frankfurter.app/latest?from=$code&to=JPY") ?: return null
        return runCatching {
            val o = JSONObject(s)
            o.getJSONObject("rates").getDouble("JPY") to o.optString("date")
        }.getOrNull()
    }
}

/** EN/JP UI strings for ALL surfaces (1.6). Toggle persisted in Prefs.lang. */
object L {
    fun jp(lang: String) = lang == "Japanese"
    fun t(lang: String, en: String, jp: String) = if (jp(lang)) jp else en
    fun tab(lang: String, label: String): String = if (!jp(lang)) label else when (label) {
        "Discover" -> "発見"; "Explore" -> "地図"; "Trips" -> "旅行"
        "Saved" -> "保存"; "Profile" -> "プロフィール"; else -> label
    }
    /** Category / region / season labels in Japanese. */
    fun cat(lang: String, label: String): String = if (!jp(lang)) label else when (label) {
        "Eat" -> "グルメ"; "Izakaya & Drinks" -> "居酒屋・バー"; "Top Hotels" -> "人気ホテル"
        "Stay" -> "宿泊"; "Shopping" -> "買い物"; "Electronics" -> "家電"
        "Onsen & Spa" -> "温泉・スパ"; "Sightseeing" -> "観光"
        "Adventure & Sports" -> "冒険・スポーツ"; "Transport" -> "交通"
        "Nature" -> "自然"; "Culture & History" -> "文化・歴史"; "Services" -> "サービス"
        "Health" -> "医療"; "Education" -> "教育"; "Work & Offices" -> "仕事・オフィス"
        "Camping" -> "キャンプ"; "Everything" -> "すべて"; "Google ratings" -> "Google評価"
        "Hiking" -> "ハイキング"; "Hidden gem" -> "隠れた名所"; "All" -> "すべて"
        "Hokkaido" -> "北海道"; "Tohoku" -> "東北"; "Kanto" -> "関東"; "Chubu" -> "中部"
        "Kansai" -> "関西"; "Chugoku" -> "中国"; "Shikoku" -> "四国"; "Kyushu" -> "九州"
        "Okinawa" -> "沖縄"; "Spring" -> "春"; "Summer" -> "夏"; "Autumn" -> "秋"
        "Winter" -> "冬"; "All year" -> "通年"; else -> label
    }
    /** Short Japanese summary built from curated fields (no fake machine translation). */
    fun jpSummary(nameJp: String, pref: String, cat: String, season: String, hidden: Boolean): String =
        "${nameJp}は${pref}にある${cat(lang = "Japanese", label = cat)}スポットです。" +
            "ベストシーズンは${cat("Japanese", season)}。" +
            (if (hidden) "知る人ぞ知る隠れた名所です。" else "日本を代表する人気スポットです。")
}
