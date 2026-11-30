package com.fitgoblin

import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate

class CyclingCaloriesTest {
    private val profile = UserProfile(name = "Rider")
    private val weight = WeightEntry(kg = 80.0, day = 5, recordedAt = 1, zoneId = "UTC")
    private val ride = ActivityEntry(day = 5, recordedAt = 2, kind = ActivityKind.RegularCycling, minutes = 60)

    @Test fun computesGrossCaloriesUsingTheSelectedRideAndWeight() {
        assertEquals(588, cyclingCalories(ride, profile, listOf(weight)))
        assertEquals(504, cyclingCalories(ride.copy(kind = ActivityKind.ElectricCyclingLight), profile, listOf(weight)))
        assertEquals(336, cyclingCalories(ride.copy(kind = ActivityKind.ElectricCyclingHigh), profile, listOf(weight)))
        assertEquals(662, cyclingCalories(ride, profile, listOf(weight, weight.copy(kg = 90.0, recordedAt = 2), weight.copy(kg = 150.0, day = 6))))
    }

    @Test fun doesNotInventBikeTypeOrUseUnavailableWeight() {
        assertNull(cyclingCalories(ride.copy(kind = ActivityKind.Cycling), profile, listOf(weight)))
        assertNull(cyclingCalories(ride, profile, listOf(weight.copy(day = 6))))
        assertNull(cyclingCalories(ride, profile.copy(trackWeight = false), listOf(weight)))
        assertNull(cyclingCalories(ride.copy(minutes = 0), profile, listOf(weight)))
    }

    @Test fun cyclingChartsAndBadgesIncludeBothBikeTypes() {
        val rides = listOf(ride, ride.copy(day = 6, kind = ActivityKind.ElectricCyclingHigh),
            ride.copy(day = 7, kind = ActivityKind.Cycling))
        val records = Records(profile, listOf(weight), emptyList(), rides, emptyList())
        assertEquals(3, statDays(records, StatMetric.Cycling).size)
        assertEquals(1, statDays(records, StatMetric.RegularCycling).size)
        assertEquals(1, statDays(records, StatMetric.ElectricCycling).size)
        assertEquals(3, achievementGroups(records, 7).flatMap { it.badges }.first { it.name == "Road rider" }.days)
    }

    @Test fun cyclingExportIncludesTheEstimateOnlyWhenCyclingIsSelected() {
        val records = Records(profile, listOf(weight), emptyList(), listOf(ride.copy(kind = ActivityKind.ElectricCyclingHigh)), emptyList())
        val date = LocalDate.ofEpochDay(5)
        val exported = exportHealthCsv(records, date, date, setOf(ExportCategory.Cycling))
        assertTrue(exported.contains("\"training estimate\",\"E-bike · high assistance\",\"336\",\"kcal\""))
        assertFalse(exportHealthCsv(records, date, date, setOf(ExportCategory.Water)).contains("training estimate"))
    }

    @Test fun distanceOnlyHighAssistUsesAssumedMovingSpeedAndTimeOverridesIt() {
        val distanceRide = ride.copy(kind = ActivityKind.ElectricCyclingHigh, minutes = 0, distanceKm = 25.5)
        assertEquals(336, cyclingCalories(distanceRide, profile, listOf(weight)))
        assertEquals(168, cyclingCalories(distanceRide.copy(minutes = 30), profile, listOf(weight)))
        assertNull(cyclingCalories(distanceRide.copy(kind = ActivityKind.RegularCycling), profile, listOf(weight)))
        assertNull(cyclingCalories(distanceRide.copy(distanceKm = null), profile, listOf(weight)))
        val records = Records(profile, listOf(weight), emptyList(), listOf(distanceRide, ride), emptyList())
        assertEquals(listOf(StatDay(5, 25.5, 1, true)), statDays(records, StatMetric.CyclingDistance))
        assertEquals(listOf(StatDay(5, 60.0, 1, true)), statDays(records, StatMetric.Cycling))
        val csv = exportHealthCsv(records, LocalDate.ofEpochDay(5), LocalDate.ofEpochDay(5), setOf(ExportCategory.Cycling))
        assertTrue(csv.contains("\"training distance\",\"E-bike · high assistance\",\"25.5\",\"km\""))
        assertTrue(csv.contains("assumes 25.5 km/h average"))
        assertFalse(csv.contains("\"training\",\"E-bike · high assistance\",\"0\",\"min\""))
    }

    @Test fun rideSpeedIsIndependentOfLaterProfileChangesAndActualTimeWins() {
        val distanceRide = ride.copy(kind = ActivityKind.ElectricCyclingHigh, minutes = 0, distanceKm = 20.0, speedKmh = 20.0)
        assertEquals(336, cyclingCalories(distanceRide, profile.copy(cyclingSpeedKmh = 30.0), listOf(weight)))
        assertEquals(168, cyclingCalories(distanceRide.copy(minutes = 30), profile, listOf(weight)))
        assertEquals(336, cyclingCalories(distanceRide.copy(kind = ActivityKind.ElectricCyclingHigh), profile, listOf(weight)))
    }
}
