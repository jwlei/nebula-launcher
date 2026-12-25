package com.supernova.launcher.ui

import com.supernova.launcher.data.LauncherPrefs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

// What moves on the home screen as an app opens: how far, by its place.
class HomeMotionTest {

    @Test
    fun `the icons next to the tapped one move 34 dp, those farther off less`() {
        assertEquals(34f, NeighboursPart.pushDp(60f), 0f)
        assertEquals(34f, NeighboursPart.pushDp(100f), 0f)
        assertEquals(17f, NeighboursPart.pushDp(200f), 0.001f)
        assertTrue(NeighboursPart.pushDp(700f) < 5f)
    }

    @Test
    fun `they fade to 30 percent as they move`() {
        assertEquals(1f, NeighboursPart.fade(0f), 0f)
        assertEquals(0.65f, NeighboursPart.fade(0.5f), 0.001f)
        assertEquals(0.3f, NeighboursPart.fade(1f), 0.001f)
    }

    @Test
    fun `only Neighbours part moves them`() {
        val moving = LaunchAnimation.entries.filter { NeighboursPart.isOn(LauncherPrefs(launchAnimation = it)) }

        assertEquals(listOf(LaunchAnimation.NEIGHBOURS_PART), moving)
    }
}
