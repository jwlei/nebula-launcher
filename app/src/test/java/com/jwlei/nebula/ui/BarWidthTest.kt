package com.jwlei.nebula.ui

import com.jwlei.nebula.data.LauncherPrefs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

// Width in percent over a side margin kept in dp.
class BarWidthTest {

    private val screens = listOf(320, 360, 393, 411, 448, 600, 840)

    @Test
    fun noMarginIsTheFullWidth() {
        val phone = BarWidth(screenDp = 400, leastDp = 200)
        assertEquals(100, phone.percent(0))
        assertEquals(92, phone.percent(16))
        assertEquals(100, phone.mostSide)
        assertEquals(50, phone.leastPercent)
    }

    // Every step of the slider stays where it is put, read back and written
    // again, on every screen.
    @Test
    fun aStepNeverJumpsBack() = screens.forEach { screen ->
        val bar = BarWidth(screen, leastDp = 150)
        for (percent in bar.leastPercent..100) {
            val side = bar.side(percent, now = 16)
            assertEquals(percent, bar.percent(side), "$percent on $screen")
            assertEquals(side, bar.side(percent, now = side))
        }
    }

    // A look at the page changes nothing, whatever margin is stored.
    @Test
    fun theMarginItHasStays() = screens.forEach { screen ->
        val bar = BarWidth(screen, leastDp = 150)
        for (side in 0..96) assertEquals(side, bar.side(bar.percent(side), now = side))
    }

    @Test
    fun theUnsetWidthGivesTheUnsetMargin() {
        val bar = BarWidth(840, leastDp = 150)
        // 15 to 18 dp read the same percent on a screen this wide.
        assertEquals(16, bar.side(bar.percent(16), now = 60, unset = 16))
    }

    // What could be set before there was a Width is drawn as it was; more
    // than that stops where the bar gets too narrow.
    @Test
    fun aMarginFromAWiderScreenStopsAtTheNarrowest() {
        val phone = BarWidth(360, leastDp = 100)
        assertEquals(96, BarWidth(320, leastDp = 300).drawn(96))
        assertEquals(130, phone.drawn(300))
        assertEquals(40, phone.drawn(40))
        assertEquals(0, phone.drawn(-5))
    }

    @Test
    fun theDefaultBarsReadAsMostOfTheScreen() = screens.forEach { screen ->
        for (bar in listOf(BarWidth.homeBar(LauncherPrefs(), screen), BarWidth.drawerBar(LauncherPrefs(), screen))) {
            assertTrue(bar.percent(16) in 90..96)
            assertTrue(bar.leastPercent in 10..75, "${bar.leastPercent} on $screen")
        }
    }

    // Seven large icons shrink already: such a dock still has a range.
    @Test
    fun aFullDockCanStillBeMadeNarrower() {
        assertEquals(75, BarWidth.dock(columns = 7, iconDp = 60f, inset = 0, screenDp = 400).leastPercent)
        assertEquals(52, BarWidth.dock(columns = 4, iconDp = 48f, inset = 0, screenDp = 400).leastPercent)
    }
}
