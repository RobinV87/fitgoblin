package com.fitgoblin

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import kotlin.math.abs

@Composable
internal fun ProgressScreen(profile: UserProfile, records: Records, openLog: (StatMetric) -> Unit) = Screen {
    var overview by rememberSaveable { mutableStateOf(true) }
    var weekly by rememberSaveable { mutableStateOf(false) }
    var range by rememberSaveable { mutableStateOf(StatRange.Month) }
    var selection by rememberSaveable { mutableStateOf(StatMetric.Weight) }
    val metric = if (!profile.trackWeight && selection == StatMetric.Weight) StatMetric.Water else selection
    val groups = linkedMapOf(
        "Body" to listOf(StatMetric.Weight, StatMetric.Waist, StatMetric.Chest, StatMetric.Hips, StatMetric.UpperArm, StatMetric.Thigh, StatMetric.BodyFat),
        "Habits" to listOf(StatMetric.Water, StatMetric.Sleep),
        "Nutrition" to listOf(StatMetric.Energy, StatMetric.Protein, StatMetric.Carbs, StatMetric.Fat),
        "Training" to listOf(StatMetric.Activity, StatMetric.CyclingDistance, StatMetric.Cycling, StatMetric.RegularCycling, StatMetric.ElectricCycling, StatMetric.Lifting, StatMetric.Walking, StatMetric.Steps),
    )
    val activeGroup = groups.entries.first { metric in it.value }
    val available = activeGroup.value.filter { profile.trackWeight || it != StatMetric.Weight }
    val today = LocalDate.now()
    val end = today.toEpochDay()
    val rangeStart = range.start(today)
    val allDays = remember(records, metric) { statDays(records, metric) }
    val start = rangeStart ?: allDays.firstOrNull { it.day <= end }?.day ?: end
    val days = remember(allDays, start, end) { allDays.filter { it.day in start..end } }
    val charts = remember(days, start, end, metric) { statBuckets(days, start, end, metric.total) }
    val unit = if (metric == StatMetric.Weight && profile.imperial) "lb" else if (metric == StatMetric.CyclingDistance && profile.imperial) "mi" else metric.unit
    val display: (Double) -> String = { value ->
        val shown = if (metric == StatMetric.Weight) displayWeight(value, profile.imperial) else if (metric == StatMetric.CyclingDistance && profile.imperial) value / 1.609344 else value
        formatStat(shown, unit)
    }
    Heading(Icons.Rounded.BarChart, "Progress", large = true, tint = Ink)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilterChip(selected = !weekly && overview, onClick = { weekly = false; overview = true }, label = { Text("Daily") })
        FilterChip(selected = !weekly && !overview, onClick = { weekly = false; overview = false }, label = { Text("Metrics") })
        FilterChip(selected = weekly, onClick = { weekly = true }, label = { Text("Weekly") })
    }
    if (weekly) {
        WeeklySummary(records, profile)
    } else if (overview) {
        DailyOverview(profile, records) { selected, day ->
            selection = selected
            if (range.start(today)?.let { day < it } == true) range = StatRange.All
            overview = false
        }
    } else {
    StatPicker(range, StatRange.entries, { it.label }, { range = it }, Modifier.fillMaxWidth())
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        groups.forEach { (name, metrics) ->
            FilterChip(
                selected = activeGroup.key == name,
                onClick = {
                    selection = metrics.first { profile.trackWeight || it != StatMetric.Weight }
                },
                label = { Text(name) },
            )
        }
    }
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        available.forEach { item ->
            FilterChip(selected = metric == item, onClick = { selection = item }, label = { Text(item.label) })
        }
    }

    Panel(Modifier.fillMaxWidth()) {
        val tint = if (metric == StatMetric.Water) Blue else Ember
        Heading(Icons.Rounded.BarChart, metric.label, tint = tint)
        if (days.isEmpty()) {
            Caption("No ${metric.label.lowercase()} data in this range.")
            TextButton(onClick = { openLog(metric) }) {
                Text(if (activeGroup.key == "Training") "Open Training" else "Open Habits")
            }
        } else {
            val latest = days.last().value
            val change = latest - days.first().value
            if (metric.total) {
                StatSummary("Logged total", display(days.sumOf { it.value }))
                StatSummary("Average per logged day", display(days.map { it.value }.average()))
            } else {
                StatSummary("Latest in range", display(latest))
                StatSummary("Change in range", if (days.size < 2) "—" else (if (change > 0) "+" else if (change < 0) "−" else "") + display(abs(change)))
                StatSummary("Average of daily readings", display(days.map { it.value }.average()))
                StatSummary("Lowest reading", display(days.minOf { it.value }))
            }
            StatSummary("Highest ${if (metric.total) "day" else "reading"}", display(days.maxOf { it.value }))
            if (rangeStart != null) {
                val periodLength = end - start + 1
                val previous = allDays.filter { it.day in (start - periodLength) until start }
                if (previous.isNotEmpty()) {
                    val prior = if (metric.total) previous.sumOf { it.value } else previous.last().value
                    val current = if (metric.total) days.sumOf { it.value } else latest
                    val difference = current - prior
                    StatSummary("Previous period", display(prior))
                    StatSummary("Change vs previous", (if (difference > 0) "+" else if (difference < 0) "−" else "") + display(abs(difference)))
                    if (metric.total) Caption("Comparison uses recorded entries only.")
                }
            }
            StatSummary("Days logged", "${days.size}")
            StatSummary(if (metric in listOf(StatMetric.Activity, StatMetric.Cycling, StatMetric.RegularCycling, StatMetric.ElectricCycling, StatMetric.Lifting, StatMetric.Walking)) "Sessions" else "Entries",
                "${days.sumOf { it.entries.toLong() }}")
            if (metric in listOf(StatMetric.Protein, StatMetric.Carbs, StatMetric.Fat)) {
                Caption("Totals include the macro values entered for food.")
            }
            if (days.any { it.incomplete }) {
                Caption("Some entries have no value for this metric. Totals are partial.")
            }
            if (charts.any { it.start != it.end }) {
                Caption(if (metric.total) "Each bar shows a period total." else "Each point shows the average of daily readings in its period.")
            }
            key(metric, range) { HistoryChart(charts, metric.total, tint, display) }
        }
    }
    if (rangeStart != null && days.isNotEmpty()) {
        val periodLength = end - start + 1
        val previousStart = start - periodLength
        val previousEnd = start - 1
        val previous = allDays.filter { it.day in previousStart..previousEnd }
        if (previous.isNotEmpty()) {
            val earlierChart = remember(previous, previousStart, previousEnd, metric) {
                statBuckets(previous, previousStart, previousEnd, metric.total)
            }
            Panel(Modifier.fillMaxWidth()) {
                Heading(Icons.Rounded.BarChart, "Previous period")
                Caption("Chart scales adjust to each period.")
                key(metric, range, "previous") {
                    HistoryChart(earlierChart, metric.total, if (metric == StatMetric.Water) Blue else Ember, display)
                }
            }
        }
    }
    val related = available.filter { it != metric }
    if (related.isNotEmpty()) {
        Panel(Modifier.fillMaxWidth()) {
            Heading(Icons.Rounded.BarChart, "${activeGroup.key} overview")
            Caption("Select a metric to see its graph.")
            related.forEach { item ->
                val series = remember(records, start, end, item) {
                    statDays(records, item).filter { it.day in start..end }
                }
                val itemUnit = if (item == StatMetric.Weight && profile.imperial) "lb" else if (item == StatMetric.CyclingDistance && profile.imperial) "mi" else item.unit
                val value = if (series.isEmpty()) {
                    "No entries"
                } else {
                    val amount = if (item.total) series.sumOf { it.value } else series.last().value
                    formatStat(if (item == StatMetric.Weight) displayWeight(amount, profile.imperial) else if (item == StatMetric.CyclingDistance && profile.imperial) amount / 1.609344 else amount, itemUnit)
                }
                TextButton(onClick = { selection = item }, modifier = Modifier.fillMaxWidth()) {
                    Text(item.label, modifier = Modifier.weight(1f))
                    Text(value, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
    if (metric == StatMetric.Activity) {
        Panel(Modifier.fillMaxWidth()) {
            Heading(Icons.Rounded.BarChart, "Activity breakdown")
            listOf(StatMetric.Cycling, StatMetric.Lifting, StatMetric.Walking).forEach { type ->
                val typeDays = remember(records, start, end, type) { statDays(records, type).filter { it.day in start..end } }
                val label = if (typeDays.isEmpty()) "No sessions" else "${formatStat(typeDays.sumOf { it.value }, "min")} · ${typeDays.sumOf { it.entries.toLong() }} sessions"
                TextButton(onClick = { selection = type }) { Text("${type.label} · $label") }
            }
        }
    }
    if (days.isNotEmpty()) key(metric, range) { DailyStatHistory(days, display) }
    }
}

@Composable
private fun <T> StatPicker(selected: T, options: List<T>, title: (T) -> String, choose: (T) -> Unit, modifier: Modifier) {
    var open by remember { mutableStateOf(false) }
    Box(modifier) {
        OutlinedButton(onClick = { open = true }, modifier = Modifier.fillMaxWidth()) {
            Text(title(selected), modifier = Modifier.weight(1f))
            Icon(Icons.Rounded.ExpandMore, contentDescription = null)
        }
        DropdownMenu(open, { open = false }) {
            options.forEach { item ->
                DropdownMenuItem(text = { Text(title(item)) }, onClick = {
                    choose(item)
                    open = false
                })
            }
        }
    }
}

@Composable
private fun StatSummary(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        Caption(label, modifier = Modifier.weight(1f))
        Text(value, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun HistoryChart(buckets: List<StatBucket>, bars: Boolean, tint: Color, display: (Double) -> String) {
    val values = buckets.mapNotNull { it.value }
    val rawLow = values.min()
    val rawHigh = values.max()
    val low = if (bars) 0.0 else rawLow - (rawHigh - rawLow).coerceAtLeast(0.1) * .1
    val high = if (bars) rawHigh.coerceAtLeast(1.0) else rawHigh + (rawHigh - rawLow).coerceAtLeast(0.1) * .1
    var selection by rememberSaveable { mutableStateOf<Long?>(null) }
    val picked = buckets.firstOrNull { it.start == selection }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Column(Modifier.height(140.dp).widthIn(max = 90.dp), verticalArrangement = Arrangement.SpaceBetween) {
            Caption(display(high))
            Caption(display((high + low) / 2))
            Caption(display(low))
        }
        Canvas(Modifier.weight(1f).height(140.dp)
            .semantics { contentDescription = "Timeline chart. Values are listed in Daily details." }
            .pointerInput(buckets) {
                detectTapGestures { point ->
                    val index = ((point.x / size.width) * buckets.size).toInt().coerceIn(buckets.indices)
                    selection = buckets[index].start
                }
            }) {
            val spacing = size.width / buckets.size
            repeat(3) { row ->
                val y = (size.height - 1) * row / 2
                drawLine(Border, Offset(0f, y), Offset(size.width, y))
            }
            var previous: Offset? = null
            buckets.forEachIndexed { index, bucket ->
                val x = spacing * (index + .5f)
                if (bucket.start == selection) {
                    drawRect(tint.copy(alpha = .15f), Offset(spacing * index, 0f), Size(spacing, size.height))
                }
                val amount = bucket.value
                if (amount == null) {
                    previous = null
                } else {
                    val y = (size.height - 4.dp.toPx()) * (1 - (amount - low) / (high - low)).toFloat() + 2.dp.toPx()
                    val point = Offset(x, y)
                    if (bars) {
                        val width = (spacing * .62f).coerceAtMost(28.dp.toPx())
                        drawRoundRect(tint, Offset(x - width / 2, y), Size(width, (size.height - y).coerceAtLeast(1f)), CornerRadius(3.dp.toPx()))
                    } else {
                        previous?.let { drawLine(tint, it, point, strokeWidth = 2.dp.toPx()) }
                        drawCircle(tint, radius = 3.dp.toPx(), center = point)
                    }
                    previous = point
                }
            }
        }
    }
    val date = DateTimeFormatter.ofLocalizedDate(FormatStyle.SHORT)
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Caption(LocalDate.ofEpochDay(buckets.first().start).format(date))
        if (buckets.first().start != buckets.last().end) Caption(LocalDate.ofEpochDay(buckets.last().end).format(date))
    }
    picked?.let {
        val first = LocalDate.ofEpochDay(it.start).format(date)
        val last = LocalDate.ofEpochDay(it.end).format(date)
        val period = if (first == last) first else "$first – $last"
        Caption("$period · ${it.value?.let(display) ?: "No data logged"}", Ink)
    }
}

@Composable
private fun DailyStatHistory(days: List<StatDay>, display: (Double) -> String) {
    var shown by rememberSaveable { mutableStateOf(false) }
    var page by rememberSaveable { mutableIntStateOf(0) }
    val pageSize = 14
    val pages = (days.size + pageSize - 1) / pageSize
    val currentPage = page.coerceIn(0, pages - 1)
    val date = DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)
    Panel(Modifier.fillMaxWidth()) {
        TextButton(onClick = { shown = !shown }) { Text(if (shown) "Hide daily details" else "Show daily details") }
        if (shown) {
            val from = days.lastIndex - currentPage * pageSize
            for (index in from downTo maxOf(0, from - pageSize + 1)) {
                val day = days[index]
                val value = display(day.value) + if (day.incomplete) " · partial" else ""
                StatSummary(LocalDate.ofEpochDay(day.day).format(date), value)
            }
            if (pages > 1) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    TextButton(onClick = { page = currentPage - 1 }, enabled = currentPage > 0) { Text("Newer") }
                    TextButton(onClick = { page = currentPage + 1 }, enabled = currentPage + 1 < pages) { Text("Older") }
                }
            }
        }
    }
}
