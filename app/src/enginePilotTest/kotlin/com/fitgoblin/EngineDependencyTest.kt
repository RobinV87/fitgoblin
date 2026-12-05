package com.fitgoblin

import com.goblinengine.Storage
import com.goblinengine.android.DatabaseOptions
import org.junit.Assert.assertEquals
import org.junit.Test

class EngineDependencyTest {
    @Test fun resolvesAndroidAndCore() {
        assertEquals("fitgoblin.db", DatabaseOptions("fitgoblin.db", 6).name)
        assertEquals("e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855", Storage.sha256(byteArrayOf()))
    }
}
