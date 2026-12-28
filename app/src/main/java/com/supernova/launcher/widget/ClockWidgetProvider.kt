package com.supernova.launcher.widget

import android.app.AlarmManager
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.provider.AlarmClock
import android.util.TypedValue
import android.view.View
import android.widget.RemoteViews
import com.supernova.launcher.R

// Nebula: the Clock widget: the time, the date, and the next alarm when one
// is set. The time and date are TextClocks, which the host keeps ticking;
// this only sets the date's pattern (its style, in the language), the alarm
// line, the text sizes for the widget's size and the taps. A tap on the time
// opens the clock app's alarms, one on the date the calendar. Open for the
// Clock line (ClockLineWidgetProvider), the same Clock in one row.
open class ClockWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, manager: AppWidgetManager, appWidgetIds: IntArray) {
        appWidgetIds.forEach { update(context, manager, it) }
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) = ClockStyles.remove(context, appWidgetIds)

    override fun onAppWidgetOptionsChanged(
        context: Context,
        manager: AppWidgetManager,
        appWidgetId: Int,
        options: Bundle
    ) = update(context, manager, appWidgetId)

    // On a REFRESH_ON broadcast: every Clock widget of this receiver again
    // (each kind hears them itself). They may reach a manifest receiver.
    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action in REFRESH_ON) updateKind(context, javaClass)
    }

    companion object {

        private val REFRESH_ON = setOf(
            AlarmManager.ACTION_NEXT_ALARM_CLOCK_CHANGED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_LOCALE_CHANGED
        )

        // Nebula: the Clock's receivers, each with the style a widget of it
        // starts with.
        private val KINDS = mapOf(
            ClockWidgetProvider::class.java to ClockStyle(),
            ClockLineWidgetProvider::class.java to ClockStyle.LINE
        )

        fun updateAll(context: Context) = KINDS.keys.forEach { updateKind(context, it) }

        private fun updateKind(context: Context, kind: Class<*>) {
            val manager = AppWidgetManager.getInstance(context)
            manager.getAppWidgetIds(ComponentName(context, kind)).forEach { update(context, manager, it) }
        }

        // Nebula: the style a Clock of this provider (as
        // LauncherItem.widgetProvider holds it) starts with, which Default
        // goes back to; null for any other widget.
        fun defaultStyle(context: Context, provider: String?): ClockStyle? =
            KINDS.entries.firstOrNull { ComponentName(context, it.key).flattenToString() == provider }?.value

        fun isClock(className: String): Boolean = KINDS.keys.any { it.name == className }

        // One widget again, as its style was just changed.
        fun update(context: Context, appWidgetId: Int) =
            update(context, AppWidgetManager.getInstance(context), appWidgetId)

        private fun update(context: Context, manager: AppWidgetManager, appWidgetId: Int) {
            val style = ClockStyles.of(context, appWidgetId)
            val kind = ClockLayouts.kind(style)
            val views = RemoteViews(context.packageName, ClockViews.layout(kind))
            val dates = ClockViews.dates(kind)
            val shownDate = ClockLayouts.shownDate(style)
            dates.forEach { (slot, date) ->
                WidgetDates.show(views, date, style.dateStyle.skeleton)
                views.setViewVisibility(date, if (slot == shownDate) View.VISIBLE else View.GONE)
            }
            if (kind == ClockLayouts.Kind.STACKED) {
                views.setInt(R.id.widgetClockRoot, "setGravity", ClockViews.gravityOf(style.align))
            }

            val options = manager.getAppWidgetOptions(appWidgetId)
            val room = HostedBox.room(context, appWidgetId)
            val toldHeight = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT)
            val toldWidth = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH)
            val height = HostedBox.inside(toldHeight, room.downDp) ?: DEFAULT_DP
            val width = HostedBox.inside(toldWidth, room.acrossDp) ?: DEFAULT_DP
            val sizes = ClockLayouts.sizes(kind, width, height, style.size)
            views.setTextViewTextSize(R.id.widgetClockTime, TypedValue.COMPLEX_UNIT_DIP, sizes.timeDp)
            dates.values.forEach { views.setTextViewTextSize(it, TypedValue.COMPLEX_UNIT_DIP, sizes.dateDp) }
            // Nebula: in a line the alarm is as large as the date beside it.
            if (kind != ClockLayouts.Kind.STACKED) {
                views.setTextViewTextSize(R.id.widgetClockAlarm, TypedValue.COMPLEX_UNIT_DIP, sizes.dateDp)
            }

            val alarm = nextAlarm(context)?.takeIf { style.showAlarm }
            views.setTextViewText(R.id.widgetClockAlarm, alarm.orEmpty())
            views.setViewVisibility(R.id.widgetClockAlarm, if (alarm == null) View.GONE else View.VISIBLE)
            views.setTextViewCompoundDrawablesRelative(R.id.widgetClockAlarm, R.drawable.ic_widget_alarm, 0, 0, 0)

            ClockViews.colour(context, views, appWidgetId, style.opacity, dates.values)
            ClockViews.taps(context, views, dates.values)
            manager.updateAppWidget(appWidgetId, views)
        }

        // The date's pattern for `dateStyle` as the widget shows it, for the
        // widget page's examples.
        fun datePattern(dateStyle: ClockStyle.DateStyle): String = WidgetDates.pattern(dateStyle.skeleton)

        private fun nextAlarm(context: Context): String? =
            context.getSystemService(AlarmManager::class.java)?.nextAlarmClock
                ?.let { WidgetDates.alarm(context, it.triggerTime) }

        private const val DEFAULT_DP = 110
    }
}

// Nebula: what the Clock's views are beyond their text sizes: the layout a
// kind draws and its date views, the colours and the taps.
private object ClockViews {

    fun layout(kind: ClockLayouts.Kind): Int = LAYOUTS.getValue(kind)

    // The date views in the kind's layout, by slot.
    fun dates(kind: ClockLayouts.Kind): Map<ClockLayouts.DateSlot, Int> =
        DATES.filterKeys { kind != ClockLayouts.Kind.LINE_CENTERED || it == ClockLayouts.DateSlot.AFTER }

    fun colour(context: Context, views: RemoteViews, widgetId: Int, opacity: Int, dates: Collection<Int>) {
        val text = WidgetTheme.onWallpaper(context)
        // Nebula: the look's text colour, as ClockDecor puts it on.
        val main = ClockDecor.textColor(context, widgetId, text.main, opacity)
        (dates + R.id.widgetClockTime).forEach { views.setTextColor(it, main) }
        views.setTextColor(R.id.widgetClockAlarm, ClockDecor.textColor(context, widgetId, text.secondary, opacity))
    }

    fun taps(context: Context, views: RemoteViews, dates: Collection<Int>) {
        val alarms = WidgetIntents.opens(context, "clock/alarms", Intent(AlarmClock.ACTION_SHOW_ALARMS))
        views.setOnClickPendingIntent(R.id.widgetClockTime, alarms)
        views.setOnClickPendingIntent(R.id.widgetClockAlarm, WidgetIntents.nextAlarm(context, "clock/next-alarm"))
        val calendar = WidgetIntents.calendarToday(context, REQUEST_CALENDAR)
        dates.forEach { views.setOnClickPendingIntent(it, calendar) }
    }

    fun gravityOf(align: ClockStyle.Align): Int = when (align) {
        ClockStyle.Align.START -> android.view.Gravity.START or android.view.Gravity.CENTER_VERTICAL
        ClockStyle.Align.CENTER -> android.view.Gravity.CENTER
        ClockStyle.Align.END -> android.view.Gravity.END or android.view.Gravity.CENTER_VERTICAL
    }

    private val LAYOUTS = mapOf(
        ClockLayouts.Kind.STACKED to R.layout.widget_clock,
        ClockLayouts.Kind.LINE to R.layout.widget_clock_line,
        ClockLayouts.Kind.LINE_CENTERED to R.layout.widget_clock_line_center
    )

    // Above or left of the time, below or right of it. The centered line
    // has the one after the time alone.
    private val DATES = mapOf(
        ClockLayouts.DateSlot.BEFORE to R.id.widgetClockDateAbove,
        ClockLayouts.DateSlot.AFTER to R.id.widgetClockDate
    )

    private const val REQUEST_CALENDAR = 2
}
