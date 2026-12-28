package com.supernova.launcher.widget.own

import java.time.Instant
import java.time.ZoneId
import kotlin.test.Test
import kotlin.test.assertEquals

class WidgetTimesTest {

    private val hour = 60L * 60 * 1000
    private val oslo = ZoneId.of("Europe/Oslo")
    private val kolkata = ZoneId.of("Asia/Kolkata")

    private fun at(text: String) = Instant.parse(text).toEpochMilli()

    @Test
    fun midnightIsTheLocalOne() {
        assertEquals(at("2026-12-16T23:00:00Z"), WidgetTimes.nextMidnight(at("2026-12-16T12:00:00Z"), oslo))
        // Just past it, the next is a day on.
        assertEquals(at("2026-12-17T23:00:00Z"), WidgetTimes.nextMidnight(at("2026-12-16T23:00:01Z"), oslo))
    }

    @Test
    fun `a widget is drawn again when it is due, and within the half hour`() {
        val now = 1_000_000L
        val halfHour = now + WidgetTimes.LOOK_AGAIN_MS
        assertEquals(halfHour, WidgetTimes.nextLook(now))
        assertEquals(halfHour, WidgetTimes.nextLook(now, null, halfHour + 1))
        assertEquals(now + 5, WidgetTimes.nextLook(now, halfHour + 1, now + 5))
    }

    // India is half an hour off UTC: its hours turn on its own hour.
    @Test
    fun anHourTurnsOnTheLocalHour() {
        val now = at("2026-12-16T10:10:00Z") // 15:40 in Kolkata
        assertEquals(at("2026-12-16T10:30:00Z"), WidgetTimes.nextTurn(now, hour, kolkata))
        val before = WidgetTimes.turns(at("2026-12-16T10:29:00Z"), hour, kolkata)
        assertEquals(before + 1, WidgetTimes.turns(at("2026-12-16T10:31:00Z"), hour, kolkata))
    }

    @Test
    fun aDayTurnsAtLocalMidnightAcrossSummerTime() {
        val day = 24 * hour
        // The night Oslo's clocks go forward, 29 March 2026.
        val evening = at("2026-03-28T22:00:00Z")
        assertEquals(at("2026-03-28T23:00:00Z"), WidgetTimes.nextTurn(evening, day, oslo))
        val sunday = at("2026-03-29T21:00:00Z") // 23:00 summer time
        assertEquals(at("2026-03-29T22:00:00Z"), WidgetTimes.nextTurn(sunday, day, oslo))
    }

    @Test
    fun daysAheadCountsLocalDates() {
        val evening = at("2026-12-16T20:00:00Z") // 21:00 in Oslo
        assertEquals(0L, WidgetTimes.daysAhead(evening, at("2026-12-16T22:30:00Z"), oslo))
        assertEquals(1L, WidgetTimes.daysAhead(evening, at("2026-12-17T07:00:00Z"), oslo))
        assertEquals(-1L, WidgetTimes.daysAhead(evening, at("2026-12-15T12:00:00Z"), oslo))
    }
}
