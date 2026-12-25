package com.supernova.launcher.ui.settings.preview

import com.supernova.launcher.ui.AnimationSpeed
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

// The drawer's, the folder's and Returning home's previews play at the speed
// the launcher does on this phone, and at normal speed on the pill.
class PreviewSpeedTest {

    private fun speed(set: AnimationSpeed, system: Float, normal: Boolean = false) =
        PreviewSpeed(set.factor, system).also { it.normal = normal }

    // What an animator given this length comes to once the system has had its part.
    private fun played(speed: PreviewSpeed, system: Float) = speed.forAnimators * system

    @Test
    fun noPillAtNormalSpeed() {
        assertFalse(speed(AnimationSpeed.RELAXED, 1f).offersNormal)
        // Fast on a phone at half speed is normal again.
        assertFalse(speed(AnimationSpeed.FAST, 2f).offersNormal)
    }

    @Test
    fun aPillForEitherSpeedAndForBoth() {
        assertTrue(speed(AnimationSpeed.FAST, 1f).offersNormal)
        assertTrue(speed(AnimationSpeed.RELAXED, 0.5f).offersNormal)
        assertTrue(speed(AnimationSpeed.FAST, 0.5f).offersNormal)
        assertTrue(speed(AnimationSpeed.RELAXED, 0f).offersNormal)
    }

    @Test
    fun aPreviewOnTheWallsClockTakesBothSpeedsOnce() {
        assertEquals(1f, speed(AnimationSpeed.RELAXED, 1f).shown)
        assertEquals(0.5f, speed(AnimationSpeed.FAST, 1f).shown)
        assertEquals(0.5f, speed(AnimationSpeed.RELAXED, 0.5f).shown)
        assertEquals(0.25f, speed(AnimationSpeed.FAST, 0.5f).shown)
        assertEquals(0f, speed(AnimationSpeed.FAST, 0f).shown)
    }

    @Test
    fun aPreviewOfRealAnimatorsLeavesTheSystemsScaleToThem() {
        assertEquals(1f, played(speed(AnimationSpeed.RELAXED, 1f), 1f))
        assertEquals(0.5f, played(speed(AnimationSpeed.FAST, 1f), 1f))
        assertEquals(0.5f, played(speed(AnimationSpeed.RELAXED, 0.5f), 0.5f))
        assertEquals(0.25f, played(speed(AnimationSpeed.FAST, 0.5f), 0.5f))
    }

    @Test
    fun normalSpeedIsNormalWhateverThePhoneIsSetTo() {
        for (set in AnimationSpeed.entries) {
            for (system in listOf(0.5f, 1f, 2f, 10f)) {
                val normal = speed(set, system, normal = true)
                assertEquals(1f, normal.shown)
                assertEquals(1f, played(normal, system), 0.0001f)
            }
        }
        // No animator plays with the system's off, but the length is a real one.
        assertEquals(1f, speed(AnimationSpeed.FAST, 0f, normal = true).forAnimators)
    }
}
