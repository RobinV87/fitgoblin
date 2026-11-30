package com.fitgoblin

import android.net.Uri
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
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.charset.CodingErrorAction
import java.time.LocalDate

private fun readBackupBytes(uri: Uri, context: android.content.Context): ByteArray {
    val input = context.contentResolver.openInputStream(uri) ?: error("Cannot open file")
    return input.use { stream ->
        val result = ByteArrayOutputStream()
        val buffer = ByteArray(8192)
        while (true) {
            val n = stream.read(buffer)
            if (n < 0) break
            require(result.size() + n <= MAX_BACKUP_BYTES)
            result.write(buffer, 0, n)
        }
        result.toByteArray()
    }
}

@Composable
internal fun BackupScreen(model: FitGoblinViewModel, hasProfile: Boolean, onBack: () -> Unit, onRestored: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val saving by model.saving.collectAsStateWithLifecycle()
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    var preview by remember { mutableStateOf<Records?>(null) }
    val create = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) {
            busy = true
            message = null
            scope.launch {
                val result = runCatching {
                    val snapshot = model.backupSnapshot()
                    withContext(Dispatchers.IO) {
                        val contents = encodeBackup(snapshot)
                        decodeBackup(contents) // Refuse to save a backup this version cannot restore.
                        val output = context.contentResolver.openOutputStream(uri, "wt") ?: error("Cannot open file")
                        output.bufferedWriter(Charsets.UTF_8).use { it.write(contents) }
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
                        val bytes = readBackupBytes(uri, context)
                        val text = Charsets.UTF_8.newDecoder().onMalformedInput(CodingErrorAction.REPORT)
                            .onUnmappableCharacter(CodingErrorAction.REPORT).decode(ByteBuffer.wrap(bytes)).toString()
                        decodeBackup(text)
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
                runCatching { create.launch("FitGoblin-backup-${LocalDate.now()}.json") }
                    .onFailure { message = "Couldn’t open the file picker." }
            }) { Text("Save backup") }
            OutlinedButton(enabled = !busy && !saving, modifier = Modifier.fillMaxWidth(), onClick = {
                message = null
                runCatching { select.launch(arrayOf("application/json", "text/plain", "application/octet-stream")) }
                    .onFailure { message = "Couldn’t open the file picker." }
            }) { Text("Choose backup to restore") }
            if (busy || saving) Caption("Working…")
            message?.let { Caption(it, Ink) }
        }
    }
    preview?.let { backup ->
        AlertDialog(onDismissRequest = { if (!saving) preview = null }, title = { Text("Replace current data?") },
            text = { Text("This backup contains ${backup.weights.size} weigh-ins, ${backup.water.size} water entries, ${backup.activities.size} activities, ${backup.health.size} health entries and ${backup.savedFoods.size} saved foods or meals. Restoring replaces the current profile and all local records. Save a current backup first if you want to keep them.") },
            confirmButton = { TextButton(enabled = !saving, onClick = {
                model.restoreBackup(backup) { ok ->
                    preview = null
                    if (ok) onRestored() else message = "Restore failed; your existing records were not changed."
                }
            }) { Text("Replace and restore") } },
            dismissButton = { TextButton(enabled = !saving, onClick = { preview = null }) { Text("Cancel") } })
    }
}
