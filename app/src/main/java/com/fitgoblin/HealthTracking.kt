package com.fitgoblin

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Delete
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
internal fun HealthTracking(day: Long, records: Records, model: FitGoblinViewModel, saving: Boolean, training: Boolean, quickFood: Boolean = false) {
    val today = records.health.filter { it.day == day }
    val revision by model.dailyRevision.collectAsStateWithLifecycle()
    var openedAt by rememberSaveable(day) { mutableLongStateOf(revision) }
    var editing by rememberSaveable(day) { mutableStateOf<Long?>(if (quickFood) 0L else null) }
    var selectedKind by rememberSaveable(day) { mutableStateOf(HealthKind.Food) }
    var foodTemplate by remember { mutableStateOf<SavedFood?>(null) }
    var removeTemplate by remember { mutableStateOf<SavedFood?>(null) }
    var foodMessage by remember { mutableStateOf<String?>(null) }
    fun open(id: Long, kind: HealthKind) {
        openedAt = revision
        selectedKind = kind
        editing = id
    }
    val sections = if (training) listOf(
        "Steps" to listOf(HealthKind.Steps),
    ) else listOf(
        "Food" to listOf(HealthKind.Food),
        "Sleep" to listOf(HealthKind.Sleep),
        "Body measurements" to HealthKind.entries.filter { it !in listOf(HealthKind.Food, HealthKind.Sleep, HealthKind.Steps) },
    )
    sections.forEach { (title, kinds) ->
        val matching = today.filter { it.kind in kinds }
        Panel(Modifier.fillMaxWidth()) {
            Heading(Icons.Rounded.MonitorHeart, title)
            if (title == "Food") {
                val target = records.profile?.let { targetsForDay(it, records.weights, day) }
                IntakeIndicator(
                    amount = matching.takeIf { it.isNotEmpty() }?.sumOf { it.amount },
                    target = target?.calories, unit = "kcal", day = day,
                )
                target?.calorieSource?.let { Caption(it) }
            } else if (matching.isEmpty()) Caption("No ${title.lowercase()} logged for this day.")
            matching.forEach { entry ->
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
                    IconButton(onClick = { open(entry.id, entry.kind) }, enabled = !saving) {
                        Icon(Icons.Rounded.Edit, contentDescription = "Edit ${entry.kind.label.lowercase()} entry")
                    }
                    if (entry.kind == HealthKind.Food) TextButton(enabled = !saving, onClick = {
                        foodTemplate = SavedFood(name = entry.note, calories = entry.amount, protein = entry.protein, carbs = entry.carbs, fat = entry.fat)
                    }) { Text("Save") }
                }
            }
            if (title == "Food") {
                if (matching.isNotEmpty()) TextButton(enabled = !saving, onClick = {
                    foodTemplate = savedMealFrom(matching)
                }) { Text("Save this day's foods as a meal") }
                if (records.savedFoods.isNotEmpty()) {
                    Caption("Saved foods and meals")
                    records.savedFoods.forEach { food ->
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Text("${food.name} · ${formatStat(food.calories, "kcal")}", Modifier.weight(1f))
                            TextButton(enabled = !saving, onClick = {
                                model.saveHealth(HealthEntry(day = day, recordedAt = System.currentTimeMillis(), kind = HealthKind.Food,
                                    amount = food.calories, note = food.name, protein = food.protein, carbs = food.carbs, fat = food.fat)) {
                                    foodMessage = if (it) "Added ${food.name}." else "Couldn’t add ${food.name}. Try again."
                                }
                            }) { Text("Add") }
                            IconButton(enabled = !saving, onClick = { removeTemplate = food }) {
                                Icon(Icons.Rounded.Delete, "Delete saved ${food.name}")
                            }
                        }
                    }
                }
                foodMessage?.let { Caption(it) }
            }
            if (kinds.size == 1) {
                TextButton(onClick = { open(0, kinds.first()) }, enabled = !saving) {
                    Text("Log ${title.lowercase()}")
                }
            } else {
                var menu by remember { mutableStateOf(false) }
                Box {
                    TextButton(onClick = { menu = true }, enabled = !saving) { Text("Log measurement") }
                    DropdownMenu(menu, { menu = false }) {
                        kinds.forEach { kind ->
                            DropdownMenuItem(text = { Text(kind.label) }, onClick = {
                                menu = false
                                open(0, kind)
                            })
                        }
                    }
                }
            }
        }
    }
    foodTemplate?.let { template ->
        var templateName by remember(template) { mutableStateOf(template.name) }
        var templateError by remember(template) { mutableStateOf<String?>(null) }
        AlertDialog(onDismissRequest = { if (!saving) foodTemplate = null },
            title = { Text("Save food or meal") },
            text = { Column {
                OutlinedTextField(templateName, { if (it.length <= 100) templateName = it }, label = { Text("Name") }, singleLine = true)
                Caption("${formatStat(template.calories, "kcal")} per saved entry. Missing macros stay unknown.")
                templateError?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            } },
            confirmButton = { TextButton(enabled = !saving, onClick = {
                if (templateName.isBlank()) templateError = "Enter a name."
                else model.saveFood(template.copy(name = templateName.trim())) {
                    if (it) { foodTemplate = null; foodMessage = "Saved for next time." } else templateError = "Couldn’t save. Try again."
                }
            }) { Text("Save") } },
            dismissButton = { TextButton(enabled = !saving, onClick = { foodTemplate = null }) { Text("Cancel") } })
    }
    removeTemplate?.let { food ->
        AlertDialog(onDismissRequest = { if (!saving) removeTemplate = null }, title = { Text("Remove saved ${food.name}?") },
            text = { Text("Your logged entries will stay in your history.") },
            confirmButton = { TextButton(enabled = !saving, onClick = {
                model.deleteFood(food) { if (it) { removeTemplate = null; foodMessage = "Removed saved food." } else foodMessage = "Couldn’t remove it. Try again." }
            }) { Text("Remove") } },
            dismissButton = { TextButton(enabled = !saving, onClick = { removeTemplate = null }) { Text("Cancel") } })
    }
    val id = editing ?: return
    if (openedAt != revision) return
    val existing = today.firstOrNull { it.id == id }
    if (id != 0L && existing == null) return
    HealthEditor(day, existing, selectedKind, model, saving) { editing = null }
}

internal fun savedMealFrom(entries: List<HealthEntry>): SavedFood {
    val food = entries.filter { it.kind == HealthKind.Food }
    require(food.isNotEmpty())
    fun totalIfComplete(select: (HealthEntry) -> Double?): Double? = food.mapNotNull(select).let { values ->
        if (values.size == food.size) values.sum() else null
    }
    return SavedFood(name = "", calories = food.sumOf { it.amount },
        protein = totalIfComplete { it.protein }, carbs = totalIfComplete { it.carbs }, fat = totalIfComplete { it.fat })
}

@Composable
private fun HealthEditor(day: Long, entry: HealthEntry?, selectedKind: HealthKind, model: FitGoblinViewModel, saving: Boolean, dismiss: () -> Unit) {
    val kind = entry?.kind ?: selectedKind
    var amount by rememberSaveable { mutableStateOf(entry?.amount?.let { formatStat(it, "", grouping = false) }.orEmpty()) }
    var note by rememberSaveable { mutableStateOf(entry?.note.orEmpty()) }
    var protein by rememberSaveable { mutableStateOf(entry?.protein?.let { formatStat(it, "", grouping = false) }.orEmpty()) }
    var carbs by rememberSaveable { mutableStateOf(entry?.carbs?.let { formatStat(it, "", grouping = false) }.orEmpty()) }
    var fat by rememberSaveable { mutableStateOf(entry?.fat?.let { formatStat(it, "", grouping = false) }.orEmpty()) }
    var confirmDelete by rememberSaveable { mutableStateOf(false) }
    var error by rememberSaveable { mutableStateOf<String?>(null) }
    val isFood = kind == HealthKind.Food
    val onSaved: (Boolean) -> Unit = { if (it) dismiss() else error = "Couldn’t update this entry. Try again." }
    AlertDialog(
        onDismissRequest = { if (!saving) { if (confirmDelete) confirmDelete = false else dismiss() } },
        title = { Text(if (confirmDelete) "Delete this entry?" else if (entry == null) "Log ${kind.label.lowercase()}" else "Edit ${kind.label.lowercase()}") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (confirmDelete) {
                    Text("This removes the entry from your log and progress.")
                } else {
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
