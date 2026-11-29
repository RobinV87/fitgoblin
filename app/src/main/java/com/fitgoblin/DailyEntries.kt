package com.fitgoblin

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

internal enum class ActivityKind(val label: String) {
    Cycling("Cycling"),
    Lifting("Weight lifting"),
    Walking("Walking"),
}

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
)
