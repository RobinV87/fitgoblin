package com.fitgoblin

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.URI

class PrivateUpdatesTest {
    @Test fun onlyRecognizesVersionedSignedBuilds() {
        assertEquals(12L, signedArtifactVersion("FitGoblin-update-12"))
        for (name in listOf("FitGoblin-debug", "FitGoblin-update", "FitGoblin-update-0",
            "FitGoblin-update-0001", "FitGoblin-update-2100000001", "FitGoblin-update-12.zip")) {
            assertNull(name, signedArtifactVersion(name))
        }
    }

    @Test fun onlyAllowsTlsArtifactHostsWithoutCredentialsOrAlternatePorts() {
        assertTrue(allowedArtifactRedirect(URI("https://productionresultssa31.blob.core.windows.net/actions-results/a.zip")))
        assertTrue(allowedArtifactRedirect(URI("https://example.actions.githubusercontent.com/download/a.zip")))
        for (url in listOf(
            "http://example.blob.core.windows.net/a",
            "https://example.blob.core.windows.net.evil.example/a",
            "https://user@example.blob.core.windows.net/a",
            "https://example.blob.core.windows.net:888/a",
            "https://api.github.com/a",
        )) {
            assertFalse(url, allowedArtifactRedirect(URI(url)))
        }
    }
}
