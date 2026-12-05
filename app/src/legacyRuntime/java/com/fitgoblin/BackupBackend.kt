package com.fitgoblin

import android.content.Context
import android.net.Uri
import java.io.ByteArrayOutputStream

internal fun backupMimeType() = "application/json"
internal fun backupExtension() = "json"
internal fun writeBackupDocument(context: Context, uri: Uri, contents: String) {
    val output = context.contentResolver.openOutputStream(uri, "wt") ?: error("Cannot open file")
    output.bufferedWriter(Charsets.UTF_8).use { it.write(contents) }
}
internal fun readBackupDocument(context: Context, uri: Uri): String {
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
        decodeBackupUtf8(result.toByteArray())
    }
}
