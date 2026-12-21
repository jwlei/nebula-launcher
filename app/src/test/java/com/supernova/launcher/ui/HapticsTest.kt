package com.supernova.launcher.ui

import android.view.HapticFeedbackConstants
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

// Nebula: one drop and one gesture vibration everywhere (Haptics).
class HapticsTest {

    private val q = 29
    private val r = 30

    @Test
    fun `a drop confirms or rejects from Android 11`() {
        assertEquals(HapticFeedbackConstants.CONFIRM, Haptics.dropConstant(landed = true, sdk = r))
        assertEquals(HapticFeedbackConstants.REJECT, Haptics.dropConstant(landed = false, sdk = r))
    }

    @Test
    fun `before Android 11 only a landing ticks`() {
        assertEquals(HapticFeedbackConstants.VIRTUAL_KEY, Haptics.dropConstant(landed = true, sdk = q))
        assertNull(Haptics.dropConstant(landed = false, sdk = q))
    }

    @Test
    fun `a gesture starts, or taps a key before Android 11`() {
        assertEquals(HapticFeedbackConstants.GESTURE_START, Haptics.gestureConstant(r))
        assertEquals(HapticFeedbackConstants.VIRTUAL_KEY, Haptics.gestureConstant(q))
    }
}
