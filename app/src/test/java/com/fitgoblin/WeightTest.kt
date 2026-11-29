package com.fitgoblin

import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate
import java.util.Locale

class WeightTest {
    @Test fun parsesLocalizedMetricAndConvertsImperial() {
        assertEquals(86.2, parseWeight(" 86,2 ", false, Locale.forLanguageTag("nl-NL"))!!, 0.0001)
        assertEquals(100.0, parseWeight("220.46226218", true, Locale.US)!!, 0.0001)
        listOf("", "-2", "0", "NaN", "Infinity", "1e2", "1501", "8,62").forEach {
            assertNull(parseWeight(it, false, Locale.US))
        }
    }

    @Test fun onlyIncludesRecordsFromTheLastSevenLocalDays() {
        val today = LocalDate.of(2026, 11, 29)
        fun entry(offset: Long, kg: Double) = WeightEntry(
            kg = kg, recordedAt = 0, day = today.plusDays(offset).toEpochDay(), zoneId = "Europe/Amsterdam",
        )
        assertEquals(85.0, averageForWeek(listOf(entry(-7, 25.0), entry(-6, 90.0),
            entry(0, 80.0), entry(1, 30.0)), today)!!, 0.0001)
        assertNull(averageForWeek(listOf(entry(-7, 90.0)), today))
    }

    @Test fun goalProgressSupportsGainLossAndMaintenance() {
        assertEquals(.25f, goalProgress(90.0, 85.0, 70.0)!!, .0001f)
        assertEquals(.5f, goalProgress(70.0, 75.0, 80.0)!!, .0001f)
        assertEquals(0f, goalProgress(90.0, 91.0, 70.0)!!, .0001f)
        assertEquals(1f, goalProgress(90.0, 65.0, 70.0)!!, .0001f)
        assertEquals(1f, goalProgress(80.0, 80.0, 80.0)!!, .0001f)
        assertEquals(0f, goalProgress(80.0, 79.0, 80.0)!!, .0001f)
        assertNull(goalProgress(null, 80.0, 70.0))
    }
}
