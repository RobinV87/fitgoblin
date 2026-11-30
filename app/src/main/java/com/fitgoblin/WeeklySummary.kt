package com.fitgoblin

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

internal data class WeekMetric(val total: Double?, val average: Double?, val days: Int, val partial: Boolean)

internal fun weekMetric(records: Records, metric: StatMetric, start: Long, end: Long): WeekMetric {
    val values = statDays(records, metric).filter { it.day in start..end }
    return WeekMetric(values.takeIf { it.isNotEmpty() }?.sumOf { it.value },
        values.takeIf { it.isNotEmpty() }?.map { it.value }?.average(), values.size, values.any { it.incomplete })
}

@Composable
internal fun WeeklySummary(records: Records, profile: UserProfile) {
    val today = LocalDate.now()
    var weeksAgo by rememberSaveable { mutableIntStateOf(0) }
    val end = today.minusWeeks(weeksAgo.toLong())
    val start = end.minusDays(6)
    val fmt = DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
        IconButton(onClick = { weeksAgo++ }) { Icon(Icons.Rounded.ChevronLeft, "Previous week") }
        Text("${start.format(fmt)} – ${end.format(fmt)}", style = MaterialTheme.typography.labelLarge)
        IconButton(onClick = { weeksAgo-- }, enabled = weeksAgo > 0) { Icon(Icons.Rounded.ChevronRight, "Next week") }
    }
    Panel(Modifier.fillMaxWidth()) {
        Heading(Icons.Rounded.DateRange, "7-day summary")
        Caption("Averages use days with entries, not missing days. Values may be incomplete if you didn't log everything.")
        val first = start.toEpochDay()
        val last = end.toEpochDay()
        if (profile.trackWeight) {
            val weights = statDays(records, StatMetric.Weight).filter { it.day in first..last }
            val unit = if (profile.imperial) "lb" else "kg"
            val text = if (weights.isEmpty()) "No entries" else {
                val latest = displayWeight(weights.last().value, profile.imperial)
                val change = if (weights.size > 1) displayWeight(weights.last().value - weights.first().value, profile.imperial) else null
                "${formatStat(latest, unit)} latest${change?.let { " · ${if (it > 0) "+" else ""}${formatStat(it, unit)} change" } ?: ""} · ${weights.size}/7 days"
            }
            WeekRow("Weight", text)
        }
        listOf(StatMetric.Water, StatMetric.Sleep, StatMetric.Energy).forEach { metric ->
            val data = weekMetric(records, metric, first, last)
            val value = data.average?.let { "${formatStat(it, metric.unit)} / logged day · ${data.days}/7 days" } ?: "No entries"
            WeekRow(if (metric == StatMetric.Energy) "Food calories" else metric.label, value)
        }
        val training = weekMetric(records, StatMetric.Activity, first, last)
        val distance = weekMetric(records, StatMetric.CyclingDistance, first, last)
        WeekRow("Training", training.total?.let { "${formatStat(it, "min")} · ${training.days}/7 days${if (training.partial) " · partial" else ""}" } ?: "No durations logged")
        val km = distance.total
        WeekRow("Cycling distance", km?.let { "${formatStat(if (profile.imperial) it / 1.609344 else it, if (profile.imperial) "mi" else "km")} · ${distance.days}/7 days${if (distance.partial) " · partial" else ""}" } ?: "No distances logged")
    }
}

@Composable
private fun WeekRow(title: String, value: String) {
    Column(Modifier.fillMaxWidth()) {
        Text(title, fontWeight = FontWeight.SemiBold)
        Caption(value)
    }
}
