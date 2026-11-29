package com.fitgoblin

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import java.util.UUID

@RunWith(AndroidJUnit4::class)
class DatabaseTest {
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
