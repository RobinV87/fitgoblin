package com.fitgoblin

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DirectionsWalk
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle

private enum class EntryType { Water, Activity }

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun DailyTracking(day: Long, records: Records, model: FitGoblinViewModel, saving: Boolean, training: Boolean, quickActivity: Boolean = false) {
    val revision by model.dailyRevision.collectAsStateWithLifecycle()
    var openedAt by rememberSaveable(day) { mutableLongStateOf(revision) }
    var editor by rememberSaveable(day) { mutableStateOf<EntryType?>(if (quickActivity) EntryType.Activity else null) }
    var entryId by rememberSaveable(day) { mutableLongStateOf(0) }
    var quickError by rememberSaveable(day) { mutableStateOf(false) }

    fun open(type: EntryType, id: Long = 0) {
        openedAt = revision
        entryId = id
        editor = type
    }

    val water = records.water.filter { it.day == day }
    val activities = records.activities.filter { it.day == day }
    if (!training) Panel(Modifier.fillMaxWidth()) {
        Heading(Icons.Rounded.WaterDrop, "Water", tint = Blue)
        val target = records.profile?.let { targetsForDay(it, records.weights, day) }
        IntakeIndicator(
            amount = water.takeIf { it.isNotEmpty() }?.sumOf { it.milliliters.toLong() }?.toDouble(),
            target = target?.water, unit = "mL", day = day,
        )
        target?.waterSource?.let { Caption(it) }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for (amount in listOf(250, 500)) {
                OutlinedButton(enabled = !saving, onClick = {
                    quickError = false
                    model.saveWater(WaterEntry(day = day, recordedAt = System.currentTimeMillis(), milliliters = amount)) {
                        quickError = !it
                    }
                }) { Text("+${amount} mL") }
            }
            TextButton(enabled = !saving, onClick = { open(EntryType.Water) }) { Text("Custom amount") }
        }
        if (quickError) Text("Couldn’t log water. Try again.", color = MaterialTheme.colorScheme.error)
        water.forEach { entry ->
            DailyEntryRow("${entry.milliliters} mL", "", "Edit water entry", saving) {
                open(EntryType.Water, entry.id)
            }
        }
    }

    if (training) Panel(Modifier.fillMaxWidth()) {
        Heading(Icons.AutoMirrored.Rounded.DirectionsWalk, "Activity")
        if (activities.isEmpty()) Caption("No activities logged for this day.")
        else if (activities.any { it.minutes > 0 }) Text("${activities.sumOf { it.minutes.toLong() }} min logged${if (activities.any { it.minutes == 0 }) " · some durations not logged" else ""}")
        else Caption("No durations logged for this day.")
        val cycling = activities.filter { it.kind.isCycling() }
        val distances = cycling.mapNotNull { it.distanceKm }
        if (distances.isNotEmpty()) Caption("Cycling distance: ${formatStat(if (records.profile?.imperial == true) distances.sum() / 1.609344 else distances.sum(), if (records.profile?.imperial == true) "mi" else "km")}${if (distances.size < cycling.size) " · some distances not logged" else ""}", Ink)
        val estimated = cycling.mapNotNull { cyclingCalories(it, records.profile, records.weights) }
        if (estimated.isNotEmpty()) Caption("Cycling: ~${estimated.sumOf { it.toLong() }} kcal total estimate${if (estimated.size < cycling.size) " · some rides missing estimates" else ""}", Ink)
        if (cycling.isNotEmpty()) Caption("Estimated total energy, including rest. Assistance, effort and terrain change the result; not added to your food target.")
        Button(enabled = !saving, onClick = { open(EntryType.Activity) }) { Text("Log activity") }
        activities.forEach { entry ->
            val estimate = cyclingCalories(entry, records.profile, records.weights)
            val details = listOfNotNull(
                if (!entry.kind.isCycling()) null else if (estimate != null) "~$estimate kcal estimated total${if (entry.minutes == 0) " · assumes ${formatStat(cyclingSpeed(entry)!!, "km/h")} average" else ""}" else if (entry.kind == ActivityKind.Cycling) "Edit to select bike type for an estimate" else if (records.profile?.trackWeight != true) "Enable weight tracking for an estimate" else if (entry.minutes == 0 && cyclingSpeed(entry) == null) "Add duration or average speed for a calorie estimate" else "Log your weight on or before this day for an estimate",
                entry.notes.takeIf { it.isNotBlank() },
            ).joinToString(" · ")
            val distance = entry.distanceKm?.let { formatStat(if (records.profile?.imperial == true) it / 1.609344 else it, if (records.profile?.imperial == true) "mi" else "km") }
            val description = listOfNotNull(entry.kind.label, distance, entry.minutes.takeIf { it > 0 }?.let { "$it min" }).joinToString(" · ")
            DailyEntryRow(description, details, "Edit ${entry.kind.label}", saving) {
                open(EntryType.Activity, entry.id)
            }
        }
    }

    val type = editor ?: return
    if (openedAt != revision) return
    val waterEntry = water.firstOrNull { type == EntryType.Water && it.id == entryId }
    val activityEntry = activities.firstOrNull { type == EntryType.Activity && it.id == entryId }
    if (entryId != 0L && waterEntry == null && activityEntry == null) return

    DailyEntryEditor(
        type, waterEntry, activityEntry, saving, records.profile, dismiss = { editor = null },
        save = { amount, kind, distance, speed, notes, done ->
            val now = System.currentTimeMillis()
            when (type) {
                EntryType.Water -> model.saveWater(
                    (waterEntry ?: WaterEntry(day = day, recordedAt = now, milliliters = amount)).copy(milliliters = amount),
                    done,
                )
                EntryType.Activity -> model.saveActivity(
                    (activityEntry ?: ActivityEntry(day = day, recordedAt = now, kind = kind, minutes = amount))
                        .copy(kind = kind, minutes = amount, distanceKm = distance, speedKmh = speed, notes = notes),
                    done,
                )
            }
        },
        delete = { done ->
            waterEntry?.let { model.deleteWater(it, done) }
            activityEntry?.let { model.deleteActivity(it, done) }
        },
    )
}

@Composable
private fun DailyEntryRow(title: String, notes: String, editLabel: String, saving: Boolean, edit: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title)
            if (notes.isNotBlank()) Caption(notes)
        }
        IconButton(enabled = !saving, onClick = edit) { Icon(Icons.Rounded.Edit, editLabel) }
    }
}

@Composable
private fun DailyEntryEditor(
    type: EntryType,
    water: WaterEntry?,
    activity: ActivityEntry?,
    saving: Boolean,
    profile: UserProfile?,
    dismiss: () -> Unit,
    save: (Int, ActivityKind, Double?, Double?, String, (Boolean) -> Unit) -> Unit,
    delete: ((Boolean) -> Unit) -> Unit,
) {
    val editing = water != null || activity != null
    val isWater = type == EntryType.Water
    val imperial = profile?.imperial == true
    val name = if (isWater) "water entry" else "activity"
    var amount by rememberSaveable { mutableStateOf((water?.milliliters ?: activity?.minutes?.takeIf { it > 0 })?.toString().orEmpty()) }
    val existingDistance = activity?.distanceKm
    val originalDistance = existingDistance?.let { formatStat(if (imperial) it / 1.609344 else it, "", false) }.orEmpty()
    var distance by rememberSaveable { mutableStateOf(originalDistance) }
    var kind by rememberSaveable { mutableStateOf(activity?.kind ?: ActivityKind.entries.firstOrNull { it.name == profile?.defaultBikeKind && it != ActivityKind.Cycling && it.isCycling() } ?: ActivityKind.RegularCycling) }
    val initialSpeed = activity?.speedKmh ?: if (activity == null && kind in listOf(ActivityKind.ElectricCyclingLight, ActivityKind.ElectricCyclingHigh)) profile?.cyclingSpeedKmh else null
    var speed by rememberSaveable { mutableStateOf(initialSpeed?.let { formatStat(it, "", false) }.orEmpty()) }
    var notes by rememberSaveable { mutableStateOf(activity?.notes.orEmpty()) }
    var confirmDelete by rememberSaveable { mutableStateOf(false) }
    var error by rememberSaveable { mutableStateOf<String?>(null) }
    val complete: (Boolean) -> Unit = { success ->
        if (success) dismiss()
        else {
            confirmDelete = false
            error = "Couldn’t update this entry. Try again."
        }
    }
    AlertDialog(
        onDismissRequest = { if (!saving) { if (confirmDelete) confirmDelete = false else dismiss() } },
        title = { Text(if (confirmDelete) "Delete $name?" else if (editing) "Edit $name" else if (isWater) "Log water" else "Log activity") },
        text = {
            if (confirmDelete) {
                Text("This removes the entry from your daily log.")
            } else {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (!isWater) {
                        var expanded by remember { mutableStateOf(false) }
                        Box {
                            OutlinedButton(enabled = !saving, onClick = { expanded = true }) { Text("Activity type · ${kind.label}") }
                            DropdownMenu(expanded, { expanded = false }) {
                                ActivityKind.entries.filter { it != ActivityKind.Cycling }.forEach { choice ->
                                    DropdownMenuItem(text = { Text(choice.label) }, onClick = {
                                        if (activity == null && choice in listOf(ActivityKind.ElectricCyclingLight, ActivityKind.ElectricCyclingHigh) && speed.isBlank()) {
                                            speed = profile?.cyclingSpeedKmh?.let { formatStat(it, "", false) }.orEmpty()
                                        }
                                        kind = choice
                                        expanded = false
                                    })
                                }
                            }
                        }
                        if (kind.isCycling()) {
                            OutlinedTextField(distance, { distance = it }, enabled = !saving, singleLine = true,
                                modifier = Modifier.fillMaxWidth(), label = { Text("Distance (${if (imperial) "mi" else "km"})") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
                            OutlinedTextField(speed, { speed = it }, enabled = !saving, singleLine = true,
                                modifier = Modifier.fillMaxWidth(), label = { Text("Average speed (km/h) · optional") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
                            Caption("Add distance or duration. If time is missing, the estimate uses your entered average speed. New high-assistance rides use your profile default (or 25.5 km/h) if blank. Stops, effort and terrain affect estimates.")
                        }
                    }
                    OutlinedTextField(
                        amount, { amount = it }, enabled = !saving, singleLine = true, modifier = Modifier.fillMaxWidth(),
                        label = { Text(if (isWater) "Water (mL)" else if (kind.isCycling()) "Duration (minutes) · optional" else "Duration (minutes)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    )
                    if (!isWater) {
                        OutlinedTextField(
                            notes, { if (it.length <= 300) notes = it }, enabled = !saving, modifier = Modifier.fillMaxWidth(),
                            label = { Text("Notes · optional") },
                            supportingText = {
                                Text(if (kind == ActivityKind.Lifting) "Exercises, sets, reps, or load" else "Route, distance, or effort")
                            },
                            minLines = 2, maxLines = 3,
                        )
                    }
                    error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                }
            }
        },
        confirmButton = {
            TextButton(enabled = !saving, onClick = {
                if (confirmDelete) {
                    delete(complete)
                } else {
                    val value = amount.trim().toIntOrNull()
                    val max = if (isWater) Int.MAX_VALUE else 1440
                    val km = if (distance == originalDistance && existingDistance != null) existingDistance else healthNumber(distance)?.let { if (imperial) it * 1.609344 else it }
                    val kmh = healthNumber(speed)
                    val rideSpeed = if (!isWater && kind.isCycling()) kmh ?: if (activity == null && kind == ActivityKind.ElectricCyclingHigh) profile?.cyclingSpeedKmh ?: 25.5 else null else null
                    if (!isWater && kind.isCycling() && speed.isNotBlank() && (kmh == null || kmh !in 1.0..100.0)) {
                        error = "Enter a speed from 1 to 100 km/h, or leave it blank."
                    } else if (!isWater && kind.isCycling() && distance.isNotBlank() && (km == null || !km.isFinite() || km <= 0 || km > 10000)) {
                        error = "Enter a valid positive distance."
                    } else if (!isWater && kind.isCycling() && amount.isBlank() && km != null) {
                        error = null
                        save(0, kind, km, rideSpeed, notes.trim(), complete)
                    } else if (value == null || value !in 1..max) {
                        error = if (isWater) "Enter a positive whole number in mL." else if (kind.isCycling() && amount.isBlank()) "Enter distance or duration." else "Enter a duration from 1 to 1440 minutes."
                    } else {
                        error = null
                        save(value, kind, if (!isWater && kind.isCycling()) km else null, rideSpeed, notes.trim(), complete)
                    }
                }
            }) { Text(if (confirmDelete) "Delete" else "Save") }
        },
        dismissButton = {
            Row {
                if (editing && !confirmDelete) TextButton(enabled = !saving, onClick = { confirmDelete = true }) { Text("Delete") }
                TextButton(enabled = !saving, onClick = {
                    if (confirmDelete) confirmDelete = false else dismiss()
                }) { Text(if (confirmDelete) "Keep entry" else "Cancel") }
            }
        },
    )
}
