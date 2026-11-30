package com.fitgoblin

import org.junit.Assert.*
import org.junit.Test

class IntakeEstimatesTest {
    private val base = UserProfile(name = "Test", heightCm = 170.0, ageYears = 35, estimateSex = "female", activityLevel = "moderate")
    private val weight = WeightEntry(kg = 80.0, recordedAt = 1, day = 4, zoneId = "UTC")

    @Test fun usesLatestEligibleWeightAndAdultInputs() {
        val later = weight.copy(kg = 90.0, recordedAt = 3, day = 6)
        assertEquals(2366, targetsForDay(base, listOf(later, weight), 4).calories)
        assertEquals(1600, targetsForDay(base, listOf(weight), 4).water)
        assertNull(targetsForDay(base, listOf(weight), 3).calories)
        assertNull(targetsForDay(base.copy(ageYears = 17), listOf(weight), 4).calories)
        assertNull(targetsForDay(base.copy(estimateSex = null), listOf(weight), 4).water)
        assertNull(targetsForDay(base.copy(trackWeight = false), listOf(weight), 4).calories)
    }

    @Test fun overridesEstimatesAndComputesBmi() {
        val profile = base.copy(calorieTargetKcal = 2100, waterTargetMl = 1800)
        assertEquals(2100, targetsForDay(profile, emptyList(), 4).calories)
        assertEquals(1800, targetsForDay(profile, emptyList(), 4).water)
        assertEquals(27.68166, bodyMassIndex(80.0, 170.0)!!, 0.0001)
        assertNull(bodyMassIndex(80.0, 0.0))
    }

    @Test fun weightGoalAdjustsEstimateAndReturnsToMaintenance() {
        assertEquals(2129, targetsForDay(base.copy(goalKg = 70.0), listOf(weight), 4).calories)
        assertEquals(2603, targetsForDay(base.copy(goalKg = 90.0), listOf(weight), 4).calories)
        assertEquals(2366, targetsForDay(base.copy(goalKg = 80.0), listOf(weight), 4).calories)
        assertEquals(2100, targetsForDay(base.copy(goalKg = 70.0, calorieTargetKcal = 2100), listOf(weight), 4).calories)
        val lightWeight = weight.copy(kg = 50.0)
        assertEquals(targetsForDay(base, listOf(lightWeight), 4).calories,
            targetsForDay(base.copy(goalKg = 45.0), listOf(lightWeight), 4).calories)
    }

    @Test fun bandsAreInclusiveAtTheirDocumentedBoundaries() {
        assertEquals(IntakeBand.FarBelow, intakeBand(79.9, 100))
        assertEquals(IntakeBand.Below, intakeBand(80.0, 100))
        assertEquals(IntakeBand.OnTarget, intakeBand(95.0, 100))
        assertEquals(IntakeBand.OnTarget, intakeBand(105.0, 100))
        assertEquals(IntakeBand.Above, intakeBand(120.0, 100))
        assertEquals(IntakeBand.FarAbove, intakeBand(120.1, 100))
        assertNull(intakeBand(Double.NaN, 100))
        assertNull(intakeBand(20.0, 0))
    }
}
