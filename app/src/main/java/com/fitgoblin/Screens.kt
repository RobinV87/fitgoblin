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
    add: () -> Unit,
    openLog: () -> Unit,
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
    GoblinHeader(profile.name, goalProgress(baseline, current, profile.goalKg))
    Panel(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("XP", color = Gold, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
            Box(Modifier.weight(1f)) { Meter(0f) }
            Caption("0 / 100 XP", Ink)
        }
    }
    val today = LocalDate.now().toEpochDay()
    val waterToday = water.filter { it.day == today }
    val activitiesToday = activities.filter { it.day == today }
    Panel(Modifier.fillMaxWidth()) {
        Heading(Icons.Rounded.CalendarMonth, "Today’s Log")
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(Modifier.weight(1f)) {
                Heading(Icons.Rounded.WaterDrop, "Water", tint = Blue)
                Caption("${waterToday.sumOf { it.milliliters.toLong() }} mL", Ink)
            }
            Column(Modifier.weight(1f)) {
                Heading(Icons.AutoMirrored.Rounded.DirectionsWalk, "Activity")
                Caption("${activitiesToday.sumOf { it.minutes.toLong() }} min", Ink)
            }
        }
        TextButton(onClick = openLog) { Text("Log water or activity") }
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
        TrendChart(weights.filter { it.day in today.minusDays(48).toEpochDay()..today.toEpochDay() }, profile)
        Button(onClick = add, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Rounded.Add, null)
            Spacer(Modifier.width(6.dp))
            Text("Log weight")
        }
    }
    Panel(Modifier.fillMaxWidth()) {
        Heading(Icons.Rounded.AutoAwesome, "Daily Quests")
        Caption("Daily quests will arrive with habit tracking.")
    }
}

@Composable
internal fun LogScreen(
    profile: UserProfile,
    weights: List<WeightEntry>,
    records: Records,
    model: FitGoblinViewModel,
    saving: Boolean,
    add: (Long) -> Unit,
    edit: (WeightEntry) -> Unit,
) = Screen {
    Heading(Icons.Rounded.CalendarMonth, "Daily Log", large = true, tint = Ink)
    val today = LocalDate.now()
    var day by rememberSaveable { mutableLongStateOf(today.toEpochDay()) }
    val date = LocalDate.ofEpochDay(day)
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
        IconButton(onClick = { day-- }) { Icon(Icons.Rounded.ChevronLeft, "Previous day") }
        Text(if (date == today) "Today · ${date.format(DateTimeFormatter.ofPattern("MMM d"))}"
            else date.format(DateTimeFormatter.ofPattern("EEE, MMM d, uuuu")))
        IconButton(onClick = { day++ }, enabled = date < today) { Icon(Icons.Rounded.ChevronRight, "Next day") }
    }
    if (profile.trackWeight) {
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
    } else {
        Panel(Modifier.fillMaxWidth()) { Caption("Weight tracking is off. You can turn it on in Profile.") }
    }
    if (date != today) TextButton(onClick = { day = today.toEpochDay() }) { Text("Back to today") }
    DailyTracking(day, records, model, saving)
    val history = (weights.map { it.day } + records.water.map { it.day } + records.activities.map { it.day })
        .distinct().sortedDescending()
    if (history.isNotEmpty()) {
        Panel(Modifier.fillMaxWidth()) {
            Heading(Icons.Rounded.History, "Log History")
            history.forEach { recordedDay ->
                TextButton(onClick = { day = recordedDay }, modifier = Modifier.fillMaxWidth()) {
                    Text(LocalDate.ofEpochDay(recordedDay).format(DateTimeFormatter.ofPattern("EEE, MMM d, uuuu")))
                }
            }
        }
    }
}

@Composable
internal fun ProgressScreen(profile: UserProfile, weights: List<WeightEntry>, add: () -> Unit) = Screen {
    Heading(Icons.Rounded.BarChart, "Progress", large = true, tint = Ink)
    if (profile.trackWeight) {
        val today = LocalDate.now()
        val ranges = linkedMapOf(
            "Last 7 weeks" to today.minusDays(48),
            "Last 7 days" to today.minusDays(6),
            "Last 30 days" to today.minusDays(29),
            "Last 90 days" to today.minusDays(89),
            "Last 6 months" to today.minusMonths(6).plusDays(1),
            "Last year" to today.minusYears(1).plusDays(1),
            "All time" to null,
        )
        var range by rememberSaveable { mutableStateOf("Last 7 weeks") }
        var menu by remember { mutableStateOf(false) }
        Box {
            OutlinedButton(onClick = { menu = true }) {
                Icon(Icons.Rounded.DateRange, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(range)
                Icon(Icons.Rounded.ExpandMore, null)
            }
            DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                ranges.keys.forEach { choice ->
                    DropdownMenuItem(text = { Text(choice) }, onClick = { range = choice; menu = false })
                }
            }
        }
        val start = ranges.getValue(range)
        val entries = if (start == null) weights else weights.filter { it.day in start.toEpochDay()..today.toEpochDay() }
        TrendChart(entries, profile, add)
    }
    Panel(Modifier.fillMaxWidth()) {
        Heading(Icons.Rounded.Shield, "Character Progression", tint = Gold)
        Text("Level 1", fontWeight = FontWeight.Bold)
        Caption("Character attributes unlock when habit tracking arrives.")
    }
}

@Composable
internal fun AchievementsScreen() = Screen {
    Heading(Icons.Rounded.EmojiEvents, "Achievements", large = true, tint = Gold)
    Panel(Modifier.fillMaxWidth()) {
        Heading(Icons.Rounded.MilitaryTech, "Milestone Badges", tint = Gold)
        Caption("Badges will celebrate consistent habits and returning after a break.")
    }
}
