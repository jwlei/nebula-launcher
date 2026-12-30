package com.jwlei.nebula.ui

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

// The dock and the search bar on a screen held sideways: capped, and as much
// narrower as their Width makes them upright.
class SidewaysWidthTest {

    // An 800 x 1280 tablet at density 1: the cap is 1.35 of its short edge.
    private fun tablet(margin: Int) = SidewaysWidth(margin, upright = 800).of(1080)

    @Test
    fun theFullWidthIsTheCap() {
        assertEquals(1080, tablet(margin = 0))
    }

    @Test
    fun itIsTheShareOfTheCapThatWidthSays() {
        val bar = BarWidth(screenDp = 800, leastDp = 200)
        for (percent in listOf(99, 80, 50, 25)) {
            val drawn = tablet(bar.side(percent, now = 0))
            assertEquals(percent / 100f, drawn / 1080f, 0.002f)
        }
    }

    @Test
    fun everyStepOfWidthIsSeen() {
        val bar = BarWidth(screenDp = 800, leastDp = 200)
        val widths = (bar.leastPercent..100).map { tablet(bar.side(it, now = 0)) }
        assertTrue(widths.zipWithNext().all { (narrow, wide) -> narrow < wide })
    }

    @Test
    fun aPhonesDockKeepsItsTightSlots() {
        fun dock(margin: Int) =
            SidewaysWidth(margin, upright = 360).ofDock(cap = 486, roomy = 400, tight = 300, available = 780)
        assertEquals(400, dock(margin = 0))
        assertEquals(320, dock(margin = 36))
        assertEquals(300, dock(margin = 96))
        assertEquals(
            250, SidewaysWidth(0, upright = 360).ofDock(cap = 486, roomy = 400, tight = 300, available = 250)
        )
    }

    @Test
    fun aMarginPastTheScreenIsNoWidthAndNotLess() {
        assertEquals(0, tablet(margin = 500))
        assertEquals(1080, SidewaysWidth(margin = 16, upright = 0).of(1080))
    }
}
