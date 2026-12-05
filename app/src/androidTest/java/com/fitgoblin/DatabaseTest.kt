package com.fitgoblin

import androidx.room.Room
import androidx.room.testing.MigrationTestHelper
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.util.UUID

@RunWith(AndroidJUnit4::class)
class DatabaseTest {
    @get:Rule
    val migrations = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        FitGoblinDatabase::class.java,
    )

    @Test fun everyHistoricalSchemaPreservesProfileAndWeight(): Unit = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        for (version in 1..5) {
            val file = "migration-${UUID.randomUUID()}.db"
            try {
                migrations.createDatabase(file, version).use { old ->
                    old.execSQL("INSERT INTO UserProfile (id, name, imperial, trackWeight) VALUES (1, 'Migration', 0, 1)")
                    old.execSQL("INSERT INTO WeightEntry (id, kg, recordedAt, day, zoneId, notes) VALUES (1, 84, 100, 1, 'UTC', 'preserve')")
                }
                val db = Room.databaseBuilder(context, FitGoblinDatabase::class.java, file).build()
                try {
                    kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { verifyDatabaseIntegrity(db) }
                    assertEquals("Migration", db.records().profile().first()?.name)
                    assertEquals("preserve", db.records().weights().first().single().notes)
                    assertEquals(84.0, db.records().weights().first().single().kg, 0.0001)
                } finally { db.close() }
            } finally { context.deleteDatabase(file) }
        }
    }

    @Test fun restoreFailureRollsBackAllRecords(): Unit = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val db = Room.inMemoryDatabaseBuilder(context, FitGoblinDatabase::class.java).build()
        try {
            val dao = db.records()
            dao.saveProfile(UserProfile(name = "Original"))
            dao.insert(WeightEntry(id = 10, kg = 80.0, recordedAt = 1, day = 1, zoneId = "UTC"))
            val duplicate = WeightEntry(id = 1, kg = 90.0, recordedAt = 2, day = 2, zoneId = "UTC")
            val invalid = Records(UserProfile(name = "Replacement"), listOf(duplicate, duplicate), emptyList(), emptyList(), emptyList())
            try { dao.replaceFromBackup(invalid); fail("Expected duplicate key to fail") } catch (_: android.database.sqlite.SQLiteConstraintException) { }
            assertEquals("Original", dao.profile().first()!!.name)
            assertEquals(80.0, dao.weights().first().single().kg, 0.0001)
            val good = invalid.copy(weights = listOf(duplicate))
            dao.replaceFromBackup(good)
            assertEquals("Replacement", dao.profile().first()!!.name)
            assertEquals(90.0, dao.weights().first().single().kg, 0.0001)
            assertEquals(good, dao.backupSnapshot())
        } finally { db.close() }
    }

    @Test fun migratesCyclingAndAddsReusableFoods(): Unit = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val file = "test-${UUID.randomUUID()}.db"
        try {
            migrations.createDatabase(file, 5).use { old ->
                old.execSQL("INSERT INTO UserProfile (id, name, imperial, trackWeight) VALUES (1, 'Test', 0, 1)")
                old.execSQL("INSERT INTO ActivityEntry (id, day, recordedAt, kind, minutes, notes, distanceKm) VALUES (1, 2, 100, 'ElectricCyclingHigh', 0, 'ride', 12.5)")
            }
            val database = Room.databaseBuilder(context, FitGoblinDatabase::class.java, file).build()
            try {
                val dao = database.records()
                val ride = dao.activities().first().single()
                assertEquals(12.5, ride.distanceKm!!, 0.0001)
                assertNull(ride.speedKmh)
                assertNull(dao.profile().first()!!.cyclingSpeedKmh)
                dao.saveFood(SavedFood(name = "Lunch", calories = 450.0, protein = 10.0))
                assertEquals("Lunch", dao.savedFoods().first().single().name)
            } finally { database.close() }
        } finally { context.deleteDatabase(file) }
    }

    @Test fun migratesExistingCyclingWithoutInventingDistance(): Unit = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val file = "test-${UUID.randomUUID()}.db"
        try {
            migrations.createDatabase(file, 4).use { old ->
                old.execSQL("INSERT INTO ActivityEntry (id, day, recordedAt, kind, minutes, notes) VALUES (1, 2, 100, 'ElectricCyclingHigh', 30, 'ride')")
            }
            val database = Room.databaseBuilder(context, FitGoblinDatabase::class.java, file).build()
            try {
                val dao = database.records()
                val ride = dao.activities().first().single()
                assertEquals(30, ride.minutes)
                assertNull(ride.distanceKm)
                dao.saveActivity(ride.copy(distanceKm = 12.5))
                assertEquals(12.5, dao.activities().first().single().distanceKm!!, 0.0001)
            } finally { database.close() }
        } finally { context.deleteDatabase(file) }
    }

    @Test fun migratesWeighInsAndStoresDailyTracking(): Unit = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val file = "test-${UUID.randomUUID()}.db"
        try {
            migrations.createDatabase(file, 1).use { old ->
                old.execSQL("INSERT INTO UserProfile (id, name, imperial, trackWeight) VALUES (1, 'Test', 0, 1)")
                old.execSQL("INSERT INTO WeightEntry (id, kg, recordedAt, day, zoneId, notes) VALUES (1, 84, 100, 1, 'UTC', '')")
            }

            val database = Room.databaseBuilder(context, FitGoblinDatabase::class.java, file).build()
            try {
                val dao = database.records()
                assertEquals("Test", dao.profile().first()?.name)
                assertEquals(listOf(84.0), dao.weights().first().map { it.kg })
                dao.saveHealth(HealthEntry(day = 2, recordedAt = 199, kind = HealthKind.Food, amount = 420.0, note = "Test meal", protein = 18.0))
                dao.saveWater(WaterEntry(day = 2, recordedAt = 200, milliliters = 250))
                dao.saveWater(WaterEntry(day = 2, recordedAt = 201, milliliters = 500))
                ActivityKind.entries.forEach { kind ->
                    dao.saveActivity(ActivityEntry(day = 2, recordedAt = 203, kind = kind, minutes = 25))
                }
            } finally {
                database.close()
            }

            val reopened = Room.databaseBuilder(context, FitGoblinDatabase::class.java, file).build()
            try {
                val dao = reopened.records()
                val food = dao.health().first().single()
                assertEquals(HealthKind.Food, food.kind)
                assertEquals(18.0, food.protein)
                assertNull(food.carbs)
                dao.saveHealth(food.copy(protein = 20.0))
                assertEquals(20.0, dao.health().first().single().protein)
                dao.deleteHealth(food)
                assertTrue(dao.health().first().isEmpty())

                val drinks = dao.water().first()
                assertEquals(listOf(500, 250), drinks.map { it.milliliters })
                dao.saveWater(drinks.first().copy(milliliters = 600))
                dao.deleteWater(drinks.last())
                assertEquals(listOf(600), dao.water().first().map { it.milliliters })

                val activities = dao.activities().first()
                assertEquals(ActivityKind.entries.toSet(), activities.map { it.kind }.toSet())
                val updated = activities.first().copy(minutes = 35, notes = "Updated")
                dao.saveActivity(updated)
                dao.deleteActivity(activities.last())
                assertEquals(listOf(updated) + activities.drop(1).dropLast(1), dao.activities().first())
            } finally {
                reopened.close()
            }
        } finally {
            context.deleteDatabase(file)
        }
    }

    @Test fun migratesVersionThreeProfileWithoutChangingExistingData(): Unit = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val file = "test-${UUID.randomUUID()}.db"
        try {
            migrations.createDatabase(file, 3).use { old ->
                old.execSQL("INSERT INTO UserProfile (id, name, imperial, trackWeight, goalKg) VALUES (1, 'Test', 1, 1, 75)")
                old.execSQL("INSERT INTO WeightEntry (id, kg, recordedAt, day, zoneId, notes) VALUES (1, 84, 100, 1, 'UTC', 'existing')")
            }
            val database = Room.databaseBuilder(context, FitGoblinDatabase::class.java, file).build()
            try {
                val dao = database.records()
                val profile = dao.profile().first()!!
                assertEquals("Test", profile.name)
                assertTrue(profile.imperial)
                assertEquals(75.0, profile.goalKg)
                assertNull(profile.heightCm)
                assertNull(profile.waterTargetMl)
                assertEquals("existing", dao.weights().first().single().notes)
                dao.saveProfile(profile.copy(heightCm = 170.0, ageYears = 35, estimateSex = "female",
                    activityLevel = "moderate", waterTargetMl = 1900, calorieTargetKcal = 2100))
            } finally {
                database.close()
            }
            val reopened = Room.databaseBuilder(context, FitGoblinDatabase::class.java, file).build()
            try {
                val profile = reopened.records().profile().first()!!
                assertEquals(170.0, profile.heightCm)
                assertEquals(35, profile.ageYears)
                assertEquals(1900, profile.waterTargetMl)
                assertEquals(2100, profile.calorieTargetKcal)
                assertEquals(1, reopened.records().weights().first().size)
            } finally {
                reopened.close()
            }
        } finally {
            context.deleteDatabase(file)
        }
    }

    @Test fun storesProfileAndEntriesAcrossDatabaseReopens(): Unit = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val file = "test-${UUID.randomUUID()}.db"
        val profile = UserProfile(name = "Trailwalker", imperial = true, goalKg = 80.0)
        val first = WeightEntry(kg = 86.4, recordedAt = 100, day = 1, zoneId = "UTC")
        val second = WeightEntry(kg = 86.2, recordedAt = 200, day = 2, zoneId = "UTC")
        try {
            val initial = Room.databaseBuilder(context, FitGoblinDatabase::class.java, file).build()
            try {
                initial.records().finishOnboarding(profile, first)
                initial.records().insert(second)
            } finally {
                initial.close()
            }

            val reopened = Room.databaseBuilder(context, FitGoblinDatabase::class.java, file).build()
            try {
                val dao = reopened.records()
                assertEquals(profile, dao.profile().first())
                val entries = dao.weights().first()
                assertEquals(listOf(86.2, 86.4), entries.map { it.kg })
                val updated = entries.first().copy(kg = 86.0, notes = "Morning")
                dao.update(updated)
                dao.delete(entries.last())
                assertEquals(listOf(updated), dao.weights().first())
            } finally {
                reopened.close()
            }
        } finally {
            context.deleteDatabase(file)
        }
    }
}
