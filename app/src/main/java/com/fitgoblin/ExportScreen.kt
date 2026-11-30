package com.fitgoblin

import android.app.DatePickerDialog
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

@Composable
internal fun ExportScreen(records: Records, onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val today = LocalDate.now()
    var startDay by rememberSaveable { mutableLongStateOf(today.minusDays(29).toEpochDay()) }
    var endDay by rememberSaveable { mutableLongStateOf(today.toEpochDay()) }
    var selectedNames by rememberSaveable {
        mutableStateOf(ExportCategory.entries.filter { it != ExportCategory.Profile &&
            (it != ExportCategory.Weight || records.profile?.trackWeight == true) }.joinToString(",") { it.name })
    }
    val selected = selectedNames.split(',').mapNotNull { name -> ExportCategory.entries.firstOrNull { it.name == name } }.toSet()
    var savedUri by rememberSaveable { mutableStateOf<String?>(null) }
    var message by rememberSaveable { mutableStateOf<String?>(null) }
    var writing by remember { mutableStateOf(false) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        if (uri != null) {
            val snapshot = records
            val first = LocalDate.ofEpochDay(startDay)
            val last = LocalDate.ofEpochDay(endDay)
            val categories = selected
            writing = true
            scope.launch {
                val ok = withContext(Dispatchers.IO) {
                    runCatching {
                        val output = context.contentResolver.openOutputStream(uri, "wt") ?: error("Cannot open file")
                        output.bufferedWriter(Charsets.UTF_8).use { it.write(exportHealthCsv(snapshot, first, last, categories)) }
                    }.isSuccess
                }
                writing = false
                if (ok) {
                    savedUri = uri.toString()
                    message = "Export saved. You can now share or attach it."
                } else {
                    savedUri = null
                    message = "Couldn’t save the export. Please try again."
                }
            }
        }
    }
    fun pickDate(day: Long, onPick: (Long) -> Unit) {
        val date = LocalDate.ofEpochDay(day)
        DatePickerDialog(context, { _, year, month, dayOfMonth ->
            onPick(LocalDate.of(year, month + 1, dayOfMonth).toEpochDay())
        }, date.year, date.monthValue - 1, date.dayOfMonth).show()
    }
    val dates = DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)
    Screen {
        TextButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, null); Spacer(Modifier.width(6.dp)); Text("Profile") }
        Heading(Icons.Rounded.FileDownload, "Export health data", large = true)
        Caption("Save a CSV file to your phone, then attach it to the AI or app you choose. Your data is only shared when you choose to share it.")
        Panel(Modifier.fillMaxWidth()) {
            Text("Date range", style = MaterialTheme.typography.titleMedium)
            Caption("Both dates are included. Profile details, if selected, are your current settings.")
            OutlinedButton(onClick = { pickDate(startDay) { startDay = it; savedUri = null; message = null } }, modifier = Modifier.fillMaxWidth()) {
                Text("From: ${LocalDate.ofEpochDay(startDay).format(dates)}")
            }
            OutlinedButton(onClick = { pickDate(endDay) { endDay = it; savedUri = null; message = null } }, modifier = Modifier.fillMaxWidth()) {
                Text("To: ${LocalDate.ofEpochDay(endDay).format(dates)}")
            }
            if (startDay > endDay) Text("The start date must be on or before the end date.", color = MaterialTheme.colorScheme.error)
        }
        Panel(Modifier.fillMaxWidth()) {
            Text("Choose what to export", style = MaterialTheme.typography.titleMedium)
            Caption("Profile details include height, age, calculation settings and targets, when available. They do not include your name.")
            ExportCategory.entries.forEach { category ->
                val checked = category in selected
                val change: () -> Unit = {
                    val next = if (checked) selected - category else selected + category
                    selectedNames = ExportCategory.entries.filter { it in next }.joinToString(",") { it.name }
                    savedUri = null
                    message = null
                }
                Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable(onClick = change), verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = checked, onCheckedChange = { change() })
                    Text(category.label)
                }
            }
            if (selected.isEmpty()) Caption("Select at least one type of data.")
            Button(enabled = !writing && startDay <= endDay && selected.isNotEmpty(), modifier = Modifier.fillMaxWidth(), onClick = {
                savedUri = null
                message = null
                runCatching { launcher.launch("FitGoblin-${LocalDate.ofEpochDay(startDay)}-to-${LocalDate.ofEpochDay(endDay)}.csv") }
                    .onFailure { message = "Couldn’t open the file picker. Please try again." }
            }) { Text(if (writing) "Saving…" else "Save CSV") }
            message?.let { Caption(it, if (savedUri != null) Green else MaterialTheme.colorScheme.error) }
            savedUri?.let { saved ->
                OutlinedButton(onClick = {
                    runCatching {
                        val share = Intent(Intent.ACTION_SEND).setType("text/csv")
                            .putExtra(Intent.EXTRA_STREAM, Uri.parse(saved))
                            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        context.startActivity(Intent.createChooser(share, "Share health export"))
                    }.onFailure { message = "Couldn’t open sharing. You can attach the saved file from your file manager." }
                }, modifier = Modifier.fillMaxWidth()) { Text("Share saved CSV") }
            }
        }
    }
}
