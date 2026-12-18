package com.supernova.launcher.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.provider.AlarmClock
import android.text.format.DateFormat
import android.util.TypedValue
import android.widget.RemoteViews
import com.supernova.launcher.R
import java.util.Locale

// Nebula: the Clock widget: the time, the date, and the next alarm when one
// is set. The time and date are TextClocks, which the host keeps ticking;
// this only sets the date's pattern (its style, in the language), the alarm
// line, the text sizes for the widget's size and the taps. A tap on the time
// opens the clock app's alarms, one on the date the calendar.
class ClockWidgetProvider : AppWidgetProvider() {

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

    // The next alarm changed, or the clock, its zone or the language: every
    // Clock widget again. (These broadcasts may reach a manifest receiver.)
    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action in REFRESH_ON) updateAll(context)
    }

    companion object {

        private val REFRESH_ON = setOf(
            AlarmManager.ACTION_NEXT_ALARM_CLOCK_CHANGED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_LOCALE_CHANGED
        )

        // The time's size in dp for a widget this many dp tall and wide: it
        // fills about half the height, and four digits fit the width. In dp,
        // not sp: worked out from the widget's box, it must fit that box at
        // any font size.
        private const val TIME_OF_HEIGHT = 0.5f
        private const val TIME_OF_WIDTH = 0.28f
        private const val TIME_MIN_DP = 28f
        private const val TIME_MAX_DP = 200f
        private const val DATE_OF_TIME = 0.28f
        private const val DATE_MIN_DP = 12f

        fun updateAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            manager.getAppWidgetIds(ComponentName(context, ClockWidgetProvider::class.java))
                .forEach { update(context, manager, it) }
        }

        // As LauncherItem.widgetProvider holds it.
        fun component(context: Context): String =
            ComponentName(context, ClockWidgetProvider::class.java).flattenToString()

        // One widget again, as its style was just changed.
        fun update(context: Context, appWidgetId: Int) =
            update(context, AppWidgetManager.getInstance(context), appWidgetId)

        private fun update(context: Context, manager: AppWidgetManager, appWidgetId: Int) {
            val style = ClockStyles.of(context, appWidgetId)
            val views = RemoteViews(context.packageName, R.layout.widget_clock)
            val datePattern = datePattern(style.dateStyle)
            val shownDate = when (style.date) {
                ClockStyle.DatePlace.BELOW -> R.id.widgetClockDate
                ClockStyle.DatePlace.ABOVE -> R.id.widgetClockDateAbove
                ClockStyle.DatePlace.HIDDEN -> null
            }
            listOf(R.id.widgetClockDate, R.id.widgetClockDateAbove).forEach { date ->
                views.setCharSequence(date, "setFormat12Hour", datePattern)
                views.setCharSequence(date, "setFormat24Hour", datePattern)
                val visible = if (date == shownDate) android.view.View.VISIBLE else android.view.View.GONE
                views.setViewVisibility(date, visible)
            }
            views.setInt(R.id.widgetClockRoot, "setGravity", gravityOf(style.align))

            val options = manager.getAppWidgetOptions(appWidgetId)
            val height = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT).takeIf { it > 0 } ?: DEFAULT_DP
            val width = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH).takeIf { it > 0 } ?: DEFAULT_DP
            val fit = minOf(height * TIME_OF_HEIGHT, width * TIME_OF_WIDTH)
            val time = (fit * style.size / ClockStyle.FIT_SIZE).coerceIn(TIME_MIN_DP, TIME_MAX_DP)
            views.setTextViewTextSize(R.id.widgetClockTime, TypedValue.COMPLEX_UNIT_DIP, time)
            val dateDp = (fit * DATE_OF_TIME).coerceAtLeast(DATE_MIN_DP)
            views.setTextViewTextSize(R.id.widgetClockDate, TypedValue.COMPLEX_UNIT_DIP, dateDp)
            views.setTextViewTextSize(R.id.widgetClockDateAbove, TypedValue.COMPLEX_UNIT_DIP, dateDp)

            val alarm = nextAlarm(context)?.takeIf { style.showAlarm }
            views.setTextViewText(R.id.widgetClockAlarm, alarm.orEmpty())
            val alarmShown = if (alarm == null) android.view.View.GONE else android.view.View.VISIBLE
            views.setViewVisibility(R.id.widgetClockAlarm, alarmShown)
            views.setTextViewCompoundDrawablesRelative(R.id.widgetClockAlarm, R.drawable.ic_widget_alarm, 0, 0, 0)

            val text = WidgetTheme.onWallpaper(context)
            // Nebula: the look's text colour, as ClockDecor puts it on.
            val main = ClockDecor.textColor(context, appWidgetId, text.main, style.opacity)
            views.setTextColor(R.id.widgetClockTime, main)
            views.setTextColor(R.id.widgetClockDate, main)
            views.setTextColor(R.id.widgetClockDateAbove, main)
            views.setTextColor(
                R.id.widgetClockAlarm, ClockDecor.textColor(context, appWidgetId, text.secondary, style.opacity)
            )

            val alarms = WidgetIntents.opens(context, "clock/alarms", Intent(AlarmClock.ACTION_SHOW_ALARMS))
            views.setOnClickPendingIntent(R.id.widgetClockTime, alarms)
            views.setOnClickPendingIntent(R.id.widgetClockAlarm, WidgetIntents.nextAlarm(context, "clock/next-alarm"))
            val calendar = WidgetIntents.calendarToday(context, REQUEST_CALENDAR)
            views.setOnClickPendingIntent(R.id.widgetClockDate, calendar)
            views.setOnClickPendingIntent(R.id.widgetClockDateAbove, calendar)
            manager.updateAppWidget(appWidgetId, views)
        }

        // The date's pattern for `dateStyle` in the phone's language: the
        // widget's TextClocks and the Style screen's examples both read it.
        fun datePattern(dateStyle: ClockStyle.DateStyle): String =
            DateFormat.getBestDateTimePattern(Locale.getDefault(), dateStyle.skeleton)

        private fun gravityOf(align: ClockStyle.Align): Int = when (align) {
            ClockStyle.Align.START -> android.view.Gravity.START or android.view.Gravity.CENTER_VERTICAL
            ClockStyle.Align.CENTER -> android.view.Gravity.CENTER
            ClockStyle.Align.END -> android.view.Gravity.END or android.view.Gravity.CENTER_VERTICAL
        }

        // "Wed 07:30" for the next alarm the system knows of, in the
        // phone's 12 or 24 hour clock; null with none set.
        private fun nextAlarm(context: Context): String? {
            val next = context.getSystemService(AlarmManager::class.java)?.nextAlarmClock ?: return null
            val skeleton = if (DateFormat.is24HourFormat(context)) "EEEHHmm" else "EEEhmma"
            val pattern = DateFormat.getBestDateTimePattern(Locale.getDefault(), skeleton)
            return DateFormat.format(pattern, next.triggerTime).toString()
        }

        private const val DEFAULT_DP = 110
        private const val REQUEST_CALENDAR = 2
    }
}

// Nebula: the taps the Clock and Calendar widgets hand the host, as
// PendingIntents that open another app.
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
