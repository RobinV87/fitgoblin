package com.fitgoblin

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import java.nio.file.Files

@RunWith(AndroidJUnit4::class)
class RecoverySnapshotTest {
    @Test fun roundTripAndReplace() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val directory = Files.createTempDirectory(context.cacheDir.toPath(), "recovery-test").toFile()
        try {
            val store = RecoverySnapshot(directory)
            val first = Records(UserProfile(name = "First"), emptyList(), emptyList(), emptyList(), emptyList())
            val second = first.copy(profile = UserProfile(name = "Second"))
            assertFalse(store.exists())
            store.save(first)
            assertTrue(store.exists())
            assertEquals(first, store.read())
            assertTrue(runCatching { store.save(first.copy(profile = null)) }.isFailure)
            assertEquals(first, store.read())
            store.save(second)
            assertEquals(second, store.read())
        } finally { directory.deleteRecursively() }
    }
}
