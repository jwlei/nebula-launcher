package com.supernova.launcher.data

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

// The least number of apps makes a smart folder; it doesn't take one away.
class SmartFolderKeepTest {

    @Test
    fun aNewFolderNeedsTheLeastNumberOfApps() {
        assertFalse(SmartFolderKeep.keeps(apps = MIN - 1, exists = false, minApps = MIN))
        assertTrue(SmartFolderKeep.keeps(apps = MIN, exists = false, minApps = MIN))
    }

    @Test
    fun aFolderThatLostAnAppStays() {
        assertTrue(SmartFolderKeep.keeps(apps = MIN - 1, exists = true, minApps = MIN))
        assertTrue(SmartFolderKeep.keeps(apps = 1, exists = true, minApps = MIN))
    }

    @Test
    fun aFolderWithNoAppsLeftGoes() {
        assertFalse(SmartFolderKeep.keeps(apps = 0, exists = true, minApps = MIN))
    }

    private companion object {
        // LauncherViewModel's SMART_FOLDER_MIN_APPS.
        const val MIN = 3
    }
}
