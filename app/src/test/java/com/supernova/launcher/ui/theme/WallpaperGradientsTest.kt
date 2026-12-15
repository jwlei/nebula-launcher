package com.supernova.launcher.ui.theme

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

// A wallpaper's gradients (WallpaperGradients): each pair of its colours,
// then its main colour dark to light, each with a dark and a light end.
class WallpaperGradientsTest {

    private val blue = 0xFF2244AA.toInt()
    private val orange = 0xFFCC7722.toInt()
    private val green = 0xFF33AA55.toInt()

    @Test
    fun threeColoursGiveThreePairsAndTheMainAlone() {
        assertEquals(4, WallpaperGradients.from(listOf(blue, orange, green)).size)
    }

    @Test
    fun oneColourStillGivesAGradient() {
        val only = WallpaperGradients.from(listOf(blue)).single()
        assertTrue(lightness(only[0]) < lightness(only[1]))
    }

    @Test
    fun aGreyStaysGrey() {
        val grey = WallpaperGradients.vivid(0xFF808080.toInt(), WallpaperGradients.LIGHT)
        val r = grey shr 16 and 0xFF
        val g = grey shr 8 and 0xFF
        val b = grey and 0xFF
        assertTrue(r == g && g == b)
    }

    // The mean of the channels: enough to tell the darker end.
    private fun lightness(color: Int): Int = ((color shr 16 and 0xFF) + (color shr 8 and 0xFF) + (color and 0xFF)) / 3
}
