package com.supernova.launcher.widget.own

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit

// Nebula: the moments the widgets turn over on: the local day and the local
// clock's hours, not UTC's. The zone is passed in, so they can be tested.
object WidgetTimes {

    private const val MS_PER_SECOND = 1000L
    private const val DAY_MS = 86_400_000L

    // How long a widget stands as drawn, at most. It says what the time, the
    // battery or the day's use make of it, and in another launcher nothing
    // else may tell it.
    const val LOOK_AGAIN_MS = 1_800_000L

    // When a widget is next drawn by itself: at the first of the moments it
    // is due, but no later than the half hour.
    fun nextLook(nowMs: Long, vararg dueMs: Long?): Long =
        dueMs.filterNotNull().fold(nowMs + LOOK_AGAIN_MS) { first, due -> minOf(first, due) }

    fun nextMidnight(nowMs: Long, zone: ZoneId): Long =
        date(nowMs, zone).plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()

    // How many whole everyMs the local clock has run since 1970: a day's
    // count turns at local midnight, an hour's on the hour.
    fun turns(nowMs: Long, everyMs: Long, zone: ZoneId): Long = localMs(nowMs, zone) / everyMs

    // When turns() next moves on. A day's at the next local midnight, which
    // a change to summer time can move; anything shorter on the local clock.
    fun nextTurn(nowMs: Long, everyMs: Long, zone: ZoneId): Long {
        if (everyMs == DAY_MS) return nextMidnight(nowMs, zone)
        val local = localMs(nowMs, zone)
        return (local / everyMs + 1) * everyMs - (local - nowMs)
    }

    // Days from nowMs's local date to atMs's: 0 for today, 1 for tomorrow.
    fun daysAhead(nowMs: Long, atMs: Long, zone: ZoneId): Long =
        ChronoUnit.DAYS.between(date(nowMs, zone), date(atMs, zone))

    private fun date(ms: Long, zone: ZoneId): LocalDate = Instant.ofEpochMilli(ms).atZone(zone).toLocalDate()

    // The local clock's reading, counted as if it were UTC.
    private fun localMs(nowMs: Long, zone: ZoneId): Long =
        nowMs + zone.rules.getOffset(Instant.ofEpochMilli(nowMs)).totalSeconds * MS_PER_SECOND
}
