package com.fitgoblin

import org.junit.Assert.*
import org.junit.Test

class AdventureTest {
    private val records = Records(UserProfile(name = "Goblin"), emptyList(), emptyList(), emptyList(), emptyList())

    @Test fun startsInTheBurrowAndAdvancesAtSevenDistinctDays() {
        val start = adventureProgress(records, 100)
        assertEquals(1, start.level)
        assertEquals("Starting Burrow", start.chapter.name)
        assertEquals(0, start.levelProgress)
        val water = (1L..7L).map { WaterEntry(id = it, day = it, recordedAt = it, milliliters = 250) }
        val updated = adventureProgress(records.copy(water = water + water.first()), 100)
        assertEquals(7, updated.days)
        assertEquals(2, updated.level)
        assertEquals("Emberwood Forest", updated.chapter.name)
        assertEquals(0, updated.levelProgress)
        assertEquals(14, updated.next!!.startDay - updated.days)
    }

    @Test fun combinesTypesExcludesFutureAndReflectsRemovedRecords() {
        val weight = WeightEntry(kg = 80.0, day = 1, recordedAt = 1, zoneId = "UTC")
        val walk = ActivityEntry(day = 1, recordedAt = 1, kind = ActivityKind.Walking, minutes = 30)
        val food = HealthEntry(day = 2, recordedAt = 2, kind = HealthKind.Food, amount = 100.0)
        val future = WaterEntry(day = 100, recordedAt = 100, milliliters = 250)
        val withLogs = records.copy(weights = listOf(weight), activities = listOf(walk), health = listOf(food), water = listOf(future))
        assertEquals(2, adventureProgress(withLogs, 2).days)
        assertEquals(1, adventureProgress(withLogs.copy(health = emptyList()), 2).days)
        assertEquals(2, adventureProgress(withLogs.copy(profile = records.profile!!.copy(trackWeight = false)), 2).days)
    }

    @Test fun finalChapterKeepsLeveling() {
        val water = (1L..77L).map { WaterEntry(day = it, recordedAt = it, milliliters = 250) }
        val progress = adventureProgress(records.copy(water = water), 100)
        assertEquals("Adventurers' Guild", progress.chapter.name)
        assertNull(progress.next)
        assertEquals(12, progress.level)
    }
}
