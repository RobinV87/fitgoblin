package com.fitgoblin

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Entity(indices = [Index(value = ["day", "recordedAt"])])
internal data class WeightEntry(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val kg: Double,
    val recordedAt: Long,
    val day: Long,
    val zoneId: String,
    val notes: String = "",
)

@Entity
internal data class UserProfile(
    @PrimaryKey val id: Int = 1,
    val name: String,
    val imperial: Boolean = false,
    val trackWeight: Boolean = true,
    val goalKg: Double? = null,
    val waterTargetMl: Int? = null,
    val calorieTargetKcal: Int? = null,
    val heightCm: Double? = null,
    val ageYears: Int? = null,
    val estimateSex: String? = null,
    val activityLevel: String? = null,
    val cyclingSpeedKmh: Double? = null,
    val defaultBikeKind: String? = null,
)

@Entity
internal data class SavedFood(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val calories: Double,
    val protein: Double? = null,
    val carbs: Double? = null,
    val fat: Double? = null,
)

@Dao
internal interface FitGoblinDao {
    @Query("SELECT * FROM WeightEntry ORDER BY day DESC, recordedAt DESC, id DESC")
    fun weights(): Flow<List<WeightEntry>>

    @Query("SELECT * FROM UserProfile WHERE id = 1")
    fun profile(): Flow<UserProfile?>

    @Insert suspend fun insert(entry: WeightEntry)
    @Update suspend fun update(entry: WeightEntry)
    @Delete suspend fun delete(entry: WeightEntry)
    @Upsert suspend fun saveProfile(profile: UserProfile)

    @Query("SELECT * FROM WaterEntry ORDER BY day DESC, recordedAt DESC, id DESC")
    fun water(): Flow<List<WaterEntry>>

    @Query("SELECT * FROM ActivityEntry ORDER BY day DESC, recordedAt DESC, id DESC")
    fun activities(): Flow<List<ActivityEntry>>

    @Upsert suspend fun saveWater(entry: WaterEntry)
    @Delete suspend fun deleteWater(entry: WaterEntry)
    @Upsert suspend fun saveActivity(entry: ActivityEntry)
    @Delete suspend fun deleteActivity(entry: ActivityEntry)

    @Query("SELECT * FROM HealthEntry ORDER BY day DESC, recordedAt DESC, id DESC")
    fun health(): Flow<List<HealthEntry>>

    @Upsert suspend fun saveHealth(entry: HealthEntry)
    @Delete suspend fun deleteHealth(entry: HealthEntry)

    @Query("SELECT * FROM SavedFood ORDER BY name COLLATE NOCASE, id")
    fun savedFoods(): Flow<List<SavedFood>>
    @Upsert suspend fun saveFood(food: SavedFood)
    @Delete suspend fun deleteFood(food: SavedFood)

    @Query("SELECT * FROM UserProfile WHERE id = 1") suspend fun snapshotProfile(): UserProfile?
    @Query("SELECT * FROM WeightEntry") suspend fun snapshotWeights(): List<WeightEntry>
    @Query("SELECT * FROM WaterEntry") suspend fun snapshotWater(): List<WaterEntry>
    @Query("SELECT * FROM ActivityEntry") suspend fun snapshotActivities(): List<ActivityEntry>
    @Query("SELECT * FROM HealthEntry") suspend fun snapshotHealth(): List<HealthEntry>
    @Query("SELECT * FROM SavedFood") suspend fun snapshotFoods(): List<SavedFood>
    @Query("DELETE FROM UserProfile") suspend fun clearProfile()
    @Query("DELETE FROM WeightEntry") suspend fun clearWeights()
    @Query("DELETE FROM WaterEntry") suspend fun clearWater()
    @Query("DELETE FROM ActivityEntry") suspend fun clearActivities()
    @Query("DELETE FROM HealthEntry") suspend fun clearHealth()
    @Query("DELETE FROM SavedFood") suspend fun clearFoods()
    @Insert suspend fun insertWeights(entries: List<WeightEntry>)
    @Insert suspend fun insertWater(entries: List<WaterEntry>)
    @Insert suspend fun insertActivities(entries: List<ActivityEntry>)
    @Insert suspend fun insertHealth(entries: List<HealthEntry>)
    @Insert suspend fun insertFoods(entries: List<SavedFood>)

    @Transaction
    suspend fun backupSnapshot(): Records = Records(snapshotProfile(), snapshotWeights(), snapshotWater(),
        snapshotActivities(), snapshotHealth(), snapshotFoods())

    @Transaction
    suspend fun replaceFromBackup(records: Records) {
        val profile = requireNotNull(records.profile)
        clearProfile(); clearWeights(); clearWater(); clearActivities(); clearHealth(); clearFoods()
        saveProfile(profile)
        insertWeights(records.weights); insertWater(records.water); insertActivities(records.activities)
        insertHealth(records.health); insertFoods(records.savedFoods)
    }

    @Transaction
    suspend fun finishOnboarding(profile: UserProfile, initialWeight: WeightEntry?) {
        saveProfile(profile)
        initialWeight?.let { insert(it) }
    }
}

@Database(
    entities = [WeightEntry::class, UserProfile::class, WaterEntry::class, ActivityEntry::class, HealthEntry::class, SavedFood::class],
    version = 6,
    autoMigrations = [AutoMigration(from = 1, to = 2), AutoMigration(from = 2, to = 3), AutoMigration(from = 3, to = 4), AutoMigration(from = 4, to = 5), AutoMigration(from = 5, to = 6)],
)
internal abstract class FitGoblinDatabase : RoomDatabase() {
    abstract fun records(): FitGoblinDao
}
