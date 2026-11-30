package com.fitgoblin

import com.google.gson.JsonParser
import org.junit.Assert.*
import org.junit.Test

class BackupFormatTest {
    private val data = Records(
        UserProfile(name = "Goblin", heightCm = 172.0, ageYears = 40, cyclingSpeedKmh = 23.5, defaultBikeKind = "ElectricCyclingHigh"),
        listOf(WeightEntry(id = 1, kg = 85.0, day = 100, recordedAt = 123, zoneId = "Europe/Amsterdam", notes = "note")),
        listOf(WaterEntry(id = 2, day = 100, recordedAt = 124, milliliters = 500)),
        listOf(ActivityEntry(id = 3, day = 100, recordedAt = 125, kind = ActivityKind.ElectricCyclingHigh, minutes = 0, distanceKm = 12.5, speedKmh = 23.5)),
        listOf(HealthEntry(id = 4, day = 100, recordedAt = 126, kind = HealthKind.Food, amount = 400.0, note = "Meal", protein = 10.0)),
        listOf(SavedFood(id = 5, name = "Meal", calories = 400.0, protein = 10.0)),
    )

    @Test fun roundTripsAllRecordsAndOptionalFields() {
        assertEquals(data, decodeBackup(encodeBackup(data)))
        assertEquals(Records(UserProfile(name = "New"), emptyList(), emptyList(), emptyList(), emptyList()),
            decodeBackup(encodeBackup(Records(UserProfile(name = "New"), emptyList(), emptyList(), emptyList(), emptyList()))))
    }

    @Test fun rejectsUnsupportedMissingWrongTypeAndDuplicateIds() {
        val source = encodeBackup(data)
        fun invalid(change: (com.google.gson.JsonObject) -> Unit) {
            val root = JsonParser.parseString(source).asJsonObject
            change(root)
            assertThrows(Exception::class.java) { decodeBackup(root.toString()) }
        }
        invalid { it.addProperty("version", 2) }
        invalid { it.getAsJsonObject("records").remove("health") }
        invalid { it.getAsJsonObject("records").getAsJsonObject("profile").addProperty("imperial", "false") }
        invalid { it.getAsJsonObject("records").getAsJsonArray("weights").add(it.getAsJsonObject("records").getAsJsonArray("weights")[0].deepCopy()) }
        invalid { it.getAsJsonObject("records").getAsJsonArray("activities")[0].asJsonObject.addProperty("kind", "UnknownRide") }
        assertThrows(Exception::class.java) { decodeBackup("not a backup") }
    }
}
