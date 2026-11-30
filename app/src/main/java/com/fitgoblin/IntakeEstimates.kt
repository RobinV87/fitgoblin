package com.fitgoblin

import kotlin.math.roundToInt

internal data class IntakeTargets(val calories: Int?, val water: Int?, val calorieSource: String?, val waterSource: String?)

internal fun bodyMassIndex(weightKg: Double?, heightCm: Double?): Double? {
    if (weightKg == null || heightCm == null || !weightKg.isFinite() || !heightCm.isFinite() ||
        weightKg <= 0 || heightCm <= 0) return null
    val heightM = heightCm / 100
    return weightKg / (heightM * heightM)
}

internal fun targetsForDay(profile: UserProfile, weights: List<WeightEntry>, day: Long): IntakeTargets {
    val weight = if (profile.trackWeight) weights.filter { it.day <= day }
        .maxWithOrNull(compareBy<WeightEntry>({ it.day }, { it.recordedAt }, { it.id }))?.kg else null
    val factor = when (profile.activityLevel) {
        "sedentary" -> 1.2
        "light" -> 1.375
        "moderate" -> 1.55
        "active" -> 1.725
        else -> null
    }
    val sexConstant = when (profile.estimateSex) {
        "female" -> -161
        "male" -> 5
        else -> null
    }
    val age = profile.ageYears
    val height = profile.heightCm
    val estimatedCalories = if (
        weight != null && weight.isFinite() && weight > 0 && height != null && height in 80.0..250.0 &&
        age != null && age in 18..120 && factor != null && sexConstant != null
    ) {
        val result = (10 * weight + 6.25 * height - 5 * age + sexConstant) * factor
        result.takeIf { it in 1.0..100_000.0 }?.roundToInt()
    } else null

    // Adult reference for drinks in moderate conditions; water logged here is only one source.
    val drinkReference = if (age != null && age in 18..120) when (profile.estimateSex) {
        "female" -> 1600
        "male" -> 2000
        else -> null
    } else null

    return IntakeTargets(
        calories = profile.calorieTargetKcal ?: estimatedCalories,
        water = profile.waterTargetMl ?: drinkReference,
        calorieSource = if (profile.calorieTargetKcal != null) "Your target" else estimatedCalories?.let { "Maintenance estimate" },
        waterSource = if (profile.waterTargetMl != null) "Your target" else drinkReference?.let { "General drinks reference" },
    )
}
