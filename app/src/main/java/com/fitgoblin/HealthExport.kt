package com.fitgoblin

import java.time.Instant
import java.time.LocalDate

internal enum class ExportCategory(val label: String) {
    Weight("Weight"), Water("Water"), Cycling("Cycling"), Lifting("Weight lifting"), Walking("Walking"),
    Food("Food and macros"), Sleep("Sleep"), Steps("Steps"), Measurements("Body measurements"), Profile("Profile details")
}

// Text cells are escaped for CSV and protected from spreadsheet formula execution.
private fun csvCell(value: String): String {
    val safe = if (value.trimStart().firstOrNull() in listOf('=', '+', '-', '@', '\t', '\r', '\n')) "'$value" else value
    return "\"${safe.replace("\"", "\"\"")}\""
}

internal fun exportHealthCsv(records: Records, start: LocalDate, end: LocalDate, selected: Set<ExportCategory>): String {
    require(!end.isBefore(start))
    val rows = mutableListOf<List<String>>()
    fun row(day: Long?, category: String, type: String, value: String, unit: String = "", notes: String = "",
        protein: Double? = null, carbs: Double? = null, fat: Double? = null, recordedAt: Long? = null, zone: String = "") {
        rows += listOf(day?.let { LocalDate.ofEpochDay(it).toString() }.orEmpty(), category, type, value, unit, notes,
            protein?.toString().orEmpty(), carbs?.toString().orEmpty(), fat?.toString().orEmpty(),
            recordedAt?.let { Instant.ofEpochMilli(it).toString() }.orEmpty(), zone)
    }
    row(null, "export", "start date", start.toString())
    row(null, "export", "end date", end.toString())
    row(null, "export", "selected data", ExportCategory.entries.filter { it in selected }.joinToString(", ") { it.label })
    row(null, "export", "interpretation", "Missing dates mean no matching records, not necessarily zero.")
    val range = start.toEpochDay()..end.toEpochDay()
    if (ExportCategory.Weight in selected) records.weights.filter { it.day in range }.forEach {
        row(it.day, "weight", "weight", it.kg.toString(), "kg", it.notes, recordedAt = it.recordedAt, zone = it.zoneId)
    }
    if (ExportCategory.Water in selected) records.water.filter { it.day in range }.forEach {
        row(it.day, "water", "water", it.milliliters.toString(), "mL", recordedAt = it.recordedAt)
    }
    records.activities.filter { it.day in range }.forEach {
        val category = when (it.kind) {
            ActivityKind.Cycling, ActivityKind.RegularCycling, ActivityKind.ElectricCyclingLight, ActivityKind.ElectricCyclingHigh -> ExportCategory.Cycling
            ActivityKind.Lifting -> ExportCategory.Lifting
            ActivityKind.Walking -> ExportCategory.Walking
        }
        if (category in selected) {
            if (it.minutes > 0) row(it.day, "training", it.kind.label, it.minutes.toString(), "min", it.notes, recordedAt = it.recordedAt)
            it.distanceKm?.let { km -> row(it.day, "training distance", it.kind.label, km.toString(), "km", it.notes, recordedAt = it.recordedAt) }
            cyclingCalories(it, records.profile, records.weights)?.let { kcal ->
                row(it.day, "training estimate", it.kind.label, kcal.toString(), "kcal", "Estimated total energy including rest; MET-based${if (it.minutes == 0) "; assumes ${cyclingSpeed(it)} km/h average" else ""}", recordedAt = it.recordedAt)
            }
        }
    }
    records.health.filter { it.day in range }.forEach {
        val category = when (it.kind) {
            HealthKind.Food -> ExportCategory.Food
            HealthKind.Sleep -> ExportCategory.Sleep
            HealthKind.Steps -> ExportCategory.Steps
            else -> ExportCategory.Measurements
        }
        if (category in selected) row(it.day, category.name.lowercase(), it.kind.label, it.amount.toString(),
            if (it.kind == HealthKind.Steps) "steps" else it.kind.unit,
            it.note, it.protein, it.carbs, it.fat, it.recordedAt)
    }
    if (ExportCategory.Profile in selected) records.profile?.let { profile ->
        fun detail(name: String, value: Any?, unit: String = "") { value?.let { row(null, "profile", name, it.toString(), unit) } }
        detail("height", profile.heightCm, "cm")
        detail("age", profile.ageYears, "years")
        detail("estimate sex", profile.estimateSex)
        detail("activity level", profile.activityLevel)
        detail("usual e-bike speed", profile.cyclingSpeedKmh, "km/h")
        detail("default bike type", profile.defaultBikeKind)
        detail("target weight", profile.goalKg, "kg")
        detail("calorie target override", profile.calorieTargetKcal, "kcal")
        detail("water target override", profile.waterTargetMl, "mL")
    }
    val header = listOf("date", "category", "type", "value", "unit", "notes", "protein_g", "carbs_g", "fat_g", "recorded_at_utc", "recorded_time_zone")
    return (listOf(header) + rows.sortedWith(compareBy({ it[0] }, { it[9] }, { it[1] }, { it[2] })))
        .joinToString("\r\n", postfix = "\r\n") { fields -> fields.joinToString(",") { csvCell(it) } }
}
