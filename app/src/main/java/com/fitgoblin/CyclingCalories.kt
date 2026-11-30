package com.fitgoblin

import kotlin.math.roundToInt

/** Gross energy, including resting energy. METs: 2024 Adult Compendium, bicycling codes 01016/01084/01088. */
internal fun cyclingCalories(entry: ActivityEntry, profile: UserProfile?, weights: List<WeightEntry>): Int? {
    val met = when (entry.kind) {
        ActivityKind.RegularCycling -> 7.0
        ActivityKind.ElectricCyclingLight -> 6.0
        ActivityKind.ElectricCyclingHigh -> 4.0
        else -> return null
    }
    if (profile?.trackWeight != true || entry.minutes !in 1..1440) return null
    val kg = weights.asSequence().filter { it.day <= entry.day }
        .maxWithOrNull(compareBy<WeightEntry>({ it.day }, { it.recordedAt }, { it.id }))?.kg ?: return null
    if (!kg.isFinite() || kg <= 0.0) return null
    val calories = met * 3.5 * kg / 200.0 * entry.minutes
    return calories.takeIf { it.isFinite() && it <= Int.MAX_VALUE }?.roundToInt()
}
