package com.supernova.launcher.data

import org.junit.Assert.assertEquals
import org.junit.Test

class AppScanGuardTest {

    private val keys = listOf("0/com.a/com.a.Main", "10/com.a/com.a.Other", "0/com.ab/com.ab.Main")
    private val none = emptyList<String>()

    // Only the updated app's keys, whichever profile and activity.
    @Test
    fun onlyTheUpdatedAppsKeysAreStale() {
        assertEquals(keys.take(2), AppScanGuard.stale(keys, setOf("com.a")))
        assertEquals(none, AppScanGuard.stale(keys, emptySet()))
    }

    // Settings open over the home screen: both scan, one ends first.
    @Test
    fun aScanThatEndsLeavesTheOtherRecording() {
        val guard = AppScanGuard()
        val home = guard.begin<Int>()
        val settings = guard.begin<Int>()

        assertEquals(none, guard.finish(home, keys))
        guard.updated(listOf("com.a"))

        assertEquals(keys.take(2), guard.finish(settings, keys))
    }

    // What was updated before a scan began it reads as it now is.
    @Test
    fun aScanThatBeginsKeepsWhatTheOtherRecorded() {
        val guard = AppScanGuard()
        val home = guard.begin<Int>()
        guard.updated(listOf("com.a"))
        val settings = guard.begin<Int>()

        assertEquals(none, guard.finish(settings, keys))
        assertEquals(keys.take(2), guard.finish(home, keys))
    }

    @Test
    fun anUpdateWhileBothScanIsBoths() {
        val guard = AppScanGuard()
        val scans = List(2) { guard.begin<Int>() }

        guard.updated(listOf("com.ab"))

        scans.forEach { assertEquals(keys.drop(2), guard.finish(it, keys)) }
    }
}
