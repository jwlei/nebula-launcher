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

    private fun event(begin: String, end: String, allDay: Boolean) =
        CalendarEvents.Event(3L, "Trip", at(begin), at(end), allDay, color = 0)

    // Thursday to Sunday, seen on Saturday: today's, not Thursday's.
    @Test
    fun anEventRunningSinceAnEarlierDayIsTodays() {
        val saturday = at("2026-12-19T11:00:00Z")
        val trip = event("2026-12-16T23:00:00Z", "2026-12-20T23:00:00Z", allDay = true)
        assertEquals(CalendarEvents.Day.RUNNING, CalendarEvents.dayOf(trip, saturday, oslo))
        // A night shift begun yesterday evening, too.
        val shift = event("2026-12-18T21:00:00Z", "2026-12-19T12:00:00Z", allDay = false)
        assertEquals(CalendarEvents.Day.RUNNING, CalendarEvents.dayOf(shift, saturday, oslo))
    }

    @Test
    fun anEventIsListedUnderItsLocalDay() {
        val now = at("2026-12-19T11:00:00Z")
        val begun = event("2026-12-19T10:00:00Z", "2026-12-19T12:00:00Z", allDay = false)
        assertEquals(CalendarEvents.Day.TODAY, CalendarEvents.dayOf(begun, now, oslo))
        val sunday = event("2026-12-19T23:00:00Z", "2026-12-20T23:00:00Z", allDay = true)
        assertEquals(CalendarEvents.Day.TOMORROW, CalendarEvents.dayOf(sunday, now, oslo))
        val monday = event("2026-12-21T08:00:00Z", "2026-12-21T09:00:00Z", allDay = false)
        assertEquals(CalendarEvents.Day.LATER, CalendarEvents.dayOf(monday, now, oslo))
    }

    // 29 March 2026 has 23 hours in Oslo: a day back from Monday's midnight
    // is Saturday, and Monday is tomorrow all the same.
    @Test
    fun tomorrowHoldsAcrossSummerTime() {
        val monday = event("2026-03-29T22:00:00Z", "2026-03-30T22:00:00Z", allDay = true)
        assertEquals(CalendarEvents.Day.TOMORROW, CalendarEvents.dayOf(monday, at("2026-03-29T10:00:00Z"), oslo))
    }
}
