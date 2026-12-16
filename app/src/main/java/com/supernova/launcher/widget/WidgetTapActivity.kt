package com.supernova.launcher.widget

import android.app.Activity
import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.provider.CalendarContract
import android.widget.Toast
import com.supernova.launcher.R

// Nebula: where the Clock and Calendar widgets' taps on a date or an event
// land, to open the calendar app from there. A widget's tap is a
// PendingIntent made when the widget was last drawn, and that is too early
// twice over: "today" written into it then is another day by the time it is
// tapped (a Clock is drawn once and ticks by itself), and the one every event
// row fills in must name a component of Nebula's own, as Android 14 refuses to
// make one that any app could answer. So both name this, which works the
// calendar's intent out at the tap. No window of its own.
class WidgetTapActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val open = when (intent.action) {
            ACTION_TODAY -> onDay(System.currentTimeMillis())
            ACTION_EVENT -> onEvent(intent)
            else -> null
        }
        if (open != null) {
            val started = runCatching { startActivity(open.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }.isSuccess
            if (!started) Toast.makeText(this, R.string.action_app_unavailable, Toast.LENGTH_SHORT).show()
        }
        finish()
    }

    // The calendar app on the day of that time.
    private fun onDay(timeMs: Long): Intent {
        val day = CalendarContract.CONTENT_URI.buildUpon().appendPath("time").appendPath(timeMs.toString()).build()
        return Intent(Intent.ACTION_VIEW, day)
    }

    // The event a row filled in (eventRow), or nothing for a tap without one.
    private fun onEvent(tap: Intent): Intent? {
        val id = tap.getLongExtra(EXTRA_EVENT, NO_EVENT).takeIf { it != NO_EVENT } ?: return null
        return Intent(Intent.ACTION_VIEW, ContentUris.withAppendedId(CalendarContract.Events.CONTENT_URI, id)).apply {
            // An instance of a repeating event is its event at these times.
            listOf(CalendarContract.EXTRA_EVENT_BEGIN_TIME, CalendarContract.EXTRA_EVENT_END_TIME).forEach { time ->
                if (tap.hasExtra(time)) putExtra(time, tap.getLongExtra(time, 0L))
            }
        }
    }

    companion object {
        private const val ACTION_TODAY = "com.jwlei.nebula.widget.OPEN_TODAY"
        private const val ACTION_EVENT = "com.jwlei.nebula.widget.OPEN_EVENT"
        private const val EXTRA_EVENT = "event"
        private const val NO_EVENT = -1L

        // A tap that opens the calendar on the day it is tapped.
        fun today(context: Context): Intent = Intent(context, WidgetTapActivity::class.java).setAction(ACTION_TODAY)

        // The tap every row of the Calendar widget's list shares; each row
        // adds its own event to it (eventRow).
        fun event(context: Context): Intent = Intent(context, WidgetTapActivity::class.java).setAction(ACTION_EVENT)

        // Nebula: an all-day event's times as the calendar stores them
        // (CalendarEvents.storedTimes), so the app opens on its own day.
        fun eventRow(event: CalendarEvents.Event): Intent {
            val (begin, end) = CalendarEvents.storedTimes(event)
            return Intent()
                .putExtra(EXTRA_EVENT, event.eventId)
                .putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, begin)
                .putExtra(CalendarContract.EXTRA_EVENT_END_TIME, end)
        }
    }
}
