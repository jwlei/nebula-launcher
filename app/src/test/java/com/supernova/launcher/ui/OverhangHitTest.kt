package com.supernova.launcher.ui

import com.supernova.launcher.ui.OverhangHit.Box
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

// A phone 1080 x 2340 with a 100px strip beside the camera, 24px of padding
// round the page's cells and a dock from 2000 down.
class OverhangHitTest {

    private val cells = Box(24, 124, 1056, 1900)
    private val dock = Box(0, 2000, 1080, 2340)

    private fun at(x: Int, y: Int, vararg widgets: Pair<String, Box>, bars: List<Box> = listOf(dock)) =
        OverhangHit.at(x, y, cells, widgets.toList(), bars)

    @Test
    fun aWidgetWhollyAboveTheCellsIsFoundAllOverIt() {
        val clock = "clock" to Box(300, 0, 700, 120)

        assertEquals("clock", at(300, 0, clock))
        assertEquals("clock", at(500, 60, clock))
        assertEquals("clock", at(699, 119, clock))
        assertNull(at(700, 60, clock))
        assertNull(at(500, 120, clock))
    }

    @Test
    fun oneHalfAboveIsFoundOnThatPartAlone() {
        val clock = "clock" to Box(300, 60, 700, 400)

        assertEquals("clock", at(500, 123, clock))
        // Inside the cells the widget has its own touches.
        assertNull(at(500, 124, clock))
        assertNull(at(500, 300, clock))
    }

    @Test
    fun oneOverASideOrTheFootIsFoundThere() {
        assertEquals("left", at(10, 500, "left" to Box(-200, 400, 300, 800)))
        assertEquals("right", at(1070, 500, "right" to Box(800, 400, 1300, 800)))
        assertEquals("foot", at(500, 1950, "foot" to Box(300, 1700, 700, 2100)))
    }

    @Test
    fun theDockAndTheBarsKeepTheirOwn() {
        val foot = "foot" to Box(300, 1700, 700, 2100)
        val clock = "clock" to Box(300, 0, 700, 120)

        assertNull(at(500, 2050, foot))
        assertNull(at(500, 60, clock, bars = listOf(dock, Box(0, 40, 1080, 100))))
    }

    @Test
    fun ofTwoTheOneOnTopIsFound() {
        val under = "under" to Box(0, 0, 1080, 120)
        val over = "over" to Box(300, 0, 700, 120)

        assertEquals("over", at(500, 60, under, over))
        assertEquals("under", at(100, 60, under, over))
    }
}
