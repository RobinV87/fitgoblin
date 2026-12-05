package com.fitgoblin

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.room.Room
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal data class Records(
    val profile: UserProfile?,
    val weights: List<WeightEntry>,
    val water: List<WaterEntry>,
    val activities: List<ActivityEntry>,
    val health: List<HealthEntry>,
    val savedFoods: List<SavedFood> = emptyList(),
)

internal class FitGoblinViewModel(
    application: Application,
    private val state: SavedStateHandle,
) : AndroidViewModel(application) {
    private val database = Room.databaseBuilder(application, FitGoblinDatabase::class.java, "fitgoblin.db").build()
    private val dao = database.records()
    private val recovery = RecoverySnapshot(application.noBackupFilesDir)
    private val _hasRecovery = MutableStateFlow(recovery.exists())
    val hasRecovery = _hasRecovery.asStateFlow()
    suspend fun recoveryPreview(): Records = withContext(Dispatchers.IO) { recovery.read() }
    private val readKey = MutableStateFlow(0)
    @OptIn(ExperimentalCoroutinesApi::class)
    val records = readKey.flatMapLatest {
        flow {
            withContext(Dispatchers.IO) { verifyDatabaseIntegrity(database) }
            emitAll(combine(combine(dao.profile(), dao.weights(), dao.water(), dao.activities(), dao.health()) { profile, weights, water, activities, health ->
            Records(profile, weights, water, activities, health)
        }, dao.savedFoods()) { records, foods -> Result.success(records.copy(savedFoods = foods)) })
        }.catch { emit(Result.failure(it)) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    private val _saving = MutableStateFlow(false)
    val saving = _saving.asStateFlow()
    val weightRevision = state.getStateFlow("weightRevision", 0L)

    val dailyRevision = state.getStateFlow("dailyRevision", 0L)
    val restoreRevision = state.getStateFlow("restoreRevision", 0L)

    fun saveWater(entry: WaterEntry, completed: (Boolean) -> Unit) =
        writeDaily(completed) { dao.saveWater(entry) }

    fun deleteWater(entry: WaterEntry, completed: (Boolean) -> Unit) =
        writeDaily(completed) { dao.deleteWater(entry) }

    fun saveActivity(entry: ActivityEntry, completed: (Boolean) -> Unit) =
        writeDaily(completed) { dao.saveActivity(entry) }

    fun deleteActivity(entry: ActivityEntry, completed: (Boolean) -> Unit) =
        writeDaily(completed) { dao.deleteActivity(entry) }

    fun saveHealth(entry: HealthEntry, completed: (Boolean) -> Unit) =
        writeDaily(completed) { dao.saveHealth(entry) }

    fun deleteHealth(entry: HealthEntry, completed: (Boolean) -> Unit) =
        writeDaily(completed) { dao.deleteHealth(entry) }

    fun saveFood(food: SavedFood, completed: (Boolean) -> Unit) = write(completed) { dao.saveFood(food) }
    fun deleteFood(food: SavedFood, completed: (Boolean) -> Unit) = write(completed) { dao.deleteFood(food) }

    suspend fun backupSnapshot(): Records = dao.backupSnapshot()

    fun restoreBackup(records: Records, completed: (Boolean) -> Unit) = write({ success ->
        if (success) {
            state["weightRevision"] = weightRevision.value + 1
            state["dailyRevision"] = dailyRevision.value + 1
            state["restoreRevision"] = restoreRevision.value + 1
        }
        completed(success)
    }) {
        val current = dao.backupSnapshot()
        if (current.profile != null) {
            withContext(Dispatchers.IO) { recovery.save(current) }
            _hasRecovery.value = true
        } else {
            check(current.weights.isEmpty() && current.water.isEmpty() && current.activities.isEmpty() && current.health.isEmpty() && current.savedFoods.isEmpty()) { "Cannot snapshot records without profile" }
        }
        dao.replaceFromBackup(records)
    }

    private fun writeDaily(completed: (Boolean) -> Unit, action: suspend () -> Unit) =
        write({ success ->
            if (success) state["dailyRevision"] = dailyRevision.value + 1
            completed(success)
        }, action)

    fun retry() { readKey.value++ }

    fun saveProfile(profile: UserProfile, initial: WeightEntry?, onboarding: Boolean, completed: (Boolean) -> Unit) =
        write(completed) {
            if (onboarding) dao.finishOnboarding(profile, initial) else dao.saveProfile(profile)
        }

    fun saveWeight(entry: WeightEntry, completed: (Boolean) -> Unit) = writeWeight(completed) {
        if (entry.id == 0L) dao.insert(entry) else dao.update(entry)
    }

    fun deleteWeight(entry: WeightEntry, completed: (Boolean) -> Unit) =
        writeWeight(completed) { dao.delete(entry) }

    private fun writeWeight(completed: (Boolean) -> Unit, action: suspend () -> Unit) =
        write({ success ->
            if (success) state["weightRevision"] = weightRevision.value + 1
            completed(success)
        }, action)

    private fun write(completed: (Boolean) -> Unit, action: suspend () -> Unit) {
        if (_saving.value) return
        _saving.value = true
        viewModelScope.launch {
            val success = try {
                action()
                true
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                false
            } finally {
                _saving.value = false
            }
            completed(success)
        }
    }
}
