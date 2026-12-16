package com.supernova.launcher.widget

import kotlin.test.Test
import kotlin.test.assertEquals

class ClockStylesTest {

    @Test
    fun aStyleComesBackAsItWasStored() {
        val style = ClockStyle(
            date = ClockStyle.DatePlace.ABOVE, dateStyle = ClockStyle.DateStyle.NUMERIC,
            align = ClockStyle.Align.START, font = ClockStyle.Font.THIN,
            tight = true, gradient = true, opacity = 60, shadow = false, size = 150, showAlarm = false
        )
        assertEquals(style, ClockStyles.decode(ClockStyles.encode(style)))
    }

    @Test
    fun noneOrAnUnreadableOneIsTheDefault() {
        assertEquals(ClockStyle(), ClockStyles.decode(null))
        assertEquals(ClockStyle(), ClockStyles.decode("{not json"))
        assertEquals(ClockStyle(), ClockStyles.decode("""{"font":"COMIC"}"""))
    }

    // A style stored before there was a date format keeps the full date.
    @Test
    fun anOlderStyleKeepsTheFullDate() {
        val read = ClockStyles.decode("""{"date":"ABOVE","font":"THIN"}""")
        assertEquals(ClockStyle.DateStyle.FULL, read.dateStyle)
        assertEquals(ClockStyle.DatePlace.ABOVE, read.date)
    }

    @Test
    fun numbersOutOfRangeAreBroughtIn() {
        val read = ClockStyles.decode("""{"opacity":5,"size":900}""")
        assertEquals(ClockStyle.MIN_OPACITY, read.opacity)
        assertEquals(ClockStyle.MAX_SIZE, read.size)
    }

    @Test
    fun opacityScalesTheColoursOwnAlpha() {
        // 255 at half is 127, rounded down.
        assertEquals(0x7FFFFFFF, ClockDecor.withOpacity(0xFFFFFFFF.toInt(), 50))
        assertEquals(0x40, ClockDecor.withOpacity(0x80FFFFFF.toInt(), 50) ushr 24)
    }
}
