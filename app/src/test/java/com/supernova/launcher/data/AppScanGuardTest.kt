package com.supernova.launcher.data

import org.junit.Assert.assertEquals
import org.junit.Test

class AppScanGuardTest {

    // Only the updated app's keys, whichever profile and activity.
    @Test
    fun onlyTheUpdatedAppsKeysAreStale() {
        val keys = listOf("0/com.a/com.a.Main", "10/com.a/com.a.Other", "0/com.ab/com.ab.Main")
        assertEquals(keys.take(2), AppScanGuard.stale(keys, setOf("com.a")))
        assertEquals(emptyList<String>(), AppScanGuard.stale(keys, emptySet()))
    }
}
