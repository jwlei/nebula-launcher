package com.supernova.launcher.ui.backdrop

import com.supernova.launcher.data.Pref
import com.supernova.launcher.ui.settings.BackdropSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

// How a blur strength is drawn from the few blurred pictures kept: each
// percent of the slider must look different from the last, from pictures
// that are already there.
class BlurLadderTest {

    private val densities = listOf(1.5f, 2.625f, 2.75f, 3f, 3.5f, 4f)

    // How far a mix blurs, in the picture's pixels.
    private fun reach(mix: BlurLadder.Mix): Float {
        val under = mix.under?.reach ?: 0
        return under + mix.share * ((mix.over?.reach ?: under) - under)
    }

    private fun percents(density: Float) =
        (0..BackdropSettings.FULL_PERCENT).map { BlurLadder.mix(BackdropSettings.strength(it), density) }

    @Test
    fun `every percent blurs more than the one before it, evenly`() {
        densities.forEach { density ->
            val steps = percents(density).map(::reach).zipWithNext { a, b -> b - a }
            val even = reach(percents(density).last()) / steps.size
            assertTrue("density $density: $steps", steps.all { it > even / 2 && it < even * 2 })
        }
    }

    @Test
    fun `off is the picture as taken`() {
        val off = BlurLadder.mix(0, 3f)
        assertNull(off.under)
        assertNull(off.over)
        assertTrue(BlurLadder.of(0, 3f).isEmpty())
    }

    @Test
    fun `what a slider can ask for is made ahead, and is a handful`() {
        densities.forEach { density ->
            val ahead = BlurLadder.all(density)
            val asked = (0..Pref.BG_BLUR_MAX).flatMap { BlurLadder.of(it, density) }.toSet()
            assertEquals(asked, ahead.toSet())
            assertTrue("density $density: ${ahead.size}", ahead.size <= 11)
        }
    }

    @Test
    fun `a light blur keeps the picture's size and a wide one shrinks it first`() {
        val rungs = BlurLadder.all(4f)
        assertEquals(1, rungs.first().shrink)
        assertEquals(4, rungs.last().shrink)
        // Nor shrunk so far that a stretched pixel shows as a block.
        assertTrue(rungs.filter { it.shrink > 1 }.all { it.radius >= 3 })
    }

    @Test
    fun `a value saved past the maximum blurs as the maximum`() {
        assertEquals(BlurLadder.mix(Pref.BG_BLUR_MAX, 3f), BlurLadder.mix(1000, 3f))
    }

    @Test
    fun `the slider's percents run from off to the widest blur and read back as set`() {
        val percents = 0..BackdropSettings.FULL_PERCENT
        assertEquals(percents.toList(), percents.map { BackdropSettings.percent(BackdropSettings.strength(it)) })
        assertEquals(0, BackdropSettings.strength(0))
        assertEquals(Pref.BG_BLUR_MAX, BackdropSettings.strength(BackdropSettings.FULL_PERCENT))
    }
}
