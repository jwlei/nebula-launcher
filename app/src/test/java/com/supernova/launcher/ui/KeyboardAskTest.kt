package com.supernova.launcher.ui

import com.supernova.launcher.ui.KeyboardAsk.Step
import org.junit.Assert.assertEquals
import org.junit.Test

class KeyboardAskTest {
    private fun step(wanted: Boolean, focused: Boolean, tries: Int, late: Boolean): Step =
        KeyboardAsk.step(wanted = wanted, windowFocused = focused, triesLeft = tries, pastDeadline = late)

    @Test
    fun asksOnceTheWindowHasFocus() {
        assertEquals(Step.ASK, step(wanted = true, focused = true, tries = 3, late = false))
    }

    @Test
    fun waitsForTheWindowsFocusWithoutGivingUp() {
        assertEquals(Step.WAIT, step(wanted = true, focused = false, tries = 3, late = false))
    }

    @Test
    fun stopsWaitingAtTheDeadline() {
        assertEquals(Step.STOP, step(wanted = true, focused = false, tries = 3, late = true))
    }

    @Test
    fun aFocusedWindowIsAskedEvenPastTheDeadline() {
        assertEquals(Step.ASK, step(wanted = true, focused = true, tries = 1, late = true))
    }

    @Test
    fun stopsWhenSearchClosedOrTheTriesRanOut() {
        assertEquals(Step.STOP, step(wanted = false, focused = true, tries = 3, late = false))
        assertEquals(Step.STOP, step(wanted = true, focused = true, tries = 0, late = false))
    }
}
