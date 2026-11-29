package com.fitgoblin

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.MonitorHeart
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.text.DecimalFormatSymbols

@Composable
internal fun HealthTracking(day: Long, entries: List<HealthEntry>, model: FitGoblinViewModel, saving: Boolean) {
    val today = entries.filter { it.day == day }
    val revision by model.dailyRevision.collectAsStateWithLifecycle()
    var openedAt by rememberSaveable(day) { mutableLongStateOf(revision) }
    var editing by rememberSaveable(day) { mutableStateOf<Long?>(null) }
    fun open(id: Long) {
        openedAt = revision
        editing = id
    }
    Panel(Modifier.fillMaxWidth()) {
        Heading(Icons.Rounded.MonitorHeart, "Food, Sleep & Measurements")
        Caption("Log food, sleep, steps, or a body measurement.")
        Button(onClick = { open(0) }, enabled = !saving) {
            Icon(Icons.Rounded.Add, contentDescription = null)
            Text("Add health entry")
        }
        today.forEach { entry ->
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    val label = if (entry.kind == HealthKind.Food) entry.note else entry.kind.label
                    Text("$label · ${formatStat(entry.amount, entry.kind.unit)}")
                    if (entry.kind == HealthKind.Food) {
                        val macros = listOfNotNull(
                            entry.protein?.let { "${formatStat(it, "g")} protein" },
                            entry.carbs?.let { "${formatStat(it, "g")} carbs" },
                            entry.fat?.let { "${formatStat(it, "g")} fat" },
                        )
                        if (macros.isNotEmpty()) Caption(macros.joinToString(" · "))
                    } else if (entry.note.isNotBlank()) Caption(entry.note)
                }
                IconButton(onClick = { open(entry.id) }, enabled = !saving) {
                    Icon(Icons.Rounded.Edit, contentDescription = "Edit ${entry.kind.label.lowercase()} entry")
                }
            }
        }
    }
    val id = editing ?: return
    if (openedAt != revision) return
    val existing = today.firstOrNull { it.id == id }
    if (id != 0L && existing == null) return
    HealthEditor(day, existing, model, saving) { editing = null }
}

@Composable
private fun HealthEditor(day: Long, entry: HealthEntry?, model: FitGoblinViewModel, saving: Boolean, dismiss: () -> Unit) {
    var kind by rememberSaveable { mutableStateOf(entry?.kind ?: HealthKind.Food) }
    var amount by rememberSaveable { mutableStateOf(entry?.amount?.let { formatStat(it, "", grouping = false) }.orEmpty()) }
    var note by rememberSaveable { mutableStateOf(entry?.note.orEmpty()) }
    var protein by rememberSaveable { mutableStateOf(entry?.protein?.let { formatStat(it, "", grouping = false) }.orEmpty()) }
    var carbs by rememberSaveable { mutableStateOf(entry?.carbs?.let { formatStat(it, "", grouping = false) }.orEmpty()) }
    var fat by rememberSaveable { mutableStateOf(entry?.fat?.let { formatStat(it, "", grouping = false) }.orEmpty()) }
    var confirmDelete by rememberSaveable { mutableStateOf(false) }
    var error by rememberSaveable { mutableStateOf<String?>(null) }
    var menu by remember { mutableStateOf(false) }
    val isFood = kind == HealthKind.Food
    val onSaved: (Boolean) -> Unit = { if (it) dismiss() else error = "Couldn’t update this entry. Try again." }
    AlertDialog(
        onDismissRequest = { if (!saving) { if (confirmDelete) confirmDelete = false else dismiss() } },
        title = { Text(if (confirmDelete) "Delete this entry?" else if (entry == null) "Add health entry" else "Edit health entry") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (confirmDelete) {
                    Text("This removes the entry from your log and progress.")
                } else {
                    Box {
                        OutlinedButton(enabled = !saving, onClick = { menu = true }) { Text(kind.label) }
                        DropdownMenu(menu, { menu = false }) {
                            HealthKind.entries.forEach { choice ->
                                DropdownMenuItem(text = { Text(choice.label) }, onClick = {
                                    if (kind != choice) amount = ""
                                    kind = choice
                                    menu = false
                                })
                            }
                        }
                    }
                    val label = when (kind) {
                        HealthKind.Sleep -> "Sleep duration (minutes)"
                        HealthKind.Steps -> "Steps to add"
                        HealthKind.Food -> "Calories (kcal)"
                        else -> "${kind.label} (${kind.unit})"
                    }
                    HealthNumber(amount, { amount = it }, label, !saving)
                    OutlinedTextField(note, { if (it.length <= 300) note = it }, enabled = !saving,
                        label = { Text(if (isFood) "Food name" else "Notes · optional") }, modifier = Modifier.fillMaxWidth())
                    if (isFood) {
                        HealthNumber(protein, { protein = it }, "Protein (g) · optional", !saving)
                        HealthNumber(carbs, { carbs = it }, "Carbs (g) · optional", !saving)
                        HealthNumber(fat, { fat = it }, "Fat (g) · optional", !saving)
                    }
                }
                error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = {
            TextButton(enabled = !saving, onClick = {
                if (confirmDelete && entry != null) {
                    model.deleteHealth(entry, onSaved)
                } else {
                    val value = healthNumber(amount)
                    val macroInputs = listOf(protein, carbs, fat)
                    val macros = macroInputs.map(::healthNumber)
                    error = when {
                        value == null || !validHealthAmount(kind, value) -> "Enter a valid amount for ${kind.label.lowercase()}."
                        isFood && note.isBlank() -> "Enter a food name."
                        isFood && macroInputs.indices.any { macroInputs[it].isNotBlank() && macros[it] == null } ->
                            "Enter a nonnegative amount for each macro or leave it blank."
                        else -> null
                    }
                    if (error == null && value != null) {
                        model.saveHealth(
                            HealthEntry(entry?.id ?: 0, day, entry?.recordedAt ?: System.currentTimeMillis(), kind, value,
                                note.trim(), macros[0].takeIf { isFood }, macros[1].takeIf { isFood }, macros[2].takeIf { isFood }),
                            onSaved,
                        )
                    }
                }
            }) { Text(if (confirmDelete) "Delete" else "Save") }
        },
        dismissButton = {
            Row {
                if (entry != null && !confirmDelete) TextButton(enabled = !saving, onClick = {
                    confirmDelete = true
                    error = null
                }) { Text("Delete") }
                TextButton(enabled = !saving, onClick = { if (confirmDelete) confirmDelete = false else dismiss() }) {
                    Text(if (confirmDelete) "Keep entry" else "Cancel")
                }
            }
        },
    )
}

@Composable
private fun HealthNumber(value: String, change: (String) -> Unit, label: String, enabled: Boolean) {
    OutlinedTextField(value, change, label = { Text(label) }, enabled = enabled, singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.fillMaxWidth())
}

internal fun healthNumber(input: String): Double? {
    val separator = DecimalFormatSymbols.getInstance().decimalSeparator
    val value = input.trim().replace(separator, '.')
    if (!value.matches(Regex("[0-9]+(\\.[0-9]{1,2})?"))) return null
    return value.toDoubleOrNull()?.takeIf { it in 0.0..1_000_000.0 }
}

internal fun validHealthAmount(kind: HealthKind, amount: Double): Boolean = when (kind) {
    HealthKind.Sleep -> amount in 1.0..1440.0 && amount % 1 == 0.0
    HealthKind.Steps -> amount in 0.0..1_000_000.0 && amount % 1 == 0.0
    HealthKind.Food -> amount in 0.0..1_000_000.0
    HealthKind.BodyFat -> amount > 0 && amount <= 100
    else -> amount > 0 && amount <= 1000
}
