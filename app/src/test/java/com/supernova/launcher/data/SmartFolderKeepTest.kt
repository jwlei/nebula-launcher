package com.supernova.launcher.data

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

// The least number of apps makes a smart folder; it doesn't take one away.
class SmartFolderKeepTest {

    @Test
    fun onlyANewFolderNeedsTheLeastNumberOfApps() {
        fun keeps(apps: Int, exists: Boolean) = SmartFolderKeep.keeps(apps, exists, minApps = MIN)
        assertFalse("new, one app short", keeps(MIN - 1, exists = false))
        assertTrue("new, with enough", keeps(MIN, exists = false))
        assertTrue("there, one app short", keeps(MIN - 1, exists = true))
        assertTrue("there, one app left", keeps(1, exists = true))
        assertFalse("there, none left", keeps(0, exists = true))
    }

    private companion object {
        // LauncherViewModel's SMART_FOLDER_MIN_APPS.
        const val MIN = 3
    }
}
