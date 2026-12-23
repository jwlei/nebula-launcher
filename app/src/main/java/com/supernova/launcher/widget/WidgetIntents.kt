package com.supernova.launcher.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.provider.AlarmClock

// Nebula: the taps its widgets hand the host, as PendingIntents that open
// another app.
internal object WidgetIntents {

    fun activity(context: Context, request: Int, intent: Intent): PendingIntent =
        PendingIntent.getActivity(
            context, request, intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

    // The calendar app on today's date: the day of the tap, which
    // WidgetTapActivity reads then, not the day the widget was drawn.
    fun calendarToday(context: Context, request: Int): PendingIntent =
        activity(context, request, WidgetTapActivity.today(context))

    // What the next alarm's own app set to open (the clock), else the
    // alarms list. Nebula: both behind the lock of the app they open.
    fun nextAlarm(context: Context, key: String): PendingIntent =
        context.getSystemService(AlarmManager::class.java)?.nextAlarmClock?.showIntent?.let { sends(context, key, it) }
            ?: opens(context, key, Intent(AlarmClock.ACTION_SHOW_ALARMS))

    // Nebula: a tap that opens another app goes through WidgetTapActivity,
    // which asks for the phone's lock first when that app is private. `key`
    // names the tap (the widget and what it opens), so two stay two.
    fun opens(context: Context, key: String, intent: Intent): PendingIntent =
        activity(context, 0, WidgetTapActivity.open(context, key, intent))

    // Nebula: as opens, for another app's own PendingIntent.
    fun sends(context: Context, key: String, sender: PendingIntent): PendingIntent =
        activity(context, 0, WidgetTapActivity.send(context, key, sender))
}
