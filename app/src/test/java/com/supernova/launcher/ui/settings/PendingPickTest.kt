package com.supernova.launcher.ui.settings

import com.supernova.launcher.gesture.Gesture
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class PendingPickTest {

    @Test
    fun everyPickComesBackFromItsKey() {
        val picks = listOf(
            PendingPick.OnGesture(Gesture.DOUBLE_TAP),
            PendingPick.HomeButton,
            PendingPick.TabIcon("Work:tab")
        )

        picks.forEach { assertEquals(it, PendingPick.parse(it.key())) }
    }

    @Test
    fun noKeyOrAnUnknownOneIsNoPick() {
        assertNull(PendingPick.parse(null))
        assertNull(PendingPick.parse("gesture:GONE_GESTURE"))
        assertNull(PendingPick.parse("something"))
    }
}
