package com.jwlei.nebula.ui

import com.jwlei.nebula.data.DrawerExtras
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.ScreenPrefs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
        val moving = LaunchAnimation.entries.filter {
            NeighboursPart.isOn(LauncherPrefs(screen = ScreenPrefs(launchAnimation = it)))
        }

        assertEquals(listOf(LaunchAnimation.NEIGHBOURS_PART), moving)
    }

    @Test
    fun `stepping back, the home screen goes to 92 percent and the shade to 45`() {
        assertEquals(listOf(1f, 0f), listOf(HomeStepsBack.scale(0f), HomeStepsBack.shade(0f)))
        assertEquals(0.92f, HomeStepsBack.scale(1f), 0.001f)
        assertEquals(0.45f, HomeStepsBack.shade(1f), 0.001f)
    }

    @Test
    fun `it steps back only once switched on, with any app animation`() {
        assertFalse(HomeStepsBack.isOn(LauncherPrefs()))
        for (animation in LaunchAnimation.entries) {
            val prefs = DrawerExtras.with(
                LauncherPrefs(screen = ScreenPrefs(launchAnimation = animation))
            ) { copy(homeStepsBack = true) }
            assertTrue(HomeStepsBack.isOn(prefs))
        }
    }
}
