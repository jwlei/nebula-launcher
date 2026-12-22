package com.supernova.launcher.widget.own

import com.supernova.launcher.widget.CalendarEvents
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class GlanceTest {

    private val minute = 60L * 1000
    private val hour = 60 * minute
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

    // A day's "Office" shows until an hour before the meeting, is drawn
    // again then, and shows once more when the meeting is over.
    @Test
    fun aLongEventGivesWayToTheNextMeeting() {
        val office = event(now - 4 * hour, now + 4 * hour)
        val later = event(now + 2 * hour)
        assertEquals(Glance.Line(Glance.Kind.EVENT, office, now + hour), pick(listOf(office, later)))
        val soon = event(now + hour)
        assertEquals(Glance.Line(Glance.Kind.EVENT, soon, soon.endMs), pick(listOf(office, soon)))
        val begun = event(now - minute, now + hour)
        assertEquals(begun, pick(listOf(office, begun))?.event)
    }

    // Back to back: the one just begun, until the next one's start is nearer.
    @Test
    fun aMeetingJustBegunKeepsTheLine() {
        val begun = event(now - 10 * minute, now + 50 * minute)
        val next = event(now + 50 * minute)
        assertEquals(Glance.Line(Glance.Kind.EVENT, begun, now + 20 * minute), pick(listOf(begun, next)))
        val older = event(now - 40 * minute, now + 20 * minute)
        val nearer = event(now + 20 * minute)
        assertEquals(nearer, pick(listOf(older, nearer))?.event)
    }

    @Test
    fun whatIsSwitchedOffIsNeverPicked() {
        settings = GlanceSettings(events = false, alarm = false, media = false, battery = false)
        assertNull(pick(listOf(event(now + hour)), now + hour, playing = true, level = 5))
    }

    @Test
    fun aPhotoFrameTurnsWithTimeAndTaps() {
        val every = PhotoSettings.Every.HOUR
        assertEquals(0, PhotoTurns.index(0, every, 0, 3, utc))
        assertEquals(1, PhotoTurns.index(hour, every, 0, 3, utc))
        assertEquals(0, PhotoTurns.index(hour, every, 2, 3, utc))
        assertEquals(2, PhotoTurns.index(50 * hour, PhotoSettings.Every.NEVER, 5, 3, utc))
        assertEquals(0, PhotoTurns.index(hour, every, 4, 0, utc))
    }

    // Every day: at Oslo's midnight, not an hour later at UTC's.
    @Test
    fun aDailyPhotoFrameTurnsAtLocalMidnight() {
        val day = PhotoSettings.Every.DAY
        val beforeMidnight = at("2026-12-16T22:59:00Z")
        val afterMidnight = at("2026-12-16T23:01:00Z")
        assertEquals(
            (PhotoTurns.index(beforeMidnight, day, 0, 2, oslo) + 1) % 2,
            PhotoTurns.index(afterMidnight, day, 0, 2, oslo)
        )
        assertEquals(at("2026-12-16T23:00:00Z"), PhotoTurns.nextAt(beforeMidnight, day, 2, oslo))
    }

    @Test
    fun aFrameThatNeverTurnsByItselfIsNotWoken() {
        assertNull(PhotoTurns.nextAt(0, PhotoSettings.Every.NEVER, 3, utc))
        assertNull(PhotoTurns.nextAt(0, PhotoSettings.Every.HOUR, 1, utc))
    }

    @Test
    fun anEventEndingIsWokenForAfterItsEnd() {
        val meeting = event(now + hour)
        val line = Glance.Line(Glance.Kind.EVENT, meeting, meeting.endMs)
        assertEquals(meeting.endMs + Glance.DUE_AFTER_MS, Glance.wakeAt(line, now, utc))
        assertNull(Glance.wakeAt(Glance.Line(Glance.Kind.MEDIA), now, utc))
    }

    // 21:00 in Oslo, tomorrow's 08:00 meeting: drawn again at midnight,
    // when its "Tomorrow" goes.
    @Test
    fun tomorrowsEventIsWokenAtMidnight() {
        val evening = at("2026-12-16T20:00:00Z")
        val meeting = event(at("2026-12-17T07:00:00Z"))
        val line = Glance.Line(Glance.Kind.EVENT, meeting, meeting.endMs)
        assertEquals(at("2026-12-16T23:00:00Z"), Glance.wakeAt(line, evening, oslo))
    }

    private val utc = ZoneOffset.UTC
    private val oslo = ZoneId.of("Europe/Oslo")

    private fun at(text: String) = Instant.parse(text).toEpochMilli()
}
