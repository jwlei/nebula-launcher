package com.supernova.launcher.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.view.View
import android.widget.RemoteViews
import com.supernova.launcher.R
import com.supernova.launcher.widget.own.OwnViews
import com.supernova.launcher.widget.own.WidgetTimes
import java.time.LocalDate
import java.time.ZoneId

// Nebula: the Calendar widget: today's date over the coming week's events
// (CalendarWidgetService lists them). It follows the calendar through
// CalendarWidgetJob, turns the day over at midnight and drops the events that
// are over each half hour with an alarm that never wakes the phone, and
// without calendar access shows a line that asks for it
// (CalendarPermissionActivity).
class CalendarWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, manager: AppWidgetManager, appWidgetIds: IntArray) {
        appWidgetIds.forEach { update(context, manager, it) }
        manager.notifyAppWidgetViewDataChanged(appWidgetIds, R.id.widgetCalendarList)
        CalendarWidgetJob.schedule(context)
        scheduleMidnight(context)
    }

    override fun onEnabled(context: Context) {
        CalendarWidgetJob.schedule(context)
        scheduleMidnight(context)
    }

    override fun onDisabled(context: Context) {
        // The calendar is still watched for an At a glance widget.
        if (!com.supernova.launcher.widget.own.OwnWidget.GLANCE.any(context)) CalendarWidgetJob.cancel(context)
        context.getSystemService(AlarmManager::class.java)?.cancel(midnightIntent(context))
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_MIDNIGHT || intent.action in REFRESH_ON) refreshAll(context)
        // Nebula: access may have been given in the phone's settings since.
        if (intent.action == ACTION_MIDNIGHT) CalendarWidgetJob.schedule(context)
    }

    companion object {

        private const val ACTION_MIDNIGHT = "com.jwlei.nebula.widget.CALENDAR_MIDNIGHT"
        private val REFRESH_ON =
            setOf(Intent.ACTION_TIME_CHANGED, Intent.ACTION_TIMEZONE_CHANGED, Intent.ACTION_LOCALE_CHANGED)
        private const val REQUEST_HEADER = 10
        private const val REQUEST_EVENT = 11
        private const val REQUEST_PERMISSION = 12
        private const val REQUEST_MIDNIGHT = 13

        private fun ids(context: Context): IntArray =
            AppWidgetManager.getInstance(context)
                .getAppWidgetIds(ComponentName(context, CalendarWidgetProvider::class.java))

        fun any(context: Context): Boolean = ids(context).isNotEmpty()

        // Every Calendar widget redrawn and its list read again: the
        // calendar changed, access was granted, or the day turned over.
        fun refreshAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = ids(context)
            if (ids.isEmpty()) return
            ids.forEach { update(context, manager, it) }
            manager.notifyAppWidgetViewDataChanged(ids, R.id.widgetCalendarList)
            scheduleMidnight(context)
        }

        // One widget again, its list too, as its text colour was changed.
        fun redraw(context: Context, appWidgetId: Int) {
            val manager = AppWidgetManager.getInstance(context)
            update(context, manager, appWidgetId)
            manager.notifyAppWidgetViewDataChanged(appWidgetId, R.id.widgetCalendarList)
        }

        private fun update(context: Context, manager: AppWidgetManager, appWidgetId: Int) {
            val views = RemoteViews(context.packageName, R.layout.widget_calendar)
            WidgetDates.show(views, R.id.widgetCalendarDate, "MMMMd")
            WidgetTheme.applyPanel(context, views, R.id.widgetCalendarRoot)
            val text = LookInk.on(context, appWidgetId, WidgetTheme.onPanel(context))
            views.setTextColor(R.id.widgetCalendarWeekday, text.secondary)
            views.setTextColor(R.id.widgetCalendarDate, text.main)
            views.setTextColor(R.id.widgetCalendarEmpty, text.secondary)
            views.setTextColor(R.id.widgetCalendarPermission, text.main)
            val header = WidgetIntents.calendarToday(context, REQUEST_HEADER)
            views.setOnClickPendingIntent(R.id.widgetCalendarHeader, header)

            val granted = CalendarEvents.granted(context)
            views.setViewVisibility(R.id.widgetCalendarPermission, if (granted) View.GONE else View.VISIBLE)
            views.setViewVisibility(R.id.widgetCalendarList, if (granted) View.VISIBLE else View.GONE)
            if (granted) {
                // A distinct data uri per widget, or the host would share one
                // list between them.
                val service = Intent(context, CalendarWidgetService::class.java)
                    .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                service.data = Uri.parse(service.toUri(Intent.URI_INTENT_SCHEME))
                views.setRemoteAdapter(R.id.widgetCalendarList, service)
                views.setEmptyView(R.id.widgetCalendarList, R.id.widgetCalendarEmpty)
                views.setPendingIntentTemplate(R.id.widgetCalendarList, eventTemplate(context))
            } else {
                views.setViewVisibility(R.id.widgetCalendarEmpty, View.GONE)
                val ask = Intent(context, CalendarPermissionActivity::class.java)
                val askTap = WidgetIntents.activity(context, REQUEST_PERMISSION, ask)
                views.setOnClickPendingIntent(R.id.widgetCalendarPermission, askTap)
            }
            manager.updateAppWidget(appWidgetId, views)
        }

        // Each event row fills in its own event (CalendarWidgetService), so
        // this one can be changed, and names WidgetTapActivity: Android 14
        // throws on a changeable one that names no component.
        private fun eventTemplate(context: Context): PendingIntent {
            val mutable = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) PendingIntent.FLAG_MUTABLE else 0
            return PendingIntent.getActivity(
                context, REQUEST_EVENT,
                WidgetTapActivity.event(context).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                PendingIntent.FLAG_UPDATE_CURRENT or mutable
            )
        }

        private fun midnightIntent(context: Context): PendingIntent = PendingIntent.getBroadcast(
            context, REQUEST_MIDNIGHT,
            Intent(context, CalendarWidgetProvider::class.java).setAction(ACTION_MIDNIGHT),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // A minute past midnight, give or take: "Today" and "Tomorrow" move
        // on. Nebula: or the half hour, if that is sooner (WidgetTimes). An
        // inexact alarm needs no permission.
        private fun scheduleMidnight(context: Context) {
            val zone = ZoneId.systemDefault()
            val midnight = LocalDate.now(zone).plusDays(1).atStartOfDay(zone).plusMinutes(1).toInstant().toEpochMilli()
            val next = WidgetTimes.nextLook(System.currentTimeMillis(), midnight)
            context.getSystemService(AlarmManager::class.java)
                ?.setWindow(AlarmManager.RTC, next, OwnViews.WAKE_WINDOW_MS, midnightIntent(context))
        }
    }
}
