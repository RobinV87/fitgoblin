package com.fitgoblin

import java.time.LocalDate
import java.util.Locale

internal const val POUNDS_PER_KILOGRAM = 2.2046226218

internal fun parseWeight(input: String, imperial: Boolean, locale: Locale): Double? {
    val decimal = java.text.DecimalFormatSymbols.getInstance(locale).decimalSeparator
    val normalized = input.trim().replace(decimal, '.')
    if (!normalized.matches(Regex("[0-9]+(\\.[0-9]+)?"))) return null
    val value = normalized.toDoubleOrNull() ?: return null
    val kg = if (imperial) value / POUNDS_PER_KILOGRAM else value
    return kg.takeIf { it.isFinite() && it > 0 && it <= 1500 }
}

internal fun averageForWeek(entries: List<WeightEntry>, today: LocalDate): Double? {
    val start = today.minusDays(6).toEpochDay()
    val days = entries.filter { it.day in start..today.toEpochDay() }
    return days.takeIf { it.isNotEmpty() }?.map { it.kg }?.average()
}

internal fun goalProgress(baseline: Double?, current: Double?, target: Double?): Float? {
    if (baseline == null || current == null || target == null) return null
    if (baseline == target) return if (current == target) 1f else 0f
    return ((current - baseline) / (target - baseline)).coerceIn(0.0, 1.0).toFloat()
}

internal fun formatWeight(kg: Double, imperial: Boolean, digits: Int = 1): String =
    String.format(Locale.getDefault(), "%.${digits}f", displayWeight(kg, imperial))

internal fun displayWeight(kg: Double, imperial: Boolean): Double =
    if (imperial) kg * POUNDS_PER_KILOGRAM else kg
