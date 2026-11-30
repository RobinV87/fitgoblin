package com.fitgoblin

import java.time.LocalDate
import org.junit.Assert.*
import org.junit.Test

class HealthExportTest {
    private val first = LocalDate.of(2026, 11, 1)
    private val end = first.plusDays(2)
    private val day = first.toEpochDay()
    private val records = Records(
        UserProfile(name = "Private Name", heightCm = 180.0, ageYears = 35, goalKg = 80.0),
        listOf(WeightEntry(kg = 90.0, recordedAt = 0, day = day, zoneId = "Europe/Amsterdam", notes = "a, \"note\"")),
        listOf(WaterEntry(day = day + 2, recordedAt = 1, milliliters = 500), WaterEntry(day = day + 3, recordedAt = 2, milliliters = 250)),
        listOf(ActivityEntry(day = day + 1, recordedAt = 3, kind = ActivityKind.Lifting, minutes = 30, notes = "=1+1")),
        listOf(HealthEntry(day = day + 1, recordedAt = 4, kind = HealthKind.Food, amount = 400.0,
            note = "Rice", protein = 10.0, carbs = 50.0, fat = 5.0)),
    )

    @Test fun filtersInclusiveDatesAndSelectedTypesAndPreservesDetails() {
        val result = exportHealthCsv(records, first, end, setOf(ExportCategory.Weight, ExportCategory.Water, ExportCategory.Food))
        assertTrue(result.contains("\"2026-11-01\",\"weight\",\"weight\",\"90.0\",\"kg\""))
        assertTrue(result.contains("\"a, \"\"note\"\"\""))
        assertTrue(result.contains("\"2026-11-03\",\"water\",\"water\",\"500\""))
        assertFalse(result.contains("2026-11-04"))
        assertTrue(result.contains("\"Rice\",\"10.0\",\"50.0\",\"5.0\""))
        assertFalse(result.contains("Weight lifting"))
        assertFalse(result.contains("Private Name"))
    }

    @Test fun profileIsOptInAndTextCannotBecomeSpreadsheetFormula() {
        val result = exportHealthCsv(records, first, end, setOf(ExportCategory.Lifting, ExportCategory.Profile))
        assertTrue(result.contains("\"'=1+1\""))
        assertTrue(result.contains("\"profile\",\"height\",\"180.0\",\"cm\""))
        assertFalse(result.contains("Private Name"))
        assertFalse(result.contains("Rice"))
    }

    @Test fun emptyDateRangeProducesHeadersAndReversedDatesAreRejected() {
        val result = exportHealthCsv(records, first.minusDays(10), first.minusDays(1), setOf(ExportCategory.Water))
        assertEquals(5, result.lines().count { it.isNotEmpty() })
        assertTrue(result.contains("Missing dates mean no matching records, not necessarily zero."))
        assertThrows(IllegalArgumentException::class.java) { exportHealthCsv(records, end, first, setOf(ExportCategory.Weight)) }
    }
}
