package com.fitgoblin

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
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
internal fun ProgressScreen(profile: UserProfile, records: Records, openLog: () -> Unit) = Screen {
    var range by rememberSaveable { mutableStateOf(StatRange.Month) }
    var selection by rememberSaveable { mutableStateOf(StatMetric.Weight) }
    val metric = if (!profile.trackWeight && selection == StatMetric.Weight) StatMetric.Water else selection
    val available = StatMetric.entries.filter { profile.trackWeight || it != StatMetric.Weight }
    val today = LocalDate.now()
    val end = today.toEpochDay()
    val rangeStart = range.start(today)
    val allDays = remember(records, metric) { statDays(records, metric) }
    val start = rangeStart ?: allDays.firstOrNull { it.day <= end }?.day ?: end
    val days = remember(allDays, start, end) { allDays.filter { it.day in start..end } }
    val charts = remember(days, start, end, metric) { statBuckets(days, start, end, metric.total) }
    val unit = if (metric == StatMetric.Weight && profile.imperial) "lb" else metric.unit
    val display: (Double) -> String = { value ->
        val shown = if (metric == StatMetric.Weight) displayWeight(value, profile.imperial) else value
        formatStat(shown, unit)
    }
    Heading(Icons.Rounded.BarChart, "Progress", large = true, tint = Ink)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        StatPicker(range, StatRange.entries, { it.label }, { range = it }, Modifier.weight(1f))
        StatPicker(metric, available, { it.label }, { selection = it }, Modifier.weight(1f))
    }

    Panel(Modifier.fillMaxWidth()) {
        val tint = if (metric == StatMetric.Water) Blue else Ember
        Heading(Icons.Rounded.BarChart, metric.label, tint = tint)
        if (days.isEmpty()) {
            Caption("No ${metric.label.lowercase()} data in this range.")
            TextButton(onClick = openLog) { Text("Open Daily Log") }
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
            StatSummary("Days logged", "${days.size}")
            StatSummary(if (metric in listOf(StatMetric.Activity, StatMetric.Cycling, StatMetric.Lifting, StatMetric.Walking)) "Sessions" else "Entries",
                "${days.sumOf { it.entries.toLong() }}")
            if (metric in listOf(StatMetric.Protein, StatMetric.Carbs, StatMetric.Fat)) {
                Caption("Totals include the macro values entered for food.")
            }
            if (charts.any { it.start != it.end }) {
                Caption(if (metric.total) "Each bar shows a period total." else "Each point shows the average of daily readings in its period.")
            }
            key(metric, range) { HistoryChart(charts, metric.total, tint, display) }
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
