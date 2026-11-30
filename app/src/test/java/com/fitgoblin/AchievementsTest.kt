package com.fitgoblin

import org.junit.Assert.*
import org.junit.Test

class AchievementsTest {
    private val profile = UserProfile(name = "Test")
    private val empty = Records(profile, emptyList(), emptyList(), emptyList(), emptyList())
    private fun badge(records: Records, name: String, today: Long = 20) =
        achievementGroups(records, today).flatMap { it.badges }.first { it.name == name }

    @Test fun repeatableWeightBadgesCountDaysNotWeightDirection() {
        val weights = (1L..11L).map { day -> WeightEntry(id = day, kg = 100.0 + day,
            recordedAt = day, day = day, zoneId = "UTC") }
        val records = empty.copy(weights = weights + weights.first().copy(id = 99))
        assertEquals(1, badge(records, "First check-in").earned)
        assertEquals(2, badge(records, "Steady check-ins").earned)
        assertEquals(1, badge(records, "Steady check-ins").progress)
        assertEquals(1, badge(records.copy(weights = weights.take(9)), "Steady check-ins").earned)
        assertTrue(achievementGroups(records.copy(profile = profile.copy(trackWeight = false)), 20)
            .none { it.title == "Weight check-ins" })
    }

    @Test fun trainingUsesDistinctDaysAndSeparateTypesExcludingFuture() {
        val walks = (1L..10L).map { ActivityEntry(id = it, day = it, recordedAt = it,
            kind = ActivityKind.Walking, minutes = 10) }
        val bike = ActivityEntry(id = 20, day = 1, recordedAt = 20, kind = ActivityKind.Cycling, minutes = 10)
        val records = empty.copy(activities = walks + bike)
        assertEquals(2, badge(records, "Moving forward").earned)
        assertEquals(2, badge(records, "Trail walker").earned)
        assertEquals(0, badge(records, "Road rider").earned)
        assertEquals(1, badge(records, "Road rider").progress)
        assertEquals(1, badge(records, "Trail walker", today = 5).earned)
        assertEquals(0, badge(records, "Trail walker", today = 5).progress)
    }

    @Test fun noRecordsStayLockedAndHabitsCountDistinctDays() {
        assertEquals(0, badge(empty, "First adventure").earned)
        val water = (1L..5L).map { WaterEntry(id = it, day = it, recordedAt = it, milliliters = 250) }
        assertEquals(1, badge(empty.copy(water = water + water.first().copy(id = 8)), "Water keeper").earned)
        assertEquals(0, badge(empty.copy(water = water.take(4)), "Water keeper").earned)
    }
}
