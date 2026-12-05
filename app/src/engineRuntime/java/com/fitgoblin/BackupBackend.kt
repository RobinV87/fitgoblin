package com.fitgoblin

import android.content.Context
import android.net.Uri
import com.goblinengine.BackupExporter
import com.goblinengine.BackupLimits
import com.goblinengine.BackupSource
import com.goblinengine.BackupValidation
import com.goblinengine.BackupValidator
import com.goblinengine.Storage
import com.goblinengine.android.DocumentStorage
import java.io.File
import java.nio.file.Files
import java.util.zip.ZipFile

private const val APP_ID = "com.fitgoblin"
private const val PAYLOAD = "data/records.json"
private const val MAX_ARCHIVE = 18 * 1024 * 1024
private val limits = BackupLimits(maxEntries = 1, maxFileBytes = MAX_BACKUP_BYTES.toLong(), maxTotalBytes = MAX_BACKUP_BYTES.toLong())
internal fun backupMimeType() = "application/zip"
internal fun backupExtension() = "zip"

internal fun writeBackupDocument(context: Context, uri: Uri, contents: String) {
    val work = Files.createTempDirectory(context.cacheDir.toPath(), "fit-export-").toFile()
    try {
        val archive = File(work, "backup.zip")
        encodeFitArchive(contents, work, archive)
        DocumentStorage(context).exportNew(archive, uri, MAX_ARCHIVE.toLong())
    } finally { work.deleteRecursively() }
}

internal fun encodeFitArchive(contents: String, work: File, archive: File) {
    decodeBackup(contents)
    val payload = File(work, "records.json").apply { writeText(contents, Charsets.UTF_8) }
    BackupExporter.export(APP_ID, 1, listOf(BackupSource(PAYLOAD, payload.toPath())), archive.toPath(), limits)
}

internal fun readBackupDocument(context: Context, uri: Uri): String {
    val bytes = context.contentResolver.openInputStream(uri)?.use { Storage.readBounded(it, MAX_ARCHIVE) }
        ?: error("Cannot open file")
    return decodeFitArchive(bytes, context.cacheDir)
}

internal fun decodeFitArchive(bytes: ByteArray, staging: File): String {
    require(bytes.size <= MAX_ARCHIVE)
    if (bytes.size < 2 || bytes[0] != 0x50.toByte() || bytes[1] != 0x4b.toByte()) {
        require(bytes.size <= MAX_BACKUP_BYTES)
        return decodeBackupUtf8(bytes)
    }
    val work = Files.createTempDirectory(staging.toPath(), "fit-import-").toFile()
    try {
        val archive = File(work, "incoming.zip").apply { writeBytes(bytes) }
        val validation = BackupValidator.validate(archive.toPath(), APP_ID, 1..1, limits)
        require(validation is BackupValidation.Valid) { "Invalid FitGoblin archive" }
        require(validation.manifest.entries.map { it.path } == listOf(PAYLOAD))
        return ZipFile(archive).use { zip ->
            zip.getInputStream(zip.getEntry(PAYLOAD)).use { decodeBackupUtf8(Storage.readBounded(it, MAX_BACKUP_BYTES)) }
        }
    } finally { work.deleteRecursively() }
}
