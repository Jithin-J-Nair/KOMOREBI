package jp.komorebi.app.data

import org.junit.Assert.assertEquals
import org.junit.Test

class OpenMeteoRepositoryTest {
    @Test fun parsesOnlyValuesActuallyReturnedByProvider() {
        val json = """{"current":{"time":"2026-12-30T10:00","temperature_2m":12.5,"relative_humidity_2m":61,"wind_speed_10m":8.2,"weather_code":3}}"""
        val result = OpenMeteoRepository.parseCurrent(json)
        assertEquals(12.5, result.temperatureCelsius, 0.0)
        assertEquals(61, result.relativeHumidityPercent)
        assertEquals(8.2, result.windSpeedKmh!!, 0.0)
        assertEquals(3, result.weatherCode)
    }
}
