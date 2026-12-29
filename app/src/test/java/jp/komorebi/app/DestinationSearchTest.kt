package jp.komorebi.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DestinationSearchTest {
    private val sample = listOf(
        Place("fushimi", "Fushimi Inari Taisha", "伏見稲荷大社", "Kyoto · Kansai", "Shrine",
            "A mountainside shrine with vermilion gates.", "", "", 34.9671, 135.7727),
        Place("aoshima", "Aoshima Island", "青島", "Miyazaki · Kyushu", "Coast",
            "A small coastal island.", "", "", 31.8024, 131.4748),
        Place("takachiho", "Takachiho Gorge", "高千穂峡", "Miyazaki · Kyushu", "Nature",
            "A dramatic gorge.", "", "", 32.7116, 131.3077)
    )

    @Test fun blankQueryReturnsAllPlaces() {
        assertEquals(3, DestinationSearch.filter(sample, " ").size)
    }

    @Test fun searchesJapaneseNames() {
        assertEquals(listOf("fushimi"), DestinationSearch.filter(sample, "伏見").map { it.id })
    }

    @Test fun searchesCaseInsensitivelyAcrossRegionAndDescription() {
        assertEquals(listOf("aoshima"), DestinationSearch.filter(sample, "MIYAZAKI", "Coast").map { it.id })
        assertEquals(listOf("takachiho"), DestinationSearch.filter(sample, "dramatic").map { it.id })
    }

    @Test fun categoryFilterCanReturnNoMatches() {
        assertTrue(DestinationSearch.filter(sample, "", "Onsen").isEmpty())
    }
}
