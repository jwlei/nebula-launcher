package com.supernova.launcher.ui.backdrop

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LiveColorsTest {

    private val sky = "com.sky/.SkyWallpaper"
    private val fish = "com.fish/.FishWallpaper"

    @Test
    fun `a live wallpaper that goes on to other colours plays on`() {
        val colors = LiveColors(worn = sky)
        assertTrue(colors.playsOn(colored = true, live = sky))
        assertTrue(colors.playsOn(colored = true, live = sky))
    }

    @Test
    fun `another wallpaper is worn at once, and only then plays on`() {
        val colors = LiveColors(worn = sky)
        assertFalse(colors.playsOn(colored = true, live = fish))
        assertTrue(colors.playsOn(colored = true, live = fish))
        assertFalse(colors.playsOn(colored = true, live = null))
        assertFalse(colors.playsOn(colored = true, live = sky))
    }

    @Test
    fun `a still picture never plays`() {
        val colors = LiveColors()
        assertFalse(colors.playsOn(colored = true, live = null))
        assertFalse(colors.playsOn(colored = true, live = null))
    }

    @Test
    fun `one that first reports no colours has its first ones worn at once`() {
        val colors = LiveColors()
        assertFalse(colors.playsOn(colored = false, live = sky))
        assertFalse(colors.playsOn(colored = true, live = sky))
        assertTrue(colors.playsOn(colored = true, live = sky))
    }
}
