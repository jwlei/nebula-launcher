package com.supernova.launcher.ui.settings.preview

import com.supernova.launcher.ui.AnimationSpeed
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

// The App animation preview plays the launcher's own part of an open at the
// Animation speed set, as the launcher does, and at normal speed on the pill.
class LaunchPreviewTimeTest {

    @Test
    fun fastPlaysTheTimelineInHalfTheTime() {
        val fast = AnimationSpeed.FAST.factor
        assertEquals(200f, LaunchPreviewTime.atNormal(100, fast))
        assertEquals(140L, LaunchPreviewTime.scaled(280f, fast))
    }

    @Test
    fun normalSpeedIsTheTimelineItself() {
        assertEquals(100f, LaunchPreviewTime.atNormal(100, LaunchPreviewTime.NORMAL))
        assertEquals(280L, LaunchPreviewTime.scaled(280f, LaunchPreviewTime.NORMAL))
    }

    @Test
    fun noLengthIsDoneAtOnce() {
        assertEquals(1f, LaunchPreviewTime.fraction(0, 0))
        assertTrue(LaunchPreviewTime.atNormal(0, 0f) > 10_000f)
    }

    @Test
    fun aFractionStaysInItsRange() {
        assertEquals(0f, LaunchPreviewTime.fraction(-5, 100))
        assertEquals(0.5f, LaunchPreviewTime.fraction(50, 100))
        assertEquals(1f, LaunchPreviewTime.fraction(500, 100))
    }

    @Test
    fun thePillIsOfferedOnlyWhenTheSpeedIsNotNormal() {
        assertTrue(LaunchPreviewTime.offersNormal(AnimationSpeed.FAST.factor))
        assertFalse(LaunchPreviewTime.offersNormal(AnimationSpeed.RELAXED.factor))
    }
}
