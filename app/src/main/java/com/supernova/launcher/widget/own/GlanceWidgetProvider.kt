package com.supernova.launcher.widget.own

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.text.format.DateFormat
import android.view.Gravity
import android.widget.RemoteViews
import androidx.core.net.toUri
import com.supernova.launcher.R
import com.supernova.launcher.widget.CalendarEvents
import com.supernova.launcher.widget.CalendarWidgetJob
import com.supernova.launcher.widget.CalendarWidgetProvider
import com.supernova.launcher.widget.WidgetIntents
import com.supernova.launcher.widget.WidgetTapActivity
import java.time.ZoneId
import java.util.Locale

// Nebula: the At a glance widget: the date, and under it the one thing worth
// knowing now (Glance.pick): a low battery, what is playing, the next event
// or alarm, or that the phone is charging. A tap on the line opens what it
// is about, one on the date the calendar.
class GlanceWidgetProvider : OwnWidgetProvider(OwnWidget.GLANCE) {

    override val redrawOn = setOf(
        ACTION_DUE,
        AlarmManager.ACTION_NEXT_ALARM_CLOCK_CHANGED,
        Intent.ACTION_TIME_CHANGED,
        Intent.ACTION_TIMEZONE_CHANGED,
        Intent.ACTION_LOCALE_CHANGED
    )

    // The calendar is watched for it as for the Calendar widget.
    override fun onEnabled(context: Context) = CalendarWidgetJob.schedule(context)

    override fun onUpdate(context: Context, manager: AppWidgetManager, appWidgetIds: IntArray) {
        super.onUpdate(context, manager, appWidgetIds)
        CalendarWidgetJob.schedule(context)
    }

    override fun onDisabled(context: Context) {
        val calendars = ComponentName(context, CalendarWidgetProvider::class.java)
        val none = AppWidgetManager.getInstance(context).getAppWidgetIds(calendars).isEmpty()
        if (none) CalendarWidgetJob.cancel(context)
        // Nebula: what is playing is no longer asked for, if no Media widget is left.
        MediaWatch.release(context)
    }

    override fun deleted(context: Context, widgetIds: IntArray) =
        OwnViews.unwake(context, GlanceWidgetProvider::class.java, ACTION_DUE, widgetIds)

    companion object {

        private const val ACTION_DUE = "com.jwlei.nebula.widget.GLANCE_DUE"
        private const val REQUEST_DATE = 31

        fun draw(context: Context, manager: AppWidgetManager, widgetId: Int) {
            MediaWatch.ensure(context)
            val settings = OwnSettings.glance.of(context, widgetId)
            val now = System.currentTimeMillis()
            val battery = BatteryWidgetProvider.Level.now(context)
            val playing = MediaWatch.now?.takeIf { it.playing }
            val inputs = Glance.Inputs(
                nowMs = now,
                events = if (settings.events) CalendarEvents.upcoming(context, now) else emptyList(),
                alarmAtMs = context.getSystemService(AlarmManager::class.java)?.nextAlarmClock?.triggerTime,
                playing = playing != null,
                batteryLevel = battery.percent,
                charging = battery.charging
            )
            val line = Glance.pick(inputs, settings)

            val views = RemoteViews(context.packageName, R.layout.widget_glance)
            val text = OwnViews.ground(context, views, R.id.widgetGlanceRoot, settings.panel, widgetId)
            val gravity = when (settings.align) {
                GlanceSettings.Align.START -> Gravity.START or Gravity.CENTER_VERTICAL
                GlanceSettings.Align.CENTER -> Gravity.CENTER
                GlanceSettings.Align.END -> Gravity.END or Gravity.CENTER_VERTICAL
            }
            views.setInt(R.id.widgetGlanceRoot, "setGravity", gravity)
            val pattern = DateFormat.getBestDateTimePattern(Locale.getDefault(), "EEEEMMMMd")
            views.setCharSequence(R.id.widgetGlanceDate, "setFormat12Hour", pattern)
            views.setCharSequence(R.id.widgetGlanceDate, "setFormat24Hour", pattern)
            views.setTextColor(R.id.widgetGlanceDate, text.main)
            views.setOnClickPendingIntent(R.id.widgetGlanceDate, WidgetIntents.calendarToday(context, REQUEST_DATE))

            OwnViews.show(views, R.id.widgetGlanceRow, line != null)
            if (line != null) {
                views.setTextViewText(R.id.widgetGlanceLine, say(context, line, inputs, playing))
                views.setTextColor(R.id.widgetGlanceLine, text.secondary)
                // Nebula: the icon in the line's colour, not a fixed pale one a light panel hides.
                views.setImageViewResource(R.id.widgetGlanceIcon, icon(line.kind))
                views.setInt(R.id.widgetGlanceIcon, "setColorFilter", text.secondary)
                views.setOnClickPendingIntent(R.id.widgetGlanceRow, open(context, widgetId, line, playing))
            }
            manager.updateAppWidget(widgetId, views)
            Glance.wakeAt(line, now, ZoneId.systemDefault())?.let {
                OwnViews.wake(context, GlanceWidgetProvider::class.java, ACTION_DUE, widgetId, it)
            }
        }

        private fun say(context: Context, line: Glance.Line, inputs: Glance.Inputs, playing: MediaWatch.Now?): String =
            when (line.kind) {
                Glance.Kind.BATTERY_LOW -> context.getString(R.string.widget_glance_battery_low, inputs.batteryLevel)
                Glance.Kind.CHARGING -> context.getString(R.string.widget_glance_charging, inputs.batteryLevel)
                Glance.Kind.MEDIA -> listOfNotNull(playing?.title, playing?.artist).filter { it.isNotBlank() }
                    .joinToString(context.getString(R.string.widget_glance_between))
                Glance.Kind.ALARM -> {
                    val skeleton = if (DateFormat.is24HourFormat(context)) "EEEHHmm" else "EEEhmma"
                    val pattern = DateFormat.getBestDateTimePattern(Locale.getDefault(), skeleton)
                    DateFormat.format(pattern, line.untilMs ?: inputs.nowMs).toString()
                }
                Glance.Kind.EVENT -> line.event?.let { eventText(context, it, inputs.nowMs) }.orEmpty()
            }

        // Its title, and for a timed one its time. Nebula: with "Tomorrow"
        // before it when it is not today's, as late in the evening the line
        // already shows the morning's first event.
        private fun eventText(context: Context, event: CalendarEvents.Event, nowMs: Long): String {
            val title = event.title.ifBlank { context.getString(R.string.widget_glance_event) }
            if (event.allDay) return title
            val range = com.supernova.launcher.AppFormat.timeRange(context, event.beginMs, event.endMs)
            val later = WidgetTimes.daysAhead(nowMs, event.beginMs, ZoneId.systemDefault()) > 0
            val time = if (later) {
                context.getString(R.string.widget_event_when, context.getString(R.string.widget_tomorrow), range)
            } else {
                range
            }
            return listOf(title, time).joinToString(context.getString(R.string.widget_glance_between))
        }

        private fun icon(kind: Glance.Kind): Int = when (kind) {
            Glance.Kind.BATTERY_LOW, Glance.Kind.CHARGING -> R.drawable.ic_widget_battery
            Glance.Kind.MEDIA -> R.drawable.ic_widget_music
            Glance.Kind.ALARM -> R.drawable.ic_widget_alarm
            Glance.Kind.EVENT -> R.drawable.ic_widget_event
        }

        // Nebula: what opens another app goes through its lock (WidgetIntents.opens).
        private fun open(context: Context, widgetId: Int, line: Glance.Line, playing: MediaWatch.Now?): PendingIntent =
            when (line.kind) {
                Glance.Kind.BATTERY_LOW, Glance.Kind.CHARGING ->
                    WidgetIntents.opens(context, "glance/$widgetId", Intent(Intent.ACTION_POWER_USAGE_SUMMARY))
                Glance.Kind.ALARM -> WidgetIntents.nextAlarm(context, "glance/$widgetId")
                Glance.Kind.MEDIA -> playing?.open?.let { WidgetIntents.sends(context, "glance/$widgetId", it) }
                    ?: WidgetIntents.calendarToday(context, REQUEST_DATE)
                // Its own action per widget, so two widgets' taps stay two.
                Glance.Kind.EVENT -> line.event?.let { event ->
                    val tap = WidgetTapActivity.event(context).putExtras(WidgetTapActivity.eventRow(event))
                    tap.data = "nebula-glance://$widgetId".toUri()
                    OwnViews.activity(context, widgetId, tap)
                } ?: WidgetIntents.calendarToday(context, REQUEST_DATE)
            }
    }
}
