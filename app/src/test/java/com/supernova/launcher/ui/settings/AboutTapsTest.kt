package com.supernova.launcher.ui.settings

import kotlin.test.Test
import kotlin.test.assertEquals

// Five taps in a row on About's icon: how many are left after each.
class AboutTapsTest {

    private fun taps(vararg at: Long) = AboutTaps().let { taps -> at.map(taps::tap) }

    @Test
    fun theFifthTapInARowIsTheOne() {
        assertEquals(listOf(4, 3, 2, 1, 0), taps(0, 300, 600, 900, 1200))
    }

    @Test
    fun theThirdAndFourthSayHowManyAreLeft() {
        assertEquals(listOf(false, false, true, true, false), listOf(4, 3, 2, 1, 0).map(AboutTaps::says))
    }

    @Test
    fun aPauseStartsTheCountAnew() {
        assertEquals(listOf(4, 3, 2, 1, 4, 3), taps(0, 300, 600, 900, 2401, 2700))
    }

    @Test
    fun afterItTheNextFiveCountAgain() {
        assertEquals(listOf(4, 3, 2, 1, 0, 4, 3, 2, 1, 0), taps(0, 100, 200, 300, 400, 500, 600, 700, 800, 900))
    }
}
