package com.fitgoblin

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class EngineBackupTest {
    @get:Rule val temp = TemporaryFolder()
    private val records = Records(UserProfile(name = "Test"), emptyList(), emptyList(), emptyList(), emptyList())
    @Test fun archiveAndLegacyRoundTrip() {
        val work = temp.newFolder()
        val archive = File(work, "backup.zip")
        val json = encodeBackup(records)
        encodeFitArchive(json, work, archive)
        assertEquals(records, decodeBackup(decodeFitArchive(archive.readBytes(), work)))
        assertEquals(records, decodeBackup(decodeFitArchive(json.toByteArray(), work)))
    }
    @Test fun malformedZipRejected() {
        assertTrue(runCatching { decodeFitArchive(byteArrayOf(0x50, 0x4b, 0, 0), temp.newFolder()) }.isFailure)
    }
}
