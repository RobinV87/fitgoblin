package com.fitgoblin

import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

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

@Composable
internal fun IntakeIndicator(amount: Double?, target: Int?, unit: String, prefix: String = "") {
    val actual = amount?.let { formatStat(it, unit) } ?: "No entries"
    if (target == null || target <= 0) {
        Text("$prefix$actual · Add profile details for an estimate", style = MaterialTheme.typography.bodySmall)
        return
    }
    if (amount == null) {
        Text("$prefix$actual · Target ${formatStat(target.toDouble(), unit)}", style = MaterialTheme.typography.bodySmall)
        return
    }
    val band = intakeBand(amount, target) ?: return
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text("$prefix$actual / ${formatStat(target.toDouble(), unit)}", style = MaterialTheme.typography.bodySmall)
        Text(band.label, color = bandColor(band), fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.labelMedium)
    }
}
