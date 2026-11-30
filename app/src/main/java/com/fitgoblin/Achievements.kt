package com.fitgoblin

/** Calculated from the current local records, so edits and deletions are reflected. */
internal data class Achievement(
    val name: String,
    val description: String,
    val days: Int,
    val interval: Int,
    val repeatable: Boolean = true,
) {
    val earned: Int get() = if (repeatable) days / interval else if (days > 0) 1 else 0
    val progress: Int get() = if (repeatable) days % interval else days.coerceAtMost(1)
}

internal data class AchievementGroup(val title: String, val badges: List<Achievement>)

internal fun achievementGroups(records: Records, today: Long): List<AchievementGroup> {
    fun count(days: List<Long>) = days.asSequence().filter { it <= today }.distinct().count()
    val weights = if (records.profile?.trackWeight == true) count(records.weights.map { it.day }) else 0
    val activities = records.activities.filter { it.day <= today }
    fun activityDays(kind: ActivityKind) = count(activities.filter { it.kind == kind }.map { it.day })
    fun healthDays(kind: HealthKind) = count(records.health.filter { it.kind == kind }.map { it.day })
    val workoutDays = count(activities.map { it.day })
    return buildList {
        if (records.profile?.trackWeight == true) add(AchievementGroup("Weight check-ins", listOf(
            Achievement("First check-in", "Log your weight on one day.", weights, 1, false),
            Achievement("Steady check-ins", "Log your weight on 5 different days.", weights, 5),
        )))
        add(AchievementGroup("Training", listOf(
            Achievement("First adventure", "Log a walk, bike ride or lifting session.", workoutDays, 1, false),
            Achievement("Moving forward", "Log any training on 5 different days.", workoutDays, 5),
            Achievement("Trail walker", "Log walking on 5 different days.", activityDays(ActivityKind.Walking), 5),
            Achievement("Road rider", "Log cycling on 5 different days.", count(activities.filter { it.kind.isCycling() }.map { it.day }), 5),
            Achievement("Iron goblin", "Log weight lifting on 5 different days.", activityDays(ActivityKind.Lifting), 5),
        )))
        add(AchievementGroup("Everyday habits", listOf(
            Achievement("Water keeper", "Log water on 5 different days.", count(records.water.map { it.day }), 5),
            Achievement("Rest tracker", "Log sleep on 5 different days.", healthDays(HealthKind.Sleep), 5),
            Achievement("Food journal", "Log food on 5 different days.", healthDays(HealthKind.Food), 5),
        )))
    }
}
