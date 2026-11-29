package com.fitgoblin

import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class AppUpdateTest {
    private val installed = BuildIdentity("com.fitgoblin", 3, setOf("original"))

    @Test fun acceptsNewerBuildSignedWithInstalledKey() {
        assertNull(updateProblem(installed, installed.copy(version = 4)))
    }

    @Test fun rejectsSameVersionAndDowngrades() {
        assertNotNull(updateProblem(installed, installed))
        assertNotNull(updateProblem(installed, installed.copy(version = 2)))
    }

    @Test fun rejectsOtherPackagesAndDifferentOrMissingSigners() {
        val update = installed.copy(version = 4)
        assertNotNull(updateProblem(installed, update.copy(packageName = "other.app")))
        assertNotNull(updateProblem(installed, update.copy(signers = setOf("different"))))
        assertNotNull(updateProblem(installed, update.copy(signers = emptySet())))
    }
}
