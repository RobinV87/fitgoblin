package com.fitgoblin

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

internal val overviewGroups = linkedMapOf(
    "Body" to listOf(StatMetric.Weight, StatMetric.Waist, StatMetric.Chest, StatMetric.Hips, StatMetric.UpperArm, StatMetric.Thigh, StatMetric.BodyFat),
    "Habits" to listOf(StatMetric.Water, StatMetric.Sleep),
    "Nutrition" to listOf(StatMetric.Energy, StatMetric.Protein, StatMetric.Carbs, StatMetric.Fat),
    "Training" to listOf(StatMetric.Activity, StatMetric.CyclingDistance, StatMetric.Cycling, StatMetric.RegularCycling, StatMetric.ElectricCycling, StatMetric.Lifting, StatMetric.Walking, StatMetric.Steps),
)

@Composable
internal fun DailyOverview(profile: UserProfile, records: Records, onMetric: (StatMetric, Long) -> Unit) {
    val now = rememberIntakeNow()
    val today = now.toLocalDate().toEpochDay()
    var selectedDay by rememberSaveable { mutableLongStateOf(today) }
    val day = minOf(selectedDay, today)
    val date = LocalDate.ofEpochDay(day)
    val allSeries = remember(records) {
        StatMetric.entries.associateWith { metric -> statDays(records, metric).associateBy { it.day } }
    }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
        IconButton(onClick = { selectedDay = day - 1 }) { Icon(Icons.Rounded.ChevronLeft, "Previous day") }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(if (day == today) "Today" else date.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)),
                fontWeight = FontWeight.Bold)
            if (day != today) TextButton(onClick = { selectedDay = today }) { Text("Today") }
        }
        IconButton(onClick = { selectedDay = day + 1 }, enabled = day < today) {
            Icon(Icons.Rounded.ChevronRight, "Next day")
        }
    }
    Caption("Daily values · small graphs show the last 7 days")
    val targets = targetsForDay(profile, records.weights, day)
    Caption("Today uses an estimated pace from 8am–10pm; past days use the daily reference. Meals and needs vary.")
    overviewGroups.forEach { (group, metrics) ->
        val visible = metrics.filter { profile.trackWeight || it != StatMetric.Weight }
        if (visible.isNotEmpty()) {
            Panel(Modifier.fillMaxWidth()) {
                Text(group, style = MaterialTheme.typography.titleSmall, color = Ember, fontWeight = FontWeight.Bold)
                if (group == "Body" && profile.trackWeight) {
                    val weight = allSeries.getValue(StatMetric.Weight).filterKeys { it <= day }.maxByOrNull { it.key }?.value?.value
                    val bmi = bodyMassIndex(weight, profile.heightCm)
                    if (bmi != null) {
                        Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically) {
                            Text("BMI", style = MaterialTheme.typography.bodyMedium)
                            Text(formatStat(bmi, ""), fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
                visible.forEach { metric ->
                    val series = allSeries.getValue(metric)
                    val value = series[day]
                    val unit = if (metric == StatMetric.Weight && profile.imperial) "lb" else if (metric == StatMetric.CyclingDistance && profile.imperial) "mi" else metric.unit
                    val shown = value?.let {
                        val converted = if (metric == StatMetric.Weight) displayWeight(it.value, profile.imperial) else if (metric == StatMetric.CyclingDistance && profile.imperial) it.value / 1.609344 else it.value
                        formatStat(converted, unit) + if (it.incomplete) " · partial" else ""
                    } ?: "—"
                    val tint = when (group) {
                        "Habits" -> Blue
                        "Nutrition" -> Gold
                        "Training" -> Green
                        else -> Ember
                    }
                    val target = when (metric) {
                        StatMetric.Water -> targets.water
                        StatMetric.Energy -> targets.calories
                        else -> null
                    }
                    val comparison = if (value != null && target != null) intakeComparison(value.value, target, day, now) else null
                    DailyMetricRow(metric, shown, (day - 6..day).map { series[it]?.value }, tint, comparison) { onMetric(metric, day) }
                }
            }
        }
    }
}

@Composable
private fun DailyMetricRow(metric: StatMetric, value: String, trend: List<Double?>, tint: Color, comparison: IntakeComparison?, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 48.dp)
            .semantics(mergeDescendants = true) { contentDescription = "${metric.label}, $value. ${comparison?.label.orEmpty()} Open metric details." }
            .clickable(onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(metric.label, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
        SevenDayTrend(trend, tint, Modifier.width(58.dp).height(24.dp))
        Column(horizontalAlignment = Alignment.End, modifier = Modifier.widthIn(min = 80.dp)) {
            Text(value, textAlign = TextAlign.End, color = comparison?.band?.let(::bandColor) ?: Ink,
                style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
            comparison?.let { Text(it.label, textAlign = TextAlign.End, color = bandColor(it.band), style = MaterialTheme.typography.labelSmall) }
        }
    }
}

@Composable
private fun SevenDayTrend(values: List<Double?>, color: Color, modifier: Modifier) {
    Canvas(modifier) {
        val points = values.filterNotNull()
        if (points.isNotEmpty()) {
            val low = points.min()
            val span = (points.max() - low).coerceAtLeast(0.1)
            val padding = 3.dp.toPx()
            var previous: Offset? = null
            values.forEachIndexed { index, value ->
                if (value == null) {
                    previous = null
                } else {
                    val point = Offset(
                        padding + index * (size.width - 2 * padding) / 6,
                        size.height - padding - ((value - low) / span).toFloat() * (size.height - 2 * padding),
                    )
                    previous?.let { drawLine(color, it, point, strokeWidth = 1.5.dp.toPx()) }
                    drawCircle(color, 2.dp.toPx(), point)
                    previous = point
                }
            }
        }
    }
}
