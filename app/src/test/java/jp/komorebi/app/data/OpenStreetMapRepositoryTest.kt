package jp.komorebi.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class OpenStreetMapRepositoryTest {
    @Test fun parsesNamedNodeAndKeepsOsmAttribution() {
        val json = """{"elements":[{"type":"node","id":42,"lat":35.0,"lon":135.0,"tags":{"name":"Test Shrine","tourism":"attraction","opening_hours":"Mo-Su 09:00-17:00","website":"https://example.jp"}}]}"""
        val place = OpenStreetMapRepository.parseOverpassResponse(json).single()
        assertEquals("node:42", place.id)
        assertEquals("Test Shrine", place.name)
        assertEquals("tourism: attraction", place.category)
        assertEquals("Mo-Su 09:00-17:00", place.openingHours)
        assertEquals("© OpenStreetMap contributors", place.attribution)
    }

    @Test fun parsesWayCenterAndDoesNotInventOptionalFields() {
        val json = """{"elements":[{"type":"way","id":7,"center":{"lat":36.0,"lon":137.0},"tags":{"name":"Mountain Hut","tourism":"alpine_hut"}}]}"""
        val place = OpenStreetMapRepository.parseOverpassResponse(json).single()
        assertEquals(36.0, place.latitude, 0.0)
        assertEquals(137.0, place.longitude, 0.0)
        assertNull(place.openingHours)
        assertNull(place.phone)
    }

    @Test fun ignoresUnnamedOrCoordinateLessElements() {
        val json = """{"elements":[{"type":"node","id":1,"lat":1,"lon":1,"tags":{"amenity":"cafe"}},{"type":"way","id":2,"tags":{"name":"No center"}}]}"""
        assertEquals(0, OpenStreetMapRepository.parseOverpassResponse(json).size)
    }
}
