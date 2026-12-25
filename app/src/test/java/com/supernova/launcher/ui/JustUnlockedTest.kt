package com.supernova.launcher.ui

import com.supernova.launcher.data.DrawerExtras
import com.supernova.launcher.data.LauncherPrefs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

// Only after unlocking: which returns to the home screen are an unlock.
class JustUnlockedTest {

    private var now = 10_000L
    private val unlocked = JustUnlocked { now }

    @Test
    fun `a return from an app is not one`() {
        assertFalse(unlocked.take())
    }

    @Test
    fun `an unlock onto the home screen is one, whichever word comes first`() {
        unlocked.screenOff()
        assertTrue(unlocked.take())

        unlocked.screenOff()
        unlocked.present()
        now += 200
        assertTrue(unlocked.take())
    }

    @Test
    fun `it counts once`() {
        unlocked.screenOff()
        unlocked.take()
        // The system's word, late: the user went on into an app and back.
        unlocked.present()
        assertFalse(unlocked.take())
    }

    @Test
    fun `an unlock into an app does not count as that app is left`() {
        unlocked.screenOff()
        unlocked.present()
        now += 5_000
        assertFalse(unlocked.take())
    }

    @Test
    fun `it plays on every return until the switch is on, then after an unlock alone`() {
        val every = DrawerExtras.with(LauncherPrefs()) { copy(returningHome = ReturningHome.ROWS_RISE) }
        val unlocks = DrawerExtras.with(every) { copy(returningOnlyUnlocked = true) }

        assertEquals(ReturningHome.ROWS_RISE, ReturningHome.played(every, justUnlocked = false))
        assertEquals(ReturningHome.NONE, ReturningHome.played(unlocks, justUnlocked = false))
        assertEquals(ReturningHome.ROWS_RISE, ReturningHome.played(unlocks, justUnlocked = true))
        assertEquals(ReturningHome.NONE, ReturningHome.played(LauncherPrefs(), justUnlocked = true))
    }
}
