package com.fitgoblin

import org.junit.Assert.*
import org.junit.Test

class WeeklySummaryTest {
    @Test fun averagesOnlyLoggedDaysAndKeepsMissingSeparateFromZero() {
        val records = Records(UserProfile(name = "Test"), emptyList(), listOf(
            WaterEntry(day = 5, recordedAt = 1, milliliters = 1000),
            WaterEntry(day = 5, recordedAt = 2, milliliters = 500),
            WaterEntry(day = 7, recordedAt = 3, milliliters = 500),
            WaterEntry(day = 8, recordedAt = 4, milliliters = 999),
        ), emptyList(), emptyList())
        val summary = weekMetric(records, StatMetric.Water, 1, 7)
        assertEquals(2000.0, summary.total!!, 0.001)
        assertEquals(1000.0, summary.average!!, 0.001)
        assertEquals(2, summary.days)
        assertNull(weekMetric(records, StatMetric.Sleep, 1, 7).average)
    }
}
