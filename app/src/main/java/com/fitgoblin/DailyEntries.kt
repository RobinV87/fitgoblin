package com.fitgoblin

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

internal enum class ActivityKind(val label: String) {
    Cycling("Cycling · bike type not set"),
    RegularCycling("Regular bike · moderate effort"),
    ElectricCyclingLight("E-bike · light assistance"),
    ElectricCyclingHigh("E-bike · high assistance"),
    Lifting("Weight lifting"),
    Walking("Walking"),
}

internal fun ActivityKind.isCycling(): Boolean = this in setOf(ActivityKind.Cycling, ActivityKind.RegularCycling,
    ActivityKind.ElectricCyclingLight, ActivityKind.ElectricCyclingHigh)

@Entity(indices = [Index(value = ["day", "recordedAt"])])
internal data class WaterEntry(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val day: Long,
    val recordedAt: Long,
    val milliliters: Int,
)

@Entity(indices = [Index(value = ["day", "recordedAt"])])
internal data class ActivityEntry(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val day: Long,
    val recordedAt: Long,
    val kind: ActivityKind,
    val minutes: Int,
    val notes: String = "",
    val distanceKm: Double? = null,
    val speedKmh: Double? = null,
)

internal enum class HealthKind(val label: String, val unit: String, val dailySum: Boolean = false) {
    Sleep("Sleep", "min", true),
    Steps("Steps", "", true),
    Food("Food", "kcal", true),
    Waist("Waist", "cm"),
    Chest("Chest", "cm"),
    Hips("Hips", "cm"),
    UpperArm("Upper arm", "cm"),
    Thigh("Thigh", "cm"),
    BodyFat("Body fat", "%"),
}

@Entity(indices = [Index(value = ["day", "recordedAt"])])
internal data class HealthEntry(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val day: Long,
    val recordedAt: Long,
    val kind: HealthKind,
    val amount: Double,
    val note: String = "",
    val protein: Double? = null,
    val carbs: Double? = null,
    val fat: Double? = null,
)
