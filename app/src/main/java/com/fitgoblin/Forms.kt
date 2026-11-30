package com.fitgoblin

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import java.util.Locale

@Composable
internal fun ProfileForm(
    profile: UserProfile?,
    saving: Boolean,
    modifier: Modifier = Modifier.safeDrawingPadding(),
    openExport: (() -> Unit)? = null,
    openBackup: (() -> Unit)? = null,
    save: (UserProfile, Double?, (Boolean) -> Unit) -> Unit,
) {
    val onboarding = profile == null
    var name by rememberSaveable { mutableStateOf(profile?.name.orEmpty()) }
    var imperial by rememberSaveable { mutableStateOf(profile?.imperial ?: false) }
    var track by rememberSaveable { mutableStateOf(profile?.trackWeight ?: true) }
    var goal by rememberSaveable { mutableStateOf(profile?.goalKg?.let { formatWeight(it, imperial, 4) }.orEmpty()) }
    var initial by rememberSaveable { mutableStateOf("") }
    var height by rememberSaveable { mutableStateOf(profile?.heightCm?.let { formatStat(it, "", false) }.orEmpty()) }
    var age by rememberSaveable { mutableStateOf(profile?.ageYears?.toString().orEmpty()) }
    var sex by rememberSaveable { mutableStateOf(profile?.estimateSex) }
    var activity by rememberSaveable { mutableStateOf(profile?.activityLevel) }
    var cycleSpeed by rememberSaveable { mutableStateOf(profile?.cyclingSpeedKmh?.let { formatStat(it, "", false) }.orEmpty()) }
    var bikeKind by rememberSaveable { mutableStateOf(profile?.defaultBikeKind ?: ActivityKind.RegularCycling.name) }
    var waterTarget by rememberSaveable { mutableStateOf(profile?.waterTargetMl?.toString().orEmpty()) }
    var caloriesTarget by rememberSaveable { mutableStateOf(profile?.calorieTargetKcal?.toString().orEmpty()) }
    var error by rememberSaveable { mutableStateOf<String?>(null) }
    var success by rememberSaveable { mutableStateOf(false) }
    val locale = Locale.getDefault()
    Box(modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Screen {
            Heading(Icons.Rounded.PersonOutline, if (onboarding) "Make it your adventure" else "Profile", large = true)
            if (onboarding) {
                GoblinHeader(name.ifBlank { "Adventurer" }, null)
                Caption("Set up your character. Your records stay on this device.")
            }
            Panel(Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        if (it.length <= 40) name = it
                        success = false
                    },
                    label = { Text("Character name") }, singleLine = true, modifier = Modifier.fillMaxWidth(),
                )
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Weight tracking", Modifier.weight(1f))
                    Switch(checked = track, onCheckedChange = { track = it; success = false })
                }
                if (track) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(false, true).forEach { choice ->
                            FilterChip(selected = imperial == choice, onClick = {
                                if (imperial != choice) {
                                    goal = parseWeight(goal, imperial, locale)?.let { formatWeight(it, choice, 4) }.orEmpty()
                                    initial = parseWeight(initial, imperial, locale)?.let { formatWeight(it, choice, 4) }.orEmpty()
                                    imperial = choice
                                    success = false
                                }
                            }, label = { Text(if (choice) "Pounds" else "Kilograms") })
                        }
                    }
                    val unit = if (imperial) "lb" else "kg"
                    if (onboarding) WeightInput(initial, { initial = it }, "Starting weight ($unit) · optional")
                    WeightInput(goal, { goal = it; success = false }, "Target weight ($unit) · optional")
                }
                Text("Cycling defaults", style = MaterialTheme.typography.titleMedium)
                Caption("Choose the bike type offered first when logging. Your usual speed is used for new high-assistance e-bike rides; you can change it per ride.")
                listOf(ActivityKind.RegularCycling, ActivityKind.ElectricCyclingLight, ActivityKind.ElectricCyclingHigh).forEach { option ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(selected = bikeKind == option.name, onClick = { bikeKind = option.name; success = false })
                        Text(option.label)
                    }
                }
                OutlinedTextField(cycleSpeed, { cycleSpeed = it; success = false }, label = { Text("Usual e-bike speed (km/h) · optional") },
                    singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.fillMaxWidth())
                Caption("If blank, high-assistance rides use 25.5 km/h when time is missing. Speed and calorie values are estimates.")
                Text("Intake estimates", style = MaterialTheme.typography.titleMedium)
                Caption("Fill in your adult profile details below and log your weight to calculate calories automatically. Age and sex provide a general drinks reference. Set a target weight above to adjust your calorie estimate.")
                WeightInput(height, { height = it; success = false }, "Height (cm) · optional")
                OutlinedTextField(age, { age = it; success = false }, label = { Text("Age in years · optional") },
                    singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth())
                Caption("Sex used by the estimate formula")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("female" to "Female", "male" to "Male").forEach { (value, label) ->
                        FilterChip(selected = sex == value, onClick = {
                            sex = if (sex == value) null else value
                            success = false
                        }, label = { Text(label) })
                    }
                }
                Caption("Daily activity level")
                listOf(
                    "sedentary" to "Mostly sitting",
                    "light" to "Lightly active",
                    "moderate" to "Moderately active",
                    "active" to "Very active",
                ).forEach { (value, label) ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(selected = activity == value, onClick = { activity = value; success = false })
                        Text(label)
                    }
                }
                Text("Manual overrides · optional", style = MaterialTheme.typography.titleSmall)
                Caption("Leave these empty for automatic estimates. Clear an existing value to switch back to automatic.")
                OutlinedTextField(caloriesTarget, { caloriesTarget = it; success = false },
                    label = { Text("Calorie override (kcal)") }, singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())
                OutlinedTextField(waterTarget, { waterTarget = it; success = false },
                    label = { Text("Water override (mL)") }, singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())
                Caption("Calories use the Mifflin–St Jeor maintenance estimate, adjusted by up to 10% (maximum 250 kcal) toward your target weight. At your target, the app uses maintenance. These are estimates, not medical advice.")
                Caption("The water reference is 1,600 mL or 2,000 mL of drinks for adults in moderate conditions; height and target weight do not reliably determine individual water needs. Water logs exclude other drinks.")
                Caption("Today, colours compare your logs with an estimated pace from 8am to 10pm; meals and drinking do not need to follow this schedule. Above-target colours compare with the full daily reference. Past days use the full daily reference. These are not a health diagnosis.")
                Caption("Needs vary with health, medication, climate, activity, and pregnancy. Set your own targets when appropriate.")
                error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                if (success) Caption("Settings saved.", Green)
                Button(onClick = {
                    val savedGoal = profile?.goalKg
                    val target = if (savedGoal != null && goal == formatWeight(savedGoal, imperial, 4)) {
                        savedGoal
                    } else {
                        parseWeight(goal, imperial, locale)
                    }
                    val starting = parseWeight(initial, imperial, locale)
                    val heightValue = healthNumber(height)
                    val ageValue = age.trim().toIntOrNull()
                    val cycleSpeedValue = healthNumber(cycleSpeed)
                    val waterValue = waterTarget.trim().toIntOrNull()
                    val caloriesValue = caloriesTarget.trim().toIntOrNull()
                    val validTargets = (waterTarget.isBlank() || waterValue != null && waterValue in 1..100_000) &&
                        (caloriesTarget.isBlank() || caloriesValue != null && caloriesValue in 1..100_000)
                    if (track && ((goal.isNotBlank() && target == null) || (initial.isNotBlank() && starting == null))) {
                        error = "Enter a valid positive weight or leave the field blank."
                    } else if (height.isNotBlank() && (heightValue == null || heightValue !in 80.0..250.0)) {
                        error = "Enter a height from 80 to 250 cm, or leave it blank."
                    } else if (age.isNotBlank() && (ageValue == null || ageValue !in 18..120)) {
                        error = "Enter an adult age from 18 to 120, or leave it blank."
                    } else if (cycleSpeed.isNotBlank() && (cycleSpeedValue == null || cycleSpeedValue !in 1.0..100.0)) {
                        error = "Enter a cycling speed from 1 to 100 km/h, or leave it blank."
                    } else if (!validTargets) {
                        error = "Enter positive whole-number targets or leave them blank."
                    } else {
                        error = null
                        save((profile ?: UserProfile(name = "Adventurer")).copy(
                            name = name.trim().ifBlank { "Adventurer" }, imperial = imperial,
                            trackWeight = track, goalKg = if (track) target else profile?.goalKg,
                            heightCm = heightValue, ageYears = ageValue, estimateSex = sex, activityLevel = activity,
                            cyclingSpeedKmh = cycleSpeedValue, defaultBikeKind = bikeKind,
                            waterTargetMl = waterValue, calorieTargetKcal = caloriesValue,
                        ),
                            starting.takeIf { track }) { saved ->
                            success = saved
                            if (!saved) error = "Couldn’t save your settings. Try again."
                        }
                    }
                }, enabled = !saving, modifier = Modifier.fillMaxWidth()) {
                    Text(if (onboarding) "Start adventure" else "Save settings")
                }
            }
            if (openBackup != null) Panel(Modifier.fillMaxWidth()) {
                Heading(Icons.Rounded.Backup, "Backup and restore")
                Caption(if (onboarding) "Restore your existing FitGoblin data from a backup." else "Save or restore your local profile, logs and saved meals.")
                TextButton(onClick = openBackup) { Text(if (onboarding) "Restore backup" else "Backup and restore") }
            }
            if (!onboarding && openExport != null) Panel(Modifier.fillMaxWidth()) {
                Heading(Icons.Rounded.FileDownload, "Export health data")
                Caption("Choose dates and records to save for analysis.")
                TextButton(onClick = openExport) { Text("Export data") }
            }
            if (!onboarding) AppUpdatePanel()
        }
    }
}

@Composable
private fun WeightInput(value: String, change: (String) -> Unit, label: String) {
    OutlinedTextField(value, change, label = { Text(label) }, singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.fillMaxWidth())
}

@Composable
internal fun WeightEditor(
    profile: UserProfile,
    entry: WeightEntry?,
    day: Long,
    saving: Boolean,
    dismiss: () -> Unit,
    save: (WeightEntry, (Boolean) -> Unit) -> Unit,
    delete: (WeightEntry, (Boolean) -> Unit) -> Unit,
) {
    var amount by rememberSaveable(entry?.id) { mutableStateOf(entry?.let { formatWeight(it.kg, profile.imperial, 4) }.orEmpty()) }
    var notes by rememberSaveable(entry?.id) { mutableStateOf(entry?.notes.orEmpty()) }
    var error by rememberSaveable(entry?.id) { mutableStateOf<String?>(null) }
    var confirm by rememberSaveable(entry?.id) { mutableStateOf(false) }
    val unit = if (profile.imperial) "lb" else "kg"
    val complete: (Boolean) -> Unit = { ok ->
        if (ok) {
            dismiss()
        } else {
            confirm = false
            error = "Couldn’t update this weigh-in. Try again."
        }
    }
    if (confirm && entry != null) {
        AlertDialog(
            onDismissRequest = { if (!saving) confirm = false },
            title = { Text("Delete weigh-in?") },
            text = { Text("This removes the entry from your device and updates your trend.") },
            confirmButton = { TextButton(enabled = !saving, onClick = { delete(entry, complete) }) { Text("Delete") } },
            dismissButton = { TextButton(enabled = !saving, onClick = { confirm = false }) { Text("Keep entry") } },
        )
    } else {
        AlertDialog(
            onDismissRequest = { if (!saving) dismiss() },
            title = { Text(if (entry == null) "Log weight" else "Edit weigh-in") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    WeightInput(amount, { amount = it }, "Weight ($unit)")
                    OutlinedTextField(notes, { if (it.length <= 300) notes = it }, label = { Text("Notes · optional") },
                        minLines = 2, maxLines = 4, modifier = Modifier.fillMaxWidth())
                    error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                }
            },
            confirmButton = {
                TextButton(enabled = !saving, onClick = {
                    val kg = if (entry != null && amount == formatWeight(entry.kg, profile.imperial, 4)) {
                        entry.kg
                    } else {
                        parseWeight(amount, profile.imperial, Locale.getDefault())
                    }
                    if (kg == null) error = "Enter a valid positive weight."
                    else save((entry ?: newWeight(kg, day)).copy(kg = kg, notes = notes.trim()), complete)
                }) { Text("Save") }
            },
            dismissButton = {
                Row {
                    if (entry != null) TextButton(enabled = !saving, onClick = { confirm = true }) { Text("Delete") }
                    TextButton(enabled = !saving, onClick = dismiss) { Text("Cancel") }
                }
            },
        )
    }
}
