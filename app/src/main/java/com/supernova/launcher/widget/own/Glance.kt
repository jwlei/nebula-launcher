package com.supernova.launcher.widget.own

import com.supernova.launcher.widget.CalendarEvents
import java.time.ZoneId
import kotlin.math.abs

// Nebula: which one thing the At a glance widget says under the date: the
// most pressing of what is switched on in its settings, or nothing.
object Glance {

    enum class Kind { BATTERY_LOW, MEDIA, EVENT, ALARM, CHARGING }

    // untilMs: when the line stops being true by itself (the event is over or
    // the next one takes its place, the alarm has rung), for the widget to be
    // drawn again then.
    data class Line(val kind: Kind, val event: CalendarEvents.Event? = null, val untilMs: Long? = null)

    class Inputs(
        val nowMs: Long,
        // Soonest first, none of them over (CalendarEvents.upcoming).
        val events: List<CalendarEvents.Event>,
        val alarmAtMs: Long?,
        val playing: Boolean,
        val batteryLevel: Int,
        val charging: Boolean
    )

    // In order: a low battery, what is playing, the next event or alarm,
    // and last that the phone is charging.
    fun pick(inputs: Inputs, settings: GlanceSettings): Line? {
        val battery = if (settings.battery) battery(inputs) else null
        return battery?.takeIf { it.kind == Kind.BATTERY_LOW }
            ?: Line(Kind.MEDIA).takeIf { settings.media && inputs.playing }
            ?: timed(inputs, settings)
            ?: battery
    }

    private fun battery(inputs: Inputs): Line? = when {
        inputs.charging && inputs.batteryLevel in 0 until FULL_LEVEL -> Line(Kind.CHARGING)
        !inputs.charging && inputs.batteryLevel in 0..LOW_LEVEL -> Line(Kind.BATTERY_LOW)
        else -> null
    }

    // The event or the alarm, whichever comes first. An event: a timed one
    // (nearest), else an all-day one already begun.
    private fun timed(inputs: Inputs, settings: GlanceSettings): Line? {
        val soon = inputs.nowMs + AHEAD_MS
        val events = if (settings.events) inputs.events else emptyList()
        val timed = events.filter { !it.allDay && it.beginMs <= soon }
        val event = nearest(timed, inputs.nowMs)
            ?: events.firstOrNull { it.allDay && it.beginMs <= inputs.nowMs }
        val alarm = inputs.alarmAtMs?.takeIf { settings.alarm && it in inputs.nowMs..soon }
        return when {
            event != null && (alarm == null || event.beginMs <= alarm) ->
                Line(Kind.EVENT, event, minOf(event.endMs, givesWayAt(event, timed) ?: event.endMs))
            alarm != null -> Line(Kind.ALARM, untilMs = alarm)
            else -> null
        }
    }

    // Of the events under way and those that start within the hour, the one
    // whose start is nearest to now: a day's "Office" gives way to a meeting
    // an hour before it, and a meeting just begun keeps the line until the
    // next is nearer. With none of those, the next one.
    private fun nearest(timed: List<CalendarEvents.Event>, nowMs: Long): CalendarEvents.Event? =
        timed.filter { it.beginMs <= nowMs + NEAR_MS }.minByOrNull { abs(it.beginMs - nowMs) }
            ?: timed.firstOrNull()

    // When the event after it takes the line, by the same rule: halfway
    // between their starts, but no more than an hour ahead. Null with none.
    private fun givesWayAt(shown: CalendarEvents.Event, timed: List<CalendarEvents.Event>): Long? =
        timed.filter { !shown.allDay && it.beginMs > shown.beginMs }.minOfOrNull { it.beginMs }
            ?.let { next -> maxOf(next - NEAR_MS, (shown.beginMs + next) / 2) }

    // Nebula: when the line is to be drawn again: a while after it stops
    // being true, or at midnight for an event on a later day, whose
    // "Tomorrow" goes then. Null for no need.
    fun wakeAt(line: Line?, nowMs: Long, zone: ZoneId): Long? {
        val until = line?.untilMs?.plus(DUE_AFTER_MS)
        val tomorrows = line?.event?.takeIf { WidgetTimes.daysAhead(nowMs, it.beginMs, zone) > 0 }
        val midnight = tomorrows?.let { WidgetTimes.nextMidnight(nowMs, zone) }
        return listOfNotNull(until, midnight).minOrNull()
    }

    const val LOW_LEVEL = 15
    const val FULL_LEVEL = 100
    private const val AHEAD_MS = 12L * 60 * 60 * 1000
    // How long before it starts an event can take over from one under way.
    private const val NEAR_MS = 60L * 60 * 1000
    // Past the moment itself: an alarm rings, an event ends, and then the
    // line is drawn again.
    const val DUE_AFTER_MS = 30_000L
}

// Nebula: which of a Photo frame's pictures shows now: the next one each
// `every`, and one further for each tap. Every day turns at local midnight,
// every hour on the local hour (WidgetTimes).
object PhotoTurns {
    fun index(nowMs: Long, every: PhotoSettings.Every, skipped: Int, count: Int, zone: ZoneId): Int {
        if (count <= 0) return 0
        val turns = if (every.ms > 0) WidgetTimes.turns(nowMs, every.ms, zone) else 0L
        return ((turns + skipped) % count).toInt()
    }

    // When the frame next shows another picture by itself; null for never.
    fun nextAt(nowMs: Long, every: PhotoSettings.Every, count: Int, zone: ZoneId): Long? =
        if (every.ms > 0 && count > 1) WidgetTimes.nextTurn(nowMs, every.ms, zone) else null
}
