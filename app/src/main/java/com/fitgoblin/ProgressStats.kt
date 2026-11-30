package com.fitgoblin

import java.text.NumberFormat
import java.time.LocalDate

internal enum class StatMetric(val label: String, val unit: String, val total: Boolean = true) {
    Weight("Weight", "kg", false),
    Water("Water", "mL"),
    Activity("All activity", "min"),
    Cycling("Cycling", "min"),
    CyclingDistance("Cycling distance", "km"),
    RegularCycling("Regular bike", "min"),
    ElectricCycling("E-bike", "min"),
    Lifting("Weight lifting", "min"),
    Walking("Walking", "min"),
    Sleep("Sleep", "min"),
    Steps("Steps", ""),
    Energy("Calories", "kcal"),
    Protein("Protein", "g"),
    Carbs("Carbs", "g"),
    Fat("Fat", "g"),
    Waist("Waist", "cm", false),
    Chest("Chest", "cm", false),
    Hips("Hips", "cm", false),
    UpperArm("Upper arm", "cm", false),
    Thigh("Thigh", "cm", false),
    BodyFat("Body fat", "%", false),
}

internal enum class StatRange(val label: String) {
    Week("Last 7 days"),
    Month("Last 30 days"),
    SevenWeeks("Last 7 weeks"),
    Quarter("Last 90 days"),
    HalfYear("Last 6 months"),
    Year("Last year"),
    All("All time");

    fun start(today: LocalDate): Long? = when (this) {
        Week -> today.minusDays(6)
        Month -> today.minusDays(29)
        SevenWeeks -> today.minusDays(48)
        Quarter -> today.minusDays(89)
        HalfYear -> today.minusMonths(6).plusDays(1)
        Year -> today.minusYears(1).plusDays(1)
        All -> null
    }?.toEpochDay()
}

internal data class StatDay(val day: Long, val value: Double, val entries: Int, val incomplete: Boolean = false)
internal data class StatBucket(val start: Long, val end: Long, val value: Double?)

internal fun statDays(records: Records, metric: StatMetric): List<StatDay> = when (metric) {
    StatMetric.Weight -> records.weights.groupBy { it.day }.map { (day, entries) ->
        val latest = entries.maxWith(compareBy({ it.recordedAt }, { it.id }))
        StatDay(day, latest.kg, entries.size)
    }
    StatMetric.Water -> records.water.groupBy { it.day }.map { (day, entries) ->
        StatDay(day, entries.sumOf { it.milliliters.toLong() }.toDouble(), entries.size)
    }
    StatMetric.CyclingDistance -> records.activities.filter { it.kind.isCycling() }.groupBy { it.day }.mapNotNull { (day, entries) ->
        val distances = entries.mapNotNull { it.distanceKm }
        if (distances.isEmpty()) null else StatDay(day, distances.sum(), distances.size, distances.size < entries.size)
    }
    StatMetric.Activity, StatMetric.Walking, StatMetric.Cycling, StatMetric.RegularCycling, StatMetric.ElectricCycling, StatMetric.Lifting -> {
        records.activities.filter { entry -> when (metric) {
            StatMetric.Walking -> entry.kind == ActivityKind.Walking
            StatMetric.Cycling -> entry.kind.isCycling()
            StatMetric.RegularCycling -> entry.kind == ActivityKind.RegularCycling
            StatMetric.ElectricCycling -> entry.kind == ActivityKind.ElectricCyclingLight || entry.kind == ActivityKind.ElectricCyclingHigh
            StatMetric.Lifting -> entry.kind == ActivityKind.Lifting
            else -> true
        } }.groupBy { it.day }.mapNotNull { (day, entries) ->
            val known = entries.filter { it.minutes > 0 }
            if (known.isEmpty()) null else StatDay(day, known.sumOf { it.minutes.toLong() }.toDouble(), known.size, known.size < entries.size)
        }
    }
    StatMetric.Protein -> macroDays(records.health) { it.protein }
    StatMetric.Carbs -> macroDays(records.health) { it.carbs }
    StatMetric.Fat -> macroDays(records.health) { it.fat }
    else -> {
        val kind = if (metric == StatMetric.Energy) HealthKind.Food else HealthKind.valueOf(metric.name)
        records.health.filter { it.kind == kind }.groupBy { it.day }.map { (day, entries) ->
            val value = if (kind.dailySum) entries.sumOf { it.amount }
            else entries.maxWith(compareBy({ it.recordedAt }, { it.id })).amount
            StatDay(day, value, entries.size)
        }
    }
}.sortedBy { it.day }

private fun macroDays(entries: List<HealthEntry>, value: (HealthEntry) -> Double?): List<StatDay> =
    entries.filter { it.kind == HealthKind.Food }.groupBy { it.day }.mapNotNull { (day, foods) ->
        val logged = foods.mapNotNull(value)
        if (logged.isEmpty()) null else StatDay(day, logged.sum(), logged.size, incomplete = logged.size < foods.size)
    }

internal fun statBuckets(days: List<StatDay>, start: Long, end: Long, total: Boolean): List<StatBucket> {
    val span = end - start + 1
    val width = when {
        span <= 31 -> 1
        span <= 217 -> 7
        else -> maxOf(14, (span + 30) / 31)
    }.toLong()
    val byBucket = days.filter { it.day in start..end }.groupBy { (it.day - start) / width }
    return (0..(span - 1) / width).map { index ->
        val first = start + index * width
        val amounts = byBucket[index]?.map { it.value }
        val value = amounts?.let { if (total) it.sum() else it.average() }
        StatBucket(first, minOf(first + width - 1, end), value)
    }
}

internal fun formatStat(value: Double, unit: String, grouping: Boolean = true): String {
    val number = NumberFormat.getNumberInstance().apply {
        maximumFractionDigits = 2
        isGroupingUsed = grouping
    }.format(value)
    return when (unit) {
        "" -> number
        "%" -> "$number%"
        else -> "$number $unit"
    }
}
