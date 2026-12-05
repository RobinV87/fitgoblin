package com.fitgoblin

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

@Composable
internal fun BackupScreen(model: FitGoblinViewModel, hasProfile: Boolean, onBack: () -> Unit, onRestored: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val saving by model.saving.collectAsStateWithLifecycle()
    val hasRecovery by model.hasRecovery.collectAsStateWithLifecycle()
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    var preview by remember { mutableStateOf<Records?>(null) }
    val create = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(backupMimeType())) { uri ->
        if (uri != null) {
            busy = true
            message = null
            scope.launch {
                val result = runCatching {
                    val snapshot = model.backupSnapshot()
                    withContext(Dispatchers.IO) {
                        val contents = encodeBackup(snapshot)
                        decodeBackup(contents) // Refuse to save a backup this version cannot restore.
                        writeBackupDocument(context, uri, contents)
                    }
                }
                busy = false
                message = if (result.isSuccess) "Backup saved. Keep the file somewhere safe." else "Couldn’t save the backup. Please try again."
            }
        }
    }
    val select = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            busy = true
            message = null
            scope.launch {
                val result = withContext(Dispatchers.IO) {
                    runCatching {
                        decodeBackup(readBackupDocument(context, uri))
                    }
                }
                busy = false
                result.onSuccess { preview = it }.onFailure { message = "This file isn’t a valid supported FitGoblin backup. No data was changed." }
            }
        }
    }
    Screen {
        TextButton(onClick = onBack, enabled = !busy && !saving) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, null); Spacer(Modifier.width(6.dp)); Text("Back") }
        Heading(Icons.Rounded.Backup, "Backup and restore", large = true)
        Panel(Modifier.fillMaxWidth()) {
            Caption("Backups contain your profile, health logs and saved meals. They are not encrypted; keep them somewhere private.")
            Caption("A backup can be restored on a new phone. The CSV export is for analysis and cannot be restored.")
            if (hasProfile) Button(enabled = !busy && !saving, modifier = Modifier.fillMaxWidth(), onClick = {
                message = null
                runCatching { create.launch("FitGoblin-backup-${LocalDate.now()}.${backupExtension()}") }
                    .onFailure { message = "Couldn’t open the file picker." }
            }) { Text("Save backup") }
            OutlinedButton(enabled = !busy && !saving, modifier = Modifier.fillMaxWidth(), onClick = {
                message = null
                runCatching { select.launch(arrayOf("application/json", "text/plain", "application/octet-stream", "application/zip")) }
                    .onFailure { message = "Couldn’t open the file picker." }
            }) { Text("Choose backup to restore") }
            if (hasRecovery) {
                Caption("A private recovery snapshot is available. Restoring it also saves your current records first.")
                OutlinedButton(enabled = !busy && !saving, modifier = Modifier.fillMaxWidth(), onClick = {
                    busy = true
                    message = null
                    scope.launch {
                        try { preview = model.recoveryPreview() }
                        catch (cancelled: kotlinx.coroutines.CancellationException) { throw cancelled }
                        catch (_: Exception) { message = "Recovery snapshot could not be read. No records changed." }
                        finally { busy = false }
                    }
                }) { Text("Restore previous records") }
            }
            if (busy || saving) Caption("Working…")
            message?.let { Caption(it, Ink) }
        }
    }
    preview?.let { backup ->
        AlertDialog(onDismissRequest = { if (!saving) preview = null }, title = { Text("Replace current data?") },
            text = { Text("This backup contains ${backup.weights.size} weigh-ins, ${backup.water.size} water entries, ${backup.activities.size} activities, ${backup.health.size} health entries and ${backup.savedFoods.size} saved foods or meals. Restoring replaces the current profile and all local records. If you have a profile, FitGoblin saves a private recovery snapshot before replacing your records. Keep an external backup too.") },
            confirmButton = { TextButton(enabled = !saving, onClick = {
                model.restoreBackup(backup) { ok ->
                    preview = null
                    if (ok) onRestored() else message = "Restore failed. Your existing records were not changed; check available storage and try again."
                }
            }) { Text("Replace and restore") } },
            dismissButton = { TextButton(enabled = !saving, onClick = { preview = null }) { Text("Cancel") } })
    }
}
