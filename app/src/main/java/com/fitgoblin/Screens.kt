package com.fitgoblin

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DirectionsWalk
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@Composable
internal fun HomeScreen(
    profile: UserProfile,
    weights: List<WeightEntry>,
    water: List<WaterEntry>,
    activities: List<ActivityEntry>,
    health: List<HealthEntry>,
    adventure: AdventureProgress,
    add: () -> Unit,
    addWater: () -> Unit,
    addFood: () -> Unit,
    addRide: () -> Unit,
    saving: Boolean,
    quickMessage: String?,
    openHabits: () -> Unit,
    openTraining: () -> Unit,
) = Screen {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Image(
            painterResource(R.drawable.goblin_portrait), null,
            Modifier.size(34.dp).clip(RoundedCornerShape(8.dp)),
        )
        Text(
            buildAnnotatedString {
                append("Fit")
                withStyle(SpanStyle(color = Ember)) { append("Goblin") }
            },
            style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold,
        )
    }
    val current = weights.firstOrNull()?.kg
    val baseline = weights.lastOrNull()?.kg
    GoblinHeader(profile.name, goalProgress(baseline, current, profile.goalKg), adventure.level)
    Panel(Modifier.fillMaxWidth()) {
        Heading(Icons.Rounded.Bolt, "Quick actions")
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = addWater, enabled = !saving, modifier = Modifier.weight(1f)) { Text("+250 mL") }
            OutlinedButton(onClick = addFood, modifier = Modifier.weight(1f)) { Text("Log food") }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (profile.trackWeight) OutlinedButton(onClick = add, modifier = Modifier.weight(1f)) { Text("Log weight") }
            OutlinedButton(onClick = addRide, modifier = Modifier.weight(1f)) { Text("Log ride") }
        }
        quickMessage?.let { Caption(it) }
    }
    val today = rememberIntakeNow().toLocalDate().toEpochDay()
    val waterToday = water.filter { it.day == today }
    val activitiesToday = activities.filter { it.day == today }
    val foodsToday = health.filter { it.day == today && it.kind == HealthKind.Food }
    val intake = targetsForDay(profile, weights, today)
    Panel(Modifier.fillMaxWidth()) {
        Heading(Icons.Rounded.CalendarMonth, "Today’s Log")
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(Modifier.weight(1f)) {
                Heading(Icons.Rounded.WaterDrop, "Water", tint = Blue)
                IntakeIndicator(waterToday.takeIf { it.isNotEmpty() }?.sumOf { it.milliliters.toLong() }?.toDouble(), intake.water, "mL", today)
                intake.waterSource?.let { Caption(it) }
            }
            Column(Modifier.weight(1f)) {
                Heading(Icons.AutoMirrored.Rounded.DirectionsWalk, "Activity")
                Caption(if (activitiesToday.isEmpty()) "0 min" else if (activitiesToday.none { it.minutes > 0 }) "Duration not logged" else "${activitiesToday.sumOf { it.minutes.toLong() }} min${if (activitiesToday.any { it.minutes == 0 }) " · partial" else ""}", Ink)
            }
        }
        Heading(Icons.Rounded.Restaurant, "Food", tint = Gold)
        IntakeIndicator(foodsToday.takeIf { it.isNotEmpty() }?.sumOf { it.amount }, intake.calories, "kcal", today)
        intake.calorieSource?.let { Caption(it) }
        Row {
            TextButton(onClick = openHabits) { Text("Open habits") }
            TextButton(onClick = openTraining) { Text("Open training") }
        }
    }
    if (profile.trackWeight) {
        val unit = if (profile.imperial) "lb" else "kg"
        val today = LocalDate.now()
        val weekly = averageForWeek(weights, today)
        val change = if (weights.size >= 2 && current != null && baseline != null) current - baseline else null
        val changeText = change?.let { (if (it > 0) "+" else "") + formatWeight(it, profile.imperial) }
        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            Metric(Icons.Rounded.Scale, current?.let { "${formatWeight(it, profile.imperial)} $unit" } ?: "—",
                "Current weight", Modifier.weight(1f).fillMaxHeight())
            Metric(Icons.Rounded.Timeline, weekly?.let { "${formatWeight(it, profile.imperial)} $unit" } ?: "—",
                "7-day average", Modifier.weight(1f).fillMaxHeight(), Gold)
            Metric(Icons.Rounded.SwapVert, changeText?.let { "$it $unit" } ?: "—",
                "Weight change", Modifier.weight(1f).fillMaxHeight())
        }
        val bmi = bodyMassIndex(current, profile.heightCm)
        if (bmi != null) Caption("BMI · ${formatStat(bmi, "")}", Ink)
        TrendChart(weights.filter { it.day in today.minusDays(48).toEpochDay()..today.toEpochDay() }, profile)
        Button(onClick = add, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Rounded.Add, null)
            Spacer(Modifier.width(6.dp))
            Text("Log weight")
        }
    }
    Panel(Modifier.fillMaxWidth()) {
        var expanded by rememberSaveable { mutableStateOf(false) }
        Heading(Icons.Rounded.Explore, "Goblin's journey", tint = Gold)
        Text(adventure.chapter.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        Caption(adventure.chapter.story, Ink)
        Meter(adventure.levelProgress / 7f, Gold)
        Caption("${adventure.levelProgress} / 7 logged days to level ${adventure.level + 1} · ${adventure.days} total")
        adventure.next?.let { Caption("Next stop: ${it.name} · ${it.startDay - adventure.days} logged days away") }
        TextButton(onClick = { expanded = !expanded }) { Text(if (expanded) "Hide trail" else "Explore the trail") }
        if (expanded) {
            adventureChapters.forEach { chapter ->
                val reached = adventure.days >= chapter.startDay
                Caption("${if (reached) "✓" else "○"}  ${chapter.name} · ${chapter.startDay} logged days", if (reached) Gold else Muted)
            }
            Caption("One day with a saved log advances your journey. Rest days are welcome. Editing or deleting logs can change progress.")
        }
    }
}

@Composable
internal fun LogScreen(
    profile: UserProfile,
    weights: List<WeightEntry>,
    records: Records,
    model: FitGoblinViewModel,
    saving: Boolean,
    training: Boolean,
    quickAction: Boolean = false,
    add: (Long) -> Unit,
    edit: (WeightEntry) -> Unit,
) = Screen {
    Heading(Icons.Rounded.CalendarMonth, if (training) "Training" else "Habits", large = true, tint = Ink)
    val today = rememberIntakeNow().toLocalDate()
    var day by rememberSaveable { mutableLongStateOf(today.toEpochDay()) }
    val date = LocalDate.ofEpochDay(day)
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
        IconButton(onClick = { day-- }) { Icon(Icons.Rounded.ChevronLeft, "Previous day") }
        Text(if (date == today) "Today · ${date.format(DateTimeFormatter.ofPattern("MMM d"))}"
            else date.format(DateTimeFormatter.ofPattern("EEE, MMM d, uuuu")))
        IconButton(onClick = { day++ }, enabled = date < today) { Icon(Icons.Rounded.ChevronRight, "Next day") }
    }
    if (!training && profile.trackWeight) {
        val matching = weights.filter { it.day == day }
        Panel(Modifier.fillMaxWidth()) {
            Heading(Icons.Rounded.Scale, "Weight")
            if (matching.isEmpty()) Caption("No weigh-ins for this day.")
            matching.forEach { entry ->
                val time = java.time.Instant.ofEpochMilli(entry.recordedAt).atZone(java.time.ZoneId.of(entry.zoneId))
                val unit = if (profile.imperial) "lb" else "kg"
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("${formatWeight(entry.kg, profile.imperial)} $unit")
                        if (time.toLocalDate() == date) {
                            Caption(time.format(DateTimeFormatter.ofLocalizedTime(java.time.format.FormatStyle.SHORT)))
                        }
                        if (entry.notes.isNotBlank()) Caption(entry.notes)
                    }
                    IconButton(onClick = { edit(entry) }) { Icon(Icons.Rounded.Edit, "Edit weigh-in") }
                }
            }
            Button(onClick = { add(day) }) { Text("Log weight") }
        }
    } else if (!training) {
        Panel(Modifier.fillMaxWidth()) { Caption("Weight tracking is off. You can turn it on in Profile.") }
    }
    if (date != today) TextButton(onClick = { day = today.toEpochDay() }) { Text("Back to today") }
    DailyTracking(day, records, model, saving, training, quickActivity = training && quickAction)
    HealthTracking(day, records, model, saving, training, quickFood = !training && quickAction)
    val history = if (training) {
        records.activities.map { it.day } + records.health.filter { it.kind == HealthKind.Steps }.map { it.day }
    } else {
        weights.map { it.day } + records.water.map { it.day } + records.health.filter { it.kind != HealthKind.Steps }.map { it.day }
    }
    val historyDays = history.distinct().sortedDescending()
    if (historyDays.isNotEmpty()) {
        Panel(Modifier.fillMaxWidth()) {
            Heading(Icons.Rounded.History, if (training) "Training History" else "Habits History")
            historyDays.forEach { recordedDay ->
                TextButton(onClick = { day = recordedDay }, modifier = Modifier.fillMaxWidth()) {
                    Text(LocalDate.ofEpochDay(recordedDay).format(DateTimeFormatter.ofPattern("EEE, MMM d, uuuu")))
                }
            }
        }
    }
}

@Composable
internal fun AchievementsScreen(records: Records) = Screen {
    Heading(Icons.Rounded.EmojiEvents, "Achievements", large = true, tint = Gold)
    val groups = achievementGroups(records, LocalDate.now().toEpochDay())
    val earned = groups.sumOf { group -> group.badges.sumOf { it.earned } }
    Panel(Modifier.fillMaxWidth()) {
        Heading(Icons.Rounded.MilitaryTech, "$earned badges earned", tint = Gold)
        Caption("Celebrate the days you show up. Repeatable badges can be earned again and again.")
        Caption("Based on your saved records, including earlier entries. Editing or deleting an entry can change your badges.")
    }
    if (records.profile?.trackWeight != true) {
        Caption("Weight check-in badges are hidden while weight tracking is off.")
    }
    groups.forEach { group ->
        Text(group.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        group.badges.forEach { badge ->
            Panel(Modifier.fillMaxWidth()) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(Icons.Rounded.MilitaryTech, null, tint = if (badge.earned > 0) Gold else Muted)
                    Column(Modifier.weight(1f)) {
                        Text(badge.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Caption(badge.description)
                    }
                    Text(if (badge.earned > 0) "×${badge.earned}" else "Locked",
                        color = if (badge.earned > 0) Gold else Muted, style = MaterialTheme.typography.labelLarge)
                }
                if (badge.repeatable || badge.earned == 0) {
                    Meter(badge.progress.toFloat() / badge.interval, if (badge.earned > 0) Gold else Ember)
                    Caption("${badge.progress} / ${badge.interval} days${if (badge.repeatable) " to next badge" else ""}")
                } else Caption("Unlocked", Gold)
            }
        }
    }
}
