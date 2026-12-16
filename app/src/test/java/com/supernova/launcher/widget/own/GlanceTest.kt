package com.supernova.launcher.widget.own

import com.supernova.launcher.widget.CalendarEvents
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class GlanceTest {

    private val hour = 60L * 60 * 1000
    private val now = 100 * hour

    private fun event(begin: Long, end: Long = begin + hour, allDay: Boolean = false) =
        CalendarEvents.Event(1L, "Standup", begin, end, allDay, 0)

    private fun pick(
        events: List<CalendarEvents.Event> = emptyList(),
        alarm: Long? = null,
        playing: Boolean = false,
        level: Int = 80,
        charging: Boolean = false
    ) = Glance.pick(Glance.Inputs(now, events, alarm, playing, level, charging), settings)

    private var settings = GlanceSettings()

    @Test
    fun nothingPressingIsNoLine() {
        assertNull(pick())
        assertNull(pick(events = listOf(event(now + 13 * hour)), alarm = now + 13 * hour))
        assertNull(pick(level = 100, charging = true))
    }

    @Test
    fun theMostPressingWins() {
        val soon = listOf(event(now + hour))
        assertEquals(Glance.Kind.BATTERY_LOW, pick(soon, playing = true, level = 10)?.kind)
        assertEquals(Glance.Kind.MEDIA, pick(soon, playing = true)?.kind)
        assertEquals(Glance.Kind.EVENT, pick(soon, charging = true)?.kind)
        assertEquals(Glance.Kind.CHARGING, pick(level = 40, charging = true)?.kind)
        // Charging, a low battery is not a warning.
        assertEquals(Glance.Kind.CHARGING, pick(level = 10, charging = true)?.kind)
    }

    @Test
    fun ofAnEventAndAnAlarmTheEarlierShows() {
        val meeting = event(now + 3 * hour)
        val first = pick(listOf(meeting), alarm = now + 2 * hour)
        assertEquals(Glance.Line(Glance.Kind.ALARM, untilMs = now + 2 * hour), first)
        val second = pick(listOf(meeting), alarm = now + 5 * hour)
        assertEquals(Glance.Line(Glance.Kind.EVENT, meeting, meeting.endMs), second)
    }

    // A timed event today comes before the day's all-day one.
    @Test
    fun anAllDayEventShowsOnlyWithNothingTimed() {
        val holiday = event(now - 5 * hour, now + 19 * hour, allDay = true)
        val meeting = event(now + hour)
        assertEquals(meeting, pick(listOf(holiday, meeting))?.event)
        assertEquals(holiday, pick(listOf(holiday))?.event)
        // Tomorrow's all-day event is not today's news.
        assertNull(pick(listOf(event(now + 6 * hour, now + 30 * hour, allDay = true))))
    }

    @Test
    fun whatIsSwitchedOffIsNeverPicked() {
        settings = GlanceSettings(events = false, alarm = false, media = false, battery = false)
        assertNull(pick(listOf(event(now + hour)), now + hour, playing = true, level = 5))
    }

    @Test
    fun aPhotoFrameTurnsWithTimeAndTaps() {
        val every = PhotoSettings.Every.HOUR
        assertEquals(0, PhotoTurns.index(0, every, 0, 3))
        assertEquals(1, PhotoTurns.index(hour, every, 0, 3))
        assertEquals(0, PhotoTurns.index(hour, every, 2, 3))
        assertEquals(2, PhotoTurns.index(50 * hour, PhotoSettings.Every.NEVER, 5, 3))
        assertEquals(0, PhotoTurns.index(hour, every, 4, 0))
    }
}
