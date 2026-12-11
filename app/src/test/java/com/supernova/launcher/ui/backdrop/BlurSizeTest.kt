package com.supernova.launcher.ui.backdrop

import com.supernova.launcher.data.Pref
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

// The blur a strength comes to, which Backdrop caches by: the whole range
// must come down to a few dozen pictures, or a slider's sweep blurs on every
// step again.
class BlurSizeTest {

    private val density = 2.75f

    @Test
    fun `the whole range shares a few dozen blurs`() {
        val sizes = (1..Pref.BG_BLUR_MAX).map { BackdropStore.size(it, density) }.toSet()
        assertTrue("distinct blurs: ${sizes.size}", sizes.size <= 60)
    }

    @Test
    fun `a stronger blur never reaches less far`() {
        val reaches = (1..Pref.BG_BLUR_MAX).map { BackdropStore.size(it, density).reach }
        assertTrue(reaches.zipWithNext().all { (a, b) -> b >= a - BackdropStore.blurScale(Float.MAX_VALUE) })
    }

    @Test
    fun `a value saved past the maximum blurs as the maximum`() {
        assertEquals(BackdropStore.size(Pref.BG_BLUR_MAX, density), BackdropStore.size(1000, density))
    }

    @Test
    fun `the maximum is 60dp`() {
        assertEquals(600, Pref.BG_BLUR_MAX)
    }
}
