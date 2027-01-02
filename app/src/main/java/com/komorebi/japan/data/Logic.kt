package com.komorebi.japan.data

import com.komorebi.japan.model.Destination
import com.komorebi.japan.model.Trip
import com.komorebi.japan.model.TripDay
import com.komorebi.japan.model.TripStop
import kotlin.math.*

object Logic {
    fun haversineKm(aLat: Double, aLon: Double, bLat: Double, bLon: Double): Double {
        val r = 6371.0
        val dLat = Math.toRadians(bLat - aLat); val dLon = Math.toRadians(bLon - aLon)
        val h = sin(dLat / 2).pow(2) + cos(Math.toRadians(aLat)) * cos(Math.toRadians(bLat)) * sin(dLon / 2).pow(2)
        return 2 * r * asin(sqrt(h))
    }

    fun search(all: List<Destination>, q: String, cat: String = "All", region: String = "All"): List<Destination> {
        val needle = q.trim().lowercase()
        return all.filter { d ->
            (cat == "All" || d.cat == cat) && (region == "All" || d.region == region) &&
            (needle.isEmpty() || listOf(d.name, d.jp, d.pref, d.region, d.cat, d.desc, d.station)
                .any { it.lowercase().contains(needle) } || d.tags.any { it.contains(needle) })
        }
    }

    fun nearby(all: List<Destination>, d: Destination, limit: Int = 6,
               radiusKm: Double = Double.MAX_VALUE): List<Pair<Destination, Double>> =
        all.filter { it.id != d.id }
            .map { it to haversineKm(d.lat, d.lon, it.lat, it.lon) }
            .filter { it.second <= radiusKm }
            .sortedBy { it.second }.take(limit)

    fun hiddenGems(all: List<Destination>): List<Destination> =
        all.filter { it.hidden || "hidden" in it.tags }

    fun hiking(all: List<Destination>): List<Destination> =
        all.filter { it.cat == "Hiking" || "hiking" in it.tags || "mountains" in it.tags }
            .sortedWith(compareByDescending<Destination> { it.elevation.filter { c -> c.isDigit() }.toIntOrNull() ?: 0 }
                .thenByDescending { it.cat == "Hiking" })

    /** Destinations in their best season right now (editorial, not a live forecast). */
    fun bestNow(all: List<Destination>, month: Int): List<Destination> {
        val season = seasonForMonth(month)
        return all.filter { it.season.contains(season) }
    }

    fun byPrefecture(all: List<Destination>, pref: String): List<Destination> =
        all.filter { it.pref == pref }

    /** Initial bearing degrees 0-360 from A to B (for AR/compass overlay). */
    fun bearingDeg(aLat: Double, aLon: Double, bLat: Double, bLon: Double): Double {
        val dLon = Math.toRadians(bLon - aLon)
        val y = sin(dLon) * cos(Math.toRadians(bLat))
        val x = cos(Math.toRadians(aLat)) * sin(Math.toRadians(bLat)) -
            sin(Math.toRadians(aLat)) * cos(Math.toRadians(bLat)) * cos(dLon)
        return (Math.toDegrees(atan2(y, x)) + 360.0) % 360.0
    }

    /** Parse "2-3 hours" / "45 min" / "Half day" / "Full day" to hours (estimate). */
    fun durationHours(s: String): Double {
        val t = s.lowercase()
        if ("full day" in t) return 8.0
        if ("half day" in t) return 4.0
        val nums = Regex("[0-9]+([.][0-9]+)?").findAll(t).map { it.value.toDouble() }.toList()
        if (nums.isEmpty()) return 2.0
        val v = nums.average()
        return if ("min" in t) v / 60.0 else v
    }

    /** Rough intercity travel estimate: rail ~90 km/h avg, local ~35 km/h. Estimate only. */
    fun travelEstimate(km: Double): Pair<Double, String> = when {
        km < 15 -> km / 35.0 to "local train/bus estimate"
        km < 120 -> km / 70.0 + 0.3 to "regional train estimate"
        else -> km / 160.0 + 0.5 to "limited express / Shinkansen estimate"
    }

    /** Greeting by local hour: morning Ohayo, day Konnichiwa, evening/night Konbanwa. */
    fun greetingForHour(hour: Int): String = when (hour) {
        in 5..10 -> "Ohayō"
        in 11..17 -> "Konnichiwa"
        else -> "Konbanwa"
    }

    /** Transparent rules-based concierge: grounded only in supplied destinations. */
    fun conciergeTrip(all: List<Destination>, days: Int, interests: List<String>, region: String): Trip {
        val pool = all.filter { region == "All Japan" || it.region == region }
            .sortedByDescending { d -> d.tags.count { it in interests } }
        val perDay = 2
        // Greedy pick: interest match first, then geographic variety across prefectures.
        val chosen = mutableListOf<Destination>()
        val remaining = pool.toMutableList()
        while (chosen.size < days * perDay && remaining.isNotEmpty()) {
            val next = remaining.maxByOrNull { d ->
                d.tags.count { it in interests } * 10 -
                    chosen.count { it.pref == d.pref } * 3 -
                    if (chosen.any { haversineKm(it.lat, it.lon, d.lat, d.lon) < 5.0 }) 2 else 0
            } ?: break
            chosen += next; remaining -= next
        }
        val tripDays = (0 until days).map { i ->
            TripDay("Day ${i + 1}", chosen.drop(i * perDay).take(perDay).map { TripStop(it.id) })
        }
        return Trip(
            id = "trip-${System.currentTimeMillis()}",
            name = "Komorebi Journey · $region · $days days",
            days = tripDays,
            notes = "Generated by Komorebi Concierge from verified seed destinations only. Check opening hours, transport and prices on official sites before travelling."
        )
    }

    /** Photography Explorer: seed destinations tagged for photography. */
    fun photography(all: List<Destination>): List<Destination> =
        all.filter { "photography" in it.tags }

    fun seasonForMonth(month: Int): String = when (month) {
        in 3..5 -> "Spring"; in 6..8 -> "Summer"; in 9..11 -> "Autumn"; else -> "Winter"
    }
}

/** Scenic railway editorial entries — real lines, no schedules/prices invented. */
data class RailJourney(val name: String, val jp: String, val route: String, val note: String, val destIds: List<String>)
object Railways {
    val journeys = listOf(
        RailJourney("Sagano Romantic Train", "嵯峨野トロッコ列車", "Arashiyama → Kameoka, Kyoto",
            "Open-air sightseeing train along the Hozugawa river gorge. Reserve via the official JR West / Sagano Kanko site.", listOf("arashiyama")),
        RailJourney("Hakone Tozan Railway", "箱根登山電車", "Odawara → Gora, Kanagawa",
            "Japan's oldest mountain railway, switchbacks through hydrangea and forest toward Mt Fuji views.", listOf("mt-fuji-kawaguchi")),
        RailJourney("Enoden Line", "江ノ島電鉄", "Kamakura → Fujisawa, Kanagawa",
            "Beloved coastal tram-train past the Great Buddha and Shichirigahama beach.", listOf("kamakura")),
        RailJourney("Gono Line Resort Shirakami", "五能線 リゾートしらかみ", "Akita → Aomori, Sea of Japan coast",
            "Panoramic coastal run beside the Shirakami mountains and Matsushima-style bays.", listOf("aomori-hirosaki", "sendai-matsushima")),
        RailJourney("Yufuin no Mori", "ゆふいんの森", "Hakata → Yufuin, Kyushu",
            "Green limited express through Kyushu valleys toward onsen country.", listOf("beppu")),
        RailJourney("Kurobe Gorge Railway", "黒部峡谷鉄道", "Unazuki → Keyakidaira, Toyama",
            "Narrow-gauge gorge train over bridges and through tunnels; autumn colour is famous.", listOf("kanazawa-kenrokuen")),
        RailJourney("SL Banetsu Monogatari", "SLばんえつ物語", "Niigata → Aizu-Wakamatsu",
            "Steam-hauled scenic service along the Agano river toward samurai-town Aizu.", listOf("nikko"))
    )
}
