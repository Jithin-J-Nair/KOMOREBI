package jp.komorebi.app

import jp.komorebi.app.data.LegacyPreferencesMigration
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class LegacyPreferencesMigrationTest {
    @Test
    fun journeyIdsAreStableAcrossLaunches() {
        val first = LegacyPreferencesMigration.stableJourneyId("Spring in Kyushu")
        val second = LegacyPreferencesMigration.stableJourneyId("Spring in Kyushu")
        assertEquals(first, second)
    }

    @Test
    fun differentJourneyNamesHaveDifferentIds() {
        assertNotEquals(
            LegacyPreferencesMigration.stableJourneyId("Spring in Kyushu"),
            LegacyPreferencesMigration.stableJourneyId("Winter in Hokkaido")
        )
    }
}
