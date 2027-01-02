package com.komorebi.japan

import com.komorebi.japan.data.Images
import com.komorebi.japan.data.DeepInfo
import com.komorebi.japan.data.Live
import com.komorebi.japan.data.Logic
import com.komorebi.japan.data.Railways
import com.komorebi.japan.data.Seed
import com.komorebi.japan.data.UpgradeData
import org.junit.Assert.*
import org.junit.Test

class LogicTest {
    @Test fun seedCoversAllPrefectures() {
        assertTrue("expected 150+ destinations, got ${Seed.destinations.size}",
            Seed.destinations.size >= 150)
        assertEquals(47, Seed.prefectures.size)
        assertEquals(Seed.prefectures.toSet(),
            Seed.destinations.map { it.pref }.toSet())
        assertEquals(9, Seed.destinations.map { it.region }.distinct().size)
        assertEquals(Seed.destinations.size,
            Seed.destinations.map { it.id }.distinct().size)
        // Existing user data (saved/trips) references these ids — must survive.
        listOf("fushimi-inari", "arashiyama", "sensoji", "shibuya", "kamakura",
            "sapporo-odori", "naha-shuri", "okinawa-churaumi", "beppu", "naoshima")
            .forEach { id -> assertTrue(id, Seed.destinations.any { it.id == id }) }
    }
    @Test fun imageMappingValid() {
        assertTrue("expected 80+ photos, got ${Images.credits.size}",
            Images.credits.size >= 80)
        val ids = Seed.destinations.map { it.id }.toSet()
        assertTrue(Images.credits.keys.all { it in ids })
        assertTrue(Images.credits.values.all {
            it.license.isNotBlank() && it.artist.isNotBlank() &&
                it.page.contains("wikimedia.org")
        })
    }
    @Test fun haversineTokyoKyoto() {
        val km = Logic.haversineKm(35.68, 139.69, 35.01, 135.76)
        assertTrue(km in 340.0..380.0)
    }
    @Test fun searchByJapaneseAndCategory() {
        assertTrue(Logic.search(Seed.destinations, "伏見").isNotEmpty())
        assertTrue(Logic.search(Seed.destinations, "", cat = "Castle").size >= 10)
        assertTrue(Logic.search(Seed.destinations, "kyoto").size >= 7)
        assertTrue(Logic.search(Seed.destinations, "onsen").size >= 10)
        assertTrue(Logic.search(Seed.destinations, "hiking").size >= 10)
    }
    @Test fun collectionsAndGreeting() {
        assertTrue(Logic.hiddenGems(Seed.destinations).size >= 30)
        assertTrue(Logic.hiking(Seed.destinations).size >= 20)
        assertTrue(Logic.bestNow(Seed.destinations, 4).isNotEmpty())
        assertEquals("Ohayō", Logic.greetingForHour(8))
        assertEquals("Konnichiwa", Logic.greetingForHour(13))
        assertEquals("Konbanwa", Logic.greetingForHour(20))
        assertEquals("Konbanwa", Logic.greetingForHour(0))
    }
    @Test fun conciergeGroundedInSeed() {
        val trip = Logic.conciergeTrip(Seed.destinations, 3, listOf("culture"), "Kansai")
        assertEquals(3, trip.days.size)
        val ids = trip.days.flatMap { it.stops }.map { it.destId }
        assertTrue(ids.all { id -> Seed.destinations.any { it.id == id && it.region == "Kansai" } })
    }
    @Test fun photographyAndRailwaysGrounded() {
        val photo = Logic.photography(Seed.destinations)
        assertTrue(photo.size >= 30 && photo.all { "photography" in it.tags })
        assertTrue(Railways.journeys.size >= 6)
        assertTrue(Railways.journeys.flatMap { it.destIds }
            .all { id -> Seed.destinations.any { it.id == id } })
    }
    @Test fun bearingAndDuration() {
        // Tokyo -> Kyoto is roughly west-southwest
        val b = Logic.bearingDeg(35.68, 139.69, 35.01, 135.76)
        assertTrue(b in 240.0..290.0)
        assertEquals(2.5, Logic.durationHours("2-3 hours"), 0.01)
        assertEquals(0.75, Logic.durationHours("45 min"), 0.01)
        assertEquals(8.0, Logic.durationHours("Full day"), 0.01)
        assertTrue(Logic.travelEstimate(400.0).first in 2.0..4.0)
    }
    @Test fun liveCategoriesAndDeepInfo() {
        assertTrue(Live.categories.keys.containsAll(listOf("Eat", "Izakaya & Drinks",
            "Top Hotels", "Shopping", "Electronics", "Stay", "Transport", "Nature",
            "Culture & History", "Services", "Camping", "Everything", "Health",
            "Education", "Adventure & Sports", "Sightseeing", "Onsen & Spa")))
        assertEquals("mt-fuji", Logic.hiking(Seed.destinations).first().id)
        assertTrue(com.komorebi.japan.data.SubPlaces.of("takachiho-gorge").size >= 7)
        assertTrue(com.komorebi.japan.data.Gallery.photos.values.count { it.size >= 2 } >= 100)
        assertTrue(com.komorebi.japan.data.Enrichment.wiki.size >= 100)
        assertTrue(Live.haversineM(35.7148, 139.7967, 35.715, 139.797) < 100)
        val fuji = Seed.destinations.first { it.id == "mt-fuji-kawaguchi" }
        val deep = DeepInfo.of(fuji)
        assertTrue(deep.wildlife.isNotBlank() && deep.bring.isNotBlank())
        assertTrue(Seed.destinations.all { DeepInfo.of(it).emergency.contains("110") })
    }
    @Test fun upgrade18() {
        // JP long stories exist, are long, and reference real destinations.
        assertEquals(12, UpgradeData.jpLong.size)
        val ids = Seed.destinations.map { it.id }.toSet()
        assertTrue(UpgradeData.jpLong.keys.all { it in ids })
        assertTrue(UpgradeData.jpLong.values.all { it.length >= 180 })
        // Stamp rally progress ignores unknown/duplicate ids.
        assertEquals(2 to 3, UpgradeData.stampProgress(
            listOf("a", "a", "b", "zzz"), setOf("a", "b", "c")))
        assertTrue(UpgradeData.stampLevel(0).contains("No stamps"))
        assertTrue(UpgradeData.stampLevel(47).contains("Master"))
        // Weather advice is guidance per observed code.
        assertTrue(UpgradeData.isWetCode(61) && !UpgradeData.isWetCode(0))
        assertTrue(UpgradeData.weatherAdvice(95).contains("indoors"))
        // Official transit links only, https.
        assertTrue(UpgradeData.transitLinks.size >= 6)
        assertTrue(UpgradeData.transitLinks.all { it.third.startsWith("https://") })
    }
    @Test fun motionTokens181() {
        // One motion system: fast < base < slow < cinematic, base stays 220ms
        // so tab/section transitions keep the proven 1.7 timing.
        val m = com.komorebi.japan.ui.MotionTokens
        assertTrue(m.Fast < m.Base && m.Base < m.Slow && m.Slow < m.Cinematic)
        assertEquals(220, m.Base)
    }
    @Test fun seasons() {
        assertEquals("Spring", Logic.seasonForMonth(4)); assertEquals("Winter", Logic.seasonForMonth(1))
    }
}
