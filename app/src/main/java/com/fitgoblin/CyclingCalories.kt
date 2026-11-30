package com.fitgoblin

import kotlin.math.roundToInt

internal fun cyclingSpeed(entry: ActivityEntry): Double? = entry.speedKmh?.takeIf { it.isFinite() && it in 1.0..100.0 }
    ?: if (entry.kind == ActivityKind.ElectricCyclingHigh) 25.5 else null

/** Gross energy, including resting energy. METs: 2024 Adult Compendium, bicycling codes 01016/01084/01088. */
internal fun cyclingCalories(entry: ActivityEntry, profile: UserProfile?, weights: List<WeightEntry>): Int? {
    val met = when (entry.kind) {
        ActivityKind.RegularCycling -> 7.0
        ActivityKind.ElectricCyclingLight -> 6.0
        ActivityKind.ElectricCyclingHigh -> 4.0
        else -> return null
    }
    val minutes = when {
        entry.minutes in 1..1440 -> entry.minutes.toDouble()
        entry.minutes == 0 && cyclingSpeed(entry) != null && entry.distanceKm != null &&
            entry.distanceKm.isFinite() && entry.distanceKm > 0.0 -> entry.distanceKm / cyclingSpeed(entry)!! * 60
        else -> return null
    }
    if (profile?.trackWeight != true) return null
    val kg = weights.asSequence().filter { it.day <= entry.day }
        .maxWithOrNull(compareBy<WeightEntry>({ it.day }, { it.recordedAt }, { it.id }))?.kg ?: return null
    if (!kg.isFinite() || kg <= 0.0) return null
    val calories = met * 3.5 * kg / 200.0 * minutes
    return calories.takeIf { it.isFinite() && it <= Int.MAX_VALUE }?.roundToInt()
}
