package com.fitgoblin

import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import java.time.LocalDateTime

internal enum class IntakeBand(val label: String) {
    FarBelow("Well below target"),
    Below("Near target · below"),
    OnTarget("Within target range"),
    Above("Near target · above"),
    FarAbove("Well above target"),
}

internal fun intakeBand(amount: Double, target: Int): IntakeBand? {
    if (!amount.isFinite() || amount < 0 || target <= 0) return null
    val ratio = amount / target
    return when {
        ratio < 0.80 -> IntakeBand.FarBelow
        ratio < 0.95 -> IntakeBand.Below
        ratio <= 1.05 -> IntakeBand.OnTarget
        ratio <= 1.20 -> IntakeBand.Above
        else -> IntakeBand.FarAbove
    }
}

internal fun bandColor(band: IntakeBand): Color = when (band) {
    IntakeBand.FarBelow, IntakeBand.FarAbove -> Color(0xFFFF7777)
    IntakeBand.Below, IntakeBand.Above -> Gold
    IntakeBand.OnTarget -> Green
}

internal data class IntakeComparison(val band: IntakeBand, val label: String, val paceTarget: Int? = null)

/** An illustrative daytime pace, not a prescription or personalised meal schedule. */
internal fun intakeComparison(amount: Double, target: Int, day: Long, now: LocalDateTime): IntakeComparison? {
    if (!amount.isFinite() || amount < 0 || target <= 0 || day > now.toLocalDate().toEpochDay()) return null
    val today = day == now.toLocalDate().toEpochDay()
    val minutes = now.hour * 60 + now.minute
    if (!today || minutes >= 22 * 60) {
        val band = intakeBand(amount, target) ?: return null
        return IntakeComparison(band, band.label)
    }
    if (amount > target * 1.05) {
        val band = if (amount > target * 1.2) IntakeBand.FarAbove else IntakeBand.Above
        return IntakeComparison(band, "Above daily reference")
    }
    if (minutes <= 8 * 60) return null
    val fraction = (minutes - 8 * 60).toDouble() / (14 * 60)
    val pace = target * fraction
    val ratio = amount / pace
    val band = when {
        ratio < 0.4 -> IntakeBand.FarBelow
        ratio < 0.65 -> IntakeBand.Below
        else -> IntakeBand.OnTarget
    }
    val label = when (band) {
        IntakeBand.FarBelow -> "Well below example pace"
        IntakeBand.Below -> "Below example pace"
        else -> "At or above example pace"
    }
    return IntakeComparison(band, label, pace.toInt())
}

@Composable
internal fun rememberIntakeNow(): LocalDateTime {
    val now by produceState(initialValue = LocalDateTime.now()) {
        while (true) {
            value = LocalDateTime.now()
            delay(60_000)
        }
    }
    return now
}

@Composable
internal fun IntakeIndicator(amount: Double?, target: Int?, unit: String, day: Long, prefix: String = "") {
    val now = rememberIntakeNow()
    val actual = amount?.let { formatStat(it, unit) } ?: "No entries"
    if (target == null || target <= 0) {
        Text("$prefix$actual · Add profile details for an estimate", style = MaterialTheme.typography.bodySmall)
        return
    }
    if (amount == null) {
        Text("$prefix$actual · Target ${formatStat(target.toDouble(), unit)}", style = MaterialTheme.typography.bodySmall)
        return
    }
    val comparison = intakeComparison(amount, target, day, now)
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text("$prefix$actual / ${formatStat(target.toDouble(), unit)} daily", style = MaterialTheme.typography.bodySmall)
        comparison?.let {
            Text(it.label, color = bandColor(it.band), fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.labelMedium)
            it.paceTarget?.let { pace ->
                Text("Example pace now: ${formatStat(pace.toDouble(), unit)} · 8am–10pm", style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}
