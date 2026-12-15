package com.supernova.launcher.ui

import com.supernova.launcher.data.IconGesture
import org.junit.Assert.assertEquals
import org.junit.Test

class IconSwipeNudgeTest {
    private fun nudge(gesture: IconGesture) = IconSwipeNudge.offsetPx(density = 2.625f, gesture = gesture)

    @Test
    fun swipeUpNudgesTheIconUp() {
        assertEquals(0f to -21f, nudge(IconGesture.UP))
    }

    @Test
    fun swipeDownNudgesTheIconDown() {
        assertEquals(0f to 21f, nudge(IconGesture.DOWN))
    }

    @Test
    fun aSidewaysSwipeNudgesTheIconTheWayTheFingerWent() {
        assertEquals(-21f to 0f, nudge(IconGesture.LEFT))
        assertEquals(21f to 0f, nudge(IconGesture.RIGHT))
    }

    @Test
    fun aDoubleTapDoesNotMoveTheIcon() {
        assertEquals(0f to 0f, nudge(IconGesture.DOUBLE_TAP))
    }
}
