package com.supernova.launcher.widget

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.CalendarContract
import android.text.format.DateFormat
import com.supernova.launcher.R
import com.supernova.launcher.runLogged
import com.supernova.launcher.widget.own.WidgetTimes
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import java.util.Locale

// Nebula: the events of the Calendar widget, At a glance and the feed's
// Calendar card: every calendar's instances from now to a week ahead, those
// ended left out, soonest first.
object CalendarEvents {

    data class Event(
        val eventId: Long,
        val title: String,
        val beginMs: Long,
        val endMs: Long,
        val allDay: Boolean,
        val color: Int
    )

    private const val DAY_MS = 24L * 60 * 60 * 1000
    private const val WINDOW_DAYS = 7
    private const val MAX_EVENTS = 30
    // The projection's columns, in order.
    private const val COL_ID = 0
    private const val COL_TITLE = 1
    private const val COL_BEGIN = 2
    private const val COL_END = 3
    private const val COL_ALL_DAY = 4
    private const val COL_COLOR = 5

    fun granted(context: Context): Boolean =
        context.checkSelfPermission(Manifest.permission.READ_CALENDAR) == PackageManager.PERMISSION_GRANTED

    fun upcoming(context: Context, now: Long = System.currentTimeMillis()): List<Event> {
        if (!granted(context)) return emptyList()
        val projection = arrayOf(
            CalendarContract.Instances.EVENT_ID,
            CalendarContract.Instances.TITLE,
            CalendarContract.Instances.BEGIN,
            CalendarContract.Instances.END,
            CalendarContract.Instances.ALL_DAY,
            CalendarContract.Instances.DISPLAY_COLOR
        )
        // A day wider at the front: an all-day event is stored as its UTC
        // day, which west of UTC ends while the local day still runs.
        return runLogged("read calendar events for the widget") {
            val resolver = context.contentResolver
            CalendarContract.Instances.query(resolver, projection, now - DAY_MS, now + WINDOW_DAYS * DAY_MS)
                ?.use { cursor ->
                    buildList {
                        while (cursor.moveToNext()) {
                            val allDay = cursor.getInt(COL_ALL_DAY) != 0
                            val begin = cursor.getLong(COL_BEGIN).let { if (allDay) utcDayToLocal(it) else it }
                            val end = cursor.getLong(COL_END).let { if (allDay) utcDayToLocal(it) else it }
                            if (end <= now) continue
                            val title = cursor.getString(COL_TITLE).orEmpty()
                            add(Event(cursor.getLong(COL_ID), title, begin, end, allDay, cursor.getInt(COL_COLOR)))
                        }
                    }.sortedWith(compareBy({ it.beginMs }, { !it.allDay })).take(MAX_EVENTS)
                }
        }.getOrNull().orEmpty()
    }

    // "Today, 14:00 - 15:00", "Tomorrow, all day", "Fri 19 Dec, 09:30".
    fun describe(context: Context, event: Event, now: Long = System.currentTimeMillis()): String {
        val zone = ZoneId.systemDefault()
        val today = Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
        // An all-day event running since an earlier day is today's.
        val day = maxOf(Instant.ofEpochMilli(event.beginMs).atZone(zone).toLocalDate(), today)
        val dayText = when (day) {
            today -> context.getString(R.string.today)
            today.plusDays(1) -> context.getString(R.string.tomorrow)
            else -> dayLabel(day, zone)
        }
        val timeText = if (event.allDay) {
            context.getString(R.string.widget_all_day)
        } else {
            com.supernova.launcher.AppFormat.timeRange(context, event.beginMs, event.endMs)
        }
        return context.getString(R.string.widget_event_when, dayText, timeText)
    }

    private fun dayLabel(day: LocalDate, zone: ZoneId): String {
        val pattern = DateFormat.getBestDateTimePattern(Locale.getDefault(), "EEEdMMM")
        return DateFormat.format(pattern, day.atStartOfDay(zone).toInstant().toEpochMilli()).toString()
    }

    // Nebula: the day the feed's card lists an event under. RUNNING began on
    // an earlier day and is still on: today's, but the time it began is not.
    enum class Day { RUNNING, TODAY, TOMORROW, LATER }

    fun dayOf(event: Event, now: Long, zone: ZoneId = ZoneId.systemDefault()): Day {
        val ahead = WidgetTimes.daysAhead(now, event.beginMs, zone)
        return when {
            ahead < 0L -> Day.RUNNING
            ahead == 0L -> Day.TODAY
            ahead == 1L -> Day.TOMORROW
            else -> Day.LATER
        }
    }

    // Nebula: the calendar app on that event. An instance of a repeating
    // event is its event at its own times: without them the app may open the
    // first of the series.
    fun opens(event: Event): Intent {
        val (begin, end) = storedTimes(event)
        val uri = ContentUris.withAppendedId(CalendarContract.Events.CONTENT_URI, event.eventId)
        return Intent(Intent.ACTION_VIEW, uri)
            .putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, begin)
            .putExtra(CalendarContract.EXTRA_EVENT_END_TIME, end)
    }

    // Nebula: the times a calendar app is to be opened at: an all-day
    // event's as the calendar stores them, its days' UTC midnights, where
    // the widgets keep local ones.
    fun storedTimes(event: Event, zone: ZoneId = ZoneId.systemDefault()): Pair<Long, Long> =
        if (event.allDay) {
            localDayToUtc(event.beginMs, zone) to localDayToUtc(event.endMs, zone)
        } else {
            event.beginMs to event.endMs
        }

    internal fun utcDayToLocal(utcMs: Long, zone: ZoneId = ZoneId.systemDefault()): Long =
        Instant.ofEpochMilli(utcMs).atZone(ZoneOffset.UTC).toLocalDate()
            .atStartOfDay(zone).toInstant().toEpochMilli()

    internal fun localDayToUtc(localMs: Long, zone: ZoneId): Long =
        Instant.ofEpochMilli(localMs).atZone(zone).toLocalDate()
            .atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
}
