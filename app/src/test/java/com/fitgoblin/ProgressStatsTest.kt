package com.fitgoblin

import org.junit.Assert.*
import org.junit.Test

class ProgressStatsTest {
    private val records = Records(
        profile = null,
        weights = listOf(
            WeightEntry(1, 82.0, 1, 20, "UTC"),
            WeightEntry(2, 81.5, 2, 20, "UTC"),
        ),
        water = listOf(
            WaterEntry(day = 20, recordedAt = 1, milliliters = 250),
            WaterEntry(day = 20, recordedAt = 2, milliliters = 500),
        ),
        activities = listOf(
            ActivityEntry(day = 20, recordedAt = 1, kind = ActivityKind.Cycling, minutes = 30),
            ActivityEntry(day = 20, recordedAt = 2, kind = ActivityKind.Walking, minutes = 15),
        ),
        health = listOf(
            HealthEntry(day = 20, recordedAt = 1, kind = HealthKind.Food, amount = 300.0, protein = 20.0),
            HealthEntry(day = 20, recordedAt = 2, kind = HealthKind.Food, amount = 200.0),
            HealthEntry(day = 21, recordedAt = 3, kind = HealthKind.Food, amount = 100.0, protein = 0.0),
        ),
    )

    @Test fun groupsDailySumsAndUsesLatestWeight() {
        assertEquals(listOf(StatDay(20, 81.5, 2)), statDays(records, StatMetric.Weight))
        assertEquals(listOf(StatDay(20, 750.0, 2)), statDays(records, StatMetric.Water))
        assertEquals(listOf(StatDay(20, 45.0, 2)), statDays(records, StatMetric.Activity))
        assertEquals(listOf(StatDay(20, 30.0, 1)), statDays(records, StatMetric.Cycling))
        assertTrue(statDays(records, StatMetric.Lifting).isEmpty())
    }

    @Test fun preservesMacroGapsPartialTotalsAndExplicitZeros() {
        assertEquals(listOf(StatDay(20, 20.0, 1, true), StatDay(21, 0.0, 1)), statDays(records, StatMetric.Protein))
        assertTrue(statDays(records, StatMetric.Carbs).isEmpty())
        assertEquals(listOf(StatDay(20, 500.0, 2), StatDay(21, 100.0, 1)), statDays(records, StatMetric.Energy))
    }

    @Test fun bucketsKeepGapsAndAverageMeasurements() {
        val samples = listOf(StatDay(1, 10.0, 1), StatDay(2, 20.0, 1), StatDay(4, 0.0, 1))
        assertEquals(listOf(10.0, 20.0, null, 0.0), statBuckets(samples, 1, 4, true).map { it.value })
        assertEquals(30.0, statBuckets(samples, 1, 35, true).first().value)
        assertEquals(10.0, statBuckets(samples, 1, 35, false).first().value)
        assertNull(statBuckets(samples, 1, 35, false)[1].value)
    }
}
