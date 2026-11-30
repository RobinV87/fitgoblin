package com.fitgoblin

internal data class AdventureChapter(val name: String, val startDay: Int, val story: String)

internal val adventureChapters = listOf(
    AdventureChapter("Starting Burrow", 0, "Your goblin packs a little bag and takes the first step beyond the burrow."),
    AdventureChapter("Emberwood Forest", 7, "Among the glowing trees, your goblin finds a trail and a little more courage."),
    AdventureChapter("Recovery Springs", 21, "A quiet spring offers a welcome place to rest and refill the adventurer's flask."),
    AdventureChapter("Ironfoot Mountains", 42, "With a sturdy pack and stronger resolve, your goblin makes for the mountain pass."),
    AdventureChapter("Adventurers' Guild", 70, "The guild welcomes your goblin as a seasoned adventurer. The journey continues!"),
)

internal data class AdventureProgress(val days: Int, val level: Int, val chapter: AdventureChapter,
    val next: AdventureChapter?, val levelProgress: Int)

/** One step per logged day, regardless of the number or intensity of entries. */
internal fun adventureProgress(records: Records, today: Long): AdventureProgress {
    val days = (records.weights.asSequence().map { it.day } + records.water.asSequence().map { it.day } +
        records.activities.asSequence().map { it.day } + records.health.asSequence().map { it.day })
        .filter { it <= today }.distinct().count()
    val index = adventureChapters.indexOfLast { days >= it.startDay }.coerceAtLeast(0)
    return AdventureProgress(days, days / 7 + 1, adventureChapters[index],
        adventureChapters.getOrNull(index + 1), days % 7)
}
