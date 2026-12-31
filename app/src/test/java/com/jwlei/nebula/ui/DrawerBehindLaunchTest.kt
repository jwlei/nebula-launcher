package com.jwlei.nebula.ui

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

// What a Home press does to the open drawer.
class DrawerBehindLaunchTest {

    private val drawer = DrawerBehindLaunch(settleMs = 300)

    private fun homeKeeps(
        homeCloses: Boolean, underFolder: Boolean = false, fromAnotherApp: Boolean = true, now: Long = 5_000
    ) = drawer.staysOpen(homeCloses, underFolder, fromAnotherApp, now)

    @Test
    fun `with the switch on Home from the app closes the drawer`() {
        drawer.launched(closes = false)

        assertTrue(drawer.isKept)
        assertFalse(homeKeeps(homeCloses = true))
    }

    @Test
    fun `with it off Home comes back to the drawer, and the next Home closes it`() {
        drawer.launched(closes = false)
        assertTrue(homeKeeps(homeCloses = false))

        drawer.resumed(now = 5_000)
        assertFalse(drawer.isKept)
        assertFalse(homeKeeps(homeCloses = false, fromAnotherApp = false, now = 6_000))
    }

    @Test
    fun `the further home intents of a swipe from the recents leave it open`() {
        drawer.launched(closes = false)
        drawer.resumed(now = 5_000)
        assertTrue(homeKeeps(homeCloses = false, fromAnotherApp = false, now = 5_050))

        drawer.resumed(now = 5_060)
        assertFalse(homeKeeps(homeCloses = false, fromAnotherApp = false, now = 5_350))
    }

    @Test
    fun `with Close after launching on the switch changes nothing`() {
        // One left open by an earlier launch, before the setting was turned on.
        drawer.launched(closes = false)
        drawer.launched(closes = true)

        assertFalse(drawer.isKept)
        assertFalse(homeKeeps(homeCloses = true))
        assertFalse(homeKeeps(homeCloses = false))
    }

    @Test
    fun `a folder kept open in it keeps it either way`() {
        drawer.launched(closes = true)

        assertTrue(homeKeeps(homeCloses = true, underFolder = true))
        assertTrue(homeKeeps(homeCloses = false, underFolder = true))
    }

    @Test
    fun `an app reached another way has Home close it`() {
        assertFalse(homeKeeps(homeCloses = false))

        // Opened from it, come back to, and left by the recents.
        drawer.launched(closes = false)
        drawer.resumed(now = 5_000)
        assertFalse(homeKeeps(homeCloses = false, fromAnotherApp = true, now = 9_000))
    }
}
