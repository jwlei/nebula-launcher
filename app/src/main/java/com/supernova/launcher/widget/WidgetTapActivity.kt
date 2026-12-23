package com.supernova.launcher.widget

import android.app.Activity
import android.app.PendingIntent
import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.provider.CalendarContract
import android.widget.Toast
import androidx.core.net.toUri
import com.supernova.launcher.R
import com.supernova.launcher.ui.LockPrompt
import com.supernova.launcher.ui.PackageLock
import com.supernova.launcher.ui.PendingStarts

// Nebula: where the Clock and Calendar widgets' taps on a date or an event
// land, to open the calendar app from there. A widget's tap is a
// PendingIntent made when the widget was last drawn, and that is too early
// twice over: "today" written into it then is another day by the time it is
// tapped (a Clock is drawn once and ticks by itself), and the one every event
// row fills in must name a component of Nebula's own, as Android 14 refuses to
// make one that any app could answer. So both name this, which works the
// calendar's intent out at the tap. Nebula: every other tap of Nebula's own
// widgets that opens another app lands here too (open, send), so a private
// app asks for the phone's lock first, as from its icon (PackageLock). Seen
// through, so the prompt has a screen to stand on; closed once it is
// answered, or at once when nothing is private.
class WidgetTapActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState != null) {
            finish()
            return
        }
        val sender = pendingOf(intent)
        val open = when (intent.action) {
            ACTION_TODAY -> onDay(System.currentTimeMillis())
            ACTION_EVENT -> onEvent(intent)
            ACTION_OPEN -> startOf(intent)
            else -> null
        }
        val target = sender?.creatorPackage ?: open?.let { PackageLock.targetOf(this, it) }
        val go = {
            if (sender != null) send(sender) else if (open != null) start(open)
            finish()
        }
        val asked = LockPrompt(refused = ::finish)
        if (!PackageLock.guardPackage(this, target, go, asked, sender?.creatorUserHandle)) go()
    }

    private fun start(open: Intent) {
        val started = runCatching { startActivity(open.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }.isSuccess
        if (!started) Toast.makeText(this, R.string.action_app_unavailable, Toast.LENGTH_SHORT).show()
    }

    // Another app's own tap (a player's screen, the next alarm's clock).
    private fun send(sender: PendingIntent) {
        val sent = runCatching { PendingStarts.start(this, sender.intentSender) }.isSuccess
        if (!sent) Toast.makeText(this, R.string.action_app_unavailable, Toast.LENGTH_SHORT).show()
    }

    private fun startOf(tap: Intent): Intent? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        tap.getParcelableExtra(EXTRA_START, Intent::class.java)
    } else {
        @Suppress("DEPRECATION")
        tap.getParcelableExtra(EXTRA_START)
    }

    private fun pendingOf(tap: Intent): PendingIntent? = when {
        tap.action != ACTION_OPEN -> null
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU ->
            tap.getParcelableExtra(EXTRA_SENDER, PendingIntent::class.java)
        else -> {
            @Suppress("DEPRECATION")
            tap.getParcelableExtra(EXTRA_SENDER)
        }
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
        private const val ACTION_OPEN = "com.jwlei.nebula.widget.OPEN"
        private const val EXTRA_EVENT = "event"
        private const val EXTRA_START = "start"
        private const val EXTRA_SENDER = "sender"
        private const val NO_EVENT = -1L

        // A tap that opens the calendar on the day it is tapped.
        fun today(context: Context): Intent = Intent(context, WidgetTapActivity::class.java).setAction(ACTION_TODAY)

        // The tap every row of the Calendar widget's list shares; each row
        // adds its own event to it (eventRow).
        fun event(context: Context): Intent = Intent(context, WidgetTapActivity::class.java).setAction(ACTION_EVENT)

        // Nebula: a tap that starts `start` from here, behind the lock of
        // the app it opens. `key` tells one widget's tap from another's: a
        // PendingIntent is told apart by its intent's data, not its extras.
        fun open(context: Context, key: String, start: Intent): Intent = tap(context, key).putExtra(EXTRA_START, start)

        // Nebula: another app's own tap, sent from here behind its lock.
        fun send(context: Context, key: String, sender: PendingIntent): Intent =
            tap(context, key).putExtra(EXTRA_SENDER, sender)

        private fun tap(context: Context, key: String): Intent = Intent(context, WidgetTapActivity::class.java)
            .setAction(ACTION_OPEN)
            .setData("nebula-widget-tap:$key".toUri())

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
