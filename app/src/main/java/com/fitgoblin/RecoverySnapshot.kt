package com.fitgoblin

import android.util.AtomicFile
import java.io.File

internal class RecoverySnapshot(directory: File) {
    private val file = AtomicFile(File(directory, "pre-restore.json"))
    fun exists(): Boolean = try {
        file.openRead().use { true }
    } catch (_: java.io.FileNotFoundException) {
        false
    }
    fun save(records: Records) {
        val bytes = encodeBackup(records).toByteArray(Charsets.UTF_8)
        decodeBackup(decodeBackupUtf8(bytes))
        val output = file.startWrite()
        try {
            output.write(bytes)
            output.fd.sync()
            file.finishWrite(output)
        } catch (failure: Throwable) {
            file.failWrite(output)
            throw failure
        }
        check(read() == records) { "Recovery snapshot verification failed" }
    }
    fun read(): Records = file.openRead().use { input ->
        val output = java.io.ByteArrayOutputStream()
        val buffer = ByteArray(8192)
        while (true) {
            val n = input.read(buffer)
            if (n < 0) break
            require(output.size() + n <= MAX_BACKUP_BYTES)
            output.write(buffer, 0, n)
        }
        val bytes = output.toByteArray()
        require(bytes.size <= MAX_BACKUP_BYTES)
        decodeBackup(decodeBackupUtf8(bytes))
    }
}
