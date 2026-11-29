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
    save: (UserProfile, Double?, (Boolean) -> Unit) -> Unit,
) {
    val onboarding = profile == null
    var name by rememberSaveable { mutableStateOf(profile?.name.orEmpty()) }
    var imperial by rememberSaveable { mutableStateOf(profile?.imperial ?: false) }
    var track by rememberSaveable { mutableStateOf(profile?.trackWeight ?: true) }
    var goal by rememberSaveable { mutableStateOf(profile?.goalKg?.let { formatWeight(it, imperial, 4) }.orEmpty()) }
    var initial by rememberSaveable { mutableStateOf("") }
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
                    if (track && ((goal.isNotBlank() && target == null) || (initial.isNotBlank() && starting == null))) {
                        error = "Enter a valid positive weight or leave the field blank."
                    } else {
                        error = null
                        save(UserProfile(name = name.trim().ifBlank { "Adventurer" }, imperial = imperial,
                            trackWeight = track, goalKg = if (track) target else profile?.goalKg),
                            starting.takeIf { track }) { saved ->
                            success = saved
                            if (!saved) error = "Couldn’t save your settings. Try again."
                        }
                    }
                }, enabled = !saving, modifier = Modifier.fillMaxWidth()) {
                    Text(if (onboarding) "Start adventure" else "Save settings")
                }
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
