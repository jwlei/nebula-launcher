package com.supernova.launcher.ui.theme

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

// A wallpaper's gradients (WallpaperGradients): each pair of its colours,
// its main colour dark to light, the others alone, and the main one to its
// opposite, each with a dark and a light end; and the way one runs.
class WallpaperGradientsTest {

    private val blue = 0xFF2244AA.toInt()
    private val orange = 0xFFCC7722.toInt()
    private val green = 0xFF33AA55.toInt()

    @Test
    fun threeColoursGiveSeven() {
        assertEquals(7, WallpaperGradients.from(listOf(blue, orange, green)).size)
    }

    // The first four are where they were before the last three came, so a
    // gradient picked then is still the one drawn.
    @Test
    fun theFirstOnesKeepTheirPlaces() {
        val pairs = WallpaperGradients.pairs(listOf(blue, orange, green))
        assertEquals(listOf(blue to orange, blue to green, orange to green, blue to blue), pairs.take(4))
    }

    @Test
    fun oneColourStillGivesGradients() {
        val gradients = WallpaperGradients.from(listOf(blue))
        assertEquals(2, gradients.size)
        assertTrue(lightness(gradients[0][0]) < lightness(gradients[0][1]))
    }

    @Test
    fun aTurnedColourIsOppositeOnTheWheel() {
        val red = 0xFFFF0000.toInt()
        assertEquals(0xFF00FFFF.toInt(), WallpaperGradients.turned(red, 180f))
    }

    @Test
    fun aGreyStaysGrey() {
        val grey = WallpaperGradients.vivid(0xFF808080.toInt(), 0.7f)
        val r = grey shr 16 and 0xFF
        val g = grey shr 8 and 0xFF
        val b = grey and 0xFF
        assertTrue(r == g && g == b)
    }

    @Test
    fun aBrighterPickHasLighterEnds() {
        val pairs = WallpaperGradients.pairs(listOf(blue, orange))
        val dim = WallpaperGradients.ends(pairs, GradientPick(0, light = 30))
        val bright = WallpaperGradients.ends(pairs, GradientPick(0, light = 70))
        assertTrue(lightness(dim[0]) < lightness(bright[0]))
        assertTrue(lightness(dim[1]) < lightness(bright[1]))
    }

    @Test
    fun aFlippedPickRunsTheOtherWay() {
        assertEquals(45, GradientPick(0).direction)
        assertEquals(225, GradientPick(0, flip = true).direction)
        assertEquals(90, GradientPick(0, flip = true).toward(90).direction)
    }

    @Test
    fun theDefaultLineRunsFromTheLowerLeftToTheUpperRight() {
        assertEquals(GradientDirection.Line(0f, 50f, 100f, 0f), GradientDirection.line(45, 100f, 50f))
        assertEquals(GradientDirection.Line(50f, 0f, 50f, 50f), GradientDirection.line(270, 100f, 50f))
    }

    @Test
    fun aPlacePastTheEndIsTheFirst() {
        val pairs = WallpaperGradients.pairs(listOf(blue))
        val past = WallpaperGradients.ends(pairs, GradientPick(5))
        assertTrue(past.contentEquals(WallpaperGradients.ends(pairs, GradientPick(0))))
    }

    // The mean of the channels: enough to tell the darker end.
    private fun lightness(color: Int): Int = ((color shr 16 and 0xFF) + (color shr 8 and 0xFF) + (color and 0xFF)) / 3

    // Nebula: brightness leaves the gradient as it is at 50, and takes both
    // ends toward white over it and toward black under it, never all the
    // way: the two ends stay apart.
    @Test
    fun brightnessGoesTowardWhiteAndBlackFromTheGradientsOwn() {
        assertEquals(0.4f, WallpaperGradients.lit(0.4f, 50))
        assertTrue(WallpaperGradients.lit(0.4f, 100) > 0.85f)
        assertTrue(WallpaperGradients.lit(0.4f, 0) < 0.1f)
        val pairs = WallpaperGradients.pairs(listOf(0xFF028497.toInt()))
        for (light in listOf(0, 100)) {
            val ends = WallpaperGradients.ends(pairs, GradientPick(0, light = light))
            assertTrue(lightness(ends[0]) < lightness(ends[1]), "$light")
        }
    }
}
