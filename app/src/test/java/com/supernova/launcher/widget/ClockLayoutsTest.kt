package com.supernova.launcher.widget

import com.supernova.launcher.widget.ClockLayouts.DateSlot
import com.supernova.launcher.widget.ClockLayouts.Kind
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ClockLayoutsTest {

    private val line = ClockStyle.LINE

    @Test
    fun theDateBesideDrawsTheClockAsOneLine() {
        assertEquals(Kind.LINE, ClockLayouts.kind(line))
        assertEquals(Kind.LINE_CENTERED, ClockLayouts.kind(line.copy(align = ClockStyle.Align.CENTER)))
        assertEquals(Kind.STACKED, ClockLayouts.kind(ClockStyle()))
        assertEquals(Kind.STACKED, ClockLayouts.kind(line.copy(date = ClockStyle.DatePlace.HIDDEN)))
    }

    @Test
    fun aLineShowsTheDateOnTheSideAwayFromTheTime() {
        assertEquals(DateSlot.AFTER, ClockLayouts.shownDate(line))
        assertEquals(DateSlot.BEFORE, ClockLayouts.shownDate(line.copy(align = ClockStyle.Align.END)))
        assertEquals(DateSlot.AFTER, ClockLayouts.shownDate(line.copy(align = ClockStyle.Align.CENTER)))
    }

    @Test
    fun aStackedClockShowsTheDateWhereItsStyleSays() {
        assertEquals(DateSlot.AFTER, ClockLayouts.shownDate(ClockStyle()))
        assertEquals(DateSlot.BEFORE, ClockLayouts.shownDate(ClockStyle(date = ClockStyle.DatePlace.ABOVE)))
        assertNull(ClockLayouts.shownDate(ClockStyle(date = ClockStyle.DatePlace.HIDDEN)))
    }

    @Test
    fun aLineOneRowTallFitsItsHeightAtAnySize() {
        // The tallest a 1-row box gets and the smallest it may be resized to.
        listOf(40, 70, 90).forEach { height ->
            listOf(ClockStyle.MIN_SIZE, ClockStyle.FIT_SIZE, ClockStyle.MAX_SIZE).forEach { size ->
                val sizes = ClockLayouts.sizes(Kind.LINE, 350, height, size)
                assertTrue(sizes.timeDp * 1.3f + 8 <= height + 0.01f, "time ${sizes.timeDp} in $height at $size")
                assertTrue(sizes.dateDp <= sizes.timeDp, "date ${sizes.dateDp} over time ${sizes.timeDp}")
            }
        }
    }

    @Test
    fun aLineIsSlimAndItsDateHalfTheTime() {
        val sizes = ClockLayouts.sizes(Kind.LINE, 350, 80, ClockStyle.FIT_SIZE)
        assertEquals(36f, sizes.timeDp, 0.01f)
        assertEquals(18f, sizes.dateDp, 0.01f)
    }

    @Test
    fun aNarrowLineTakesItsSizeFromTheWidth() {
        val wide = ClockLayouts.sizes(Kind.LINE, 350, 200, ClockStyle.FIT_SIZE)
        val narrow = ClockLayouts.sizes(Kind.LINE, 200, 200, ClockStyle.FIT_SIZE)
        assertEquals(28f, narrow.timeDp, 0.01f)
        assertTrue(narrow.timeDp < wide.timeDp)
    }

    @Test
    fun theStackedClockKeepsItsSizes() {
        val sizes = ClockLayouts.sizes(Kind.STACKED, 250, 180, ClockStyle.FIT_SIZE)
        assertEquals(70f, sizes.timeDp, 0.01f)
        assertEquals(19.6f, sizes.dateDp, 0.01f)
    }

    @Test
    fun aLinesTimeIsAStepBolderThanItsFont() {
        assertEquals(700, ClockLayouts.lineTimeWeight(ClockStyle.Font.REGULAR))
        assertEquals(400, ClockLayouts.lineTimeWeight(ClockStyle.Font.THIN))
        assertEquals(900, ClockLayouts.lineTimeWeight(ClockStyle.Font.BLACK))
    }

    @Test
    fun aLineStyleIsKeptAsStored() {
        assertEquals(line, ClockStyles.decode(ClockStyles.encode(line)))
    }
}
