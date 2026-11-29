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

    @Transaction
    suspend fun finishOnboarding(profile: UserProfile, initialWeight: WeightEntry?) {
        saveProfile(profile)
        initialWeight?.let { insert(it) }
    }
}

@Database(
    entities = [WeightEntry::class, UserProfile::class, WaterEntry::class, ActivityEntry::class],
    version = 2,
    autoMigrations = [AutoMigration(from = 1, to = 2)],
)
internal abstract class FitGoblinDatabase : RoomDatabase() {
    abstract fun records(): FitGoblinDao
}
