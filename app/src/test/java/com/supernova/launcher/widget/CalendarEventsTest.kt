package com.supernova.launcher.widget

import java.time.Instant
import java.time.ZoneId
import kotlin.test.Test
import kotlin.test.assertEquals

class CalendarEventsTest {

    private val oslo = ZoneId.of("Europe/Oslo")
    private val newYork = ZoneId.of("America/New_York")

    private fun at(text: String) = Instant.parse(text).toEpochMilli()

    // The widgets hold an all-day event at local midnights; a calendar app
    // is opened at the UTC midnights it stores the day as.
    @Test
    fun anAllDayEventOpensAtItsUtcDays() {
        val begin = CalendarEvents.utcDayToLocal(at("2026-12-17T00:00:00Z"), oslo)
        val end = CalendarEvents.utcDayToLocal(at("2026-12-18T00:00:00Z"), oslo)
        assertEquals(at("2026-12-16T23:00:00Z"), begin)
        val holiday = CalendarEvents.Event(1L, "Holiday", begin, end, allDay = true, color = 0)
        val stored = at("2026-12-17T00:00:00Z") to at("2026-12-18T00:00:00Z")
        assertEquals(stored, CalendarEvents.storedTimes(holiday, oslo))
    }

    @Test
    fun westOfUtcTheDayStaysTheSame() {
        val utcDay = at("2026-12-17T00:00:00Z")
        val local = CalendarEvents.utcDayToLocal(utcDay, newYork)
        assertEquals(utcDay, CalendarEvents.localDayToUtc(local, newYork))
    }

    @Test
    fun aTimedEventKeepsItsTimes() {
        val meeting = CalendarEvents.Event(2L, "Standup", 1_000L, 2_000L, allDay = false, color = 0)
        assertEquals(1_000L to 2_000L, CalendarEvents.storedTimes(meeting, oslo))
    }
}
