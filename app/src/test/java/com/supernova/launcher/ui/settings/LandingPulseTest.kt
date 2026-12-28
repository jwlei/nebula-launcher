package com.supernova.launcher.ui.settings

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class LandingPulseTest {

    @Test
    fun itStartsAndEndsWithNothing() {
        assertEquals(0f, LandingPulse.strength(0f), 0.001f)
        assertEquals(0f, LandingPulse.strength(1f), 0.001f)
    }

    @Test
    fun itPeaksOnceAPulse() {
        val steps = (0..300).map { LandingPulse.strength(it / 300f) }
        val peaks = (1 until 300).count { steps[it] > steps[it - 1] && steps[it] >= steps[it + 1] }
        assertEquals(LandingPulse.TIMES, peaks)
        assertEquals(1f, steps.max(), 0.001f)
    }

    // Under three a second, the most that is safe to flash.
    @Test
    fun itIsSlow() = assertTrue(LandingPulse.TOTAL_MS / LandingPulse.TIMES >= 500)
}
