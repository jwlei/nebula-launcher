package com.supernova.launcher.widget.own

import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.widget.RemoteViews
import com.supernova.launcher.R
import com.supernova.launcher.widget.WidgetIntents
import java.time.ZoneId

// Nebula: the Screen time widget: today's time in apps and the apps it went
// to (ScreenTime), which needs usage access; without it the widget asks. A
// tap counts again.
class ScreenTimeWidgetProvider : OwnWidgetProvider(OwnWidget.SCREEN_TIME) {

    override val redrawOn =
        setOf(ACTION_AGAIN, ACTION_MIDNIGHT, Intent.ACTION_TIME_CHANGED, Intent.ACTION_TIMEZONE_CHANGED)

    override fun deleted(context: Context, widgetIds: IntArray) =
        OwnViews.unwake(context, ScreenTimeWidgetProvider::class.java, ACTION_MIDNIGHT, widgetIds)

    companion object {

        private const val ACTION_AGAIN = "com.jwlei.nebula.widget.SCREEN_TIME_AGAIN"
        // Nebula: today's count starts over at midnight, whether or not
        // anyone comes back to the home screen then.
        private const val ACTION_MIDNIGHT = "com.jwlei.nebula.widget.SCREEN_TIME_MIDNIGHT"
        // The heading and the total, and each app's row under them.
        private const val HEAD_DP = 84
        private const val ROW_DP = 21

        private val ROWS = listOf(
            R.id.widgetScreenTimeRow1, R.id.widgetScreenTimeRow2, R.id.widgetScreenTimeRow3,
            R.id.widgetScreenTimeRow4, R.id.widgetScreenTimeRow5
        )
        private val NAMES = listOf(
            R.id.widgetScreenTimeApp1, R.id.widgetScreenTimeApp2, R.id.widgetScreenTimeApp3,
            R.id.widgetScreenTimeApp4, R.id.widgetScreenTimeApp5
        )
        private val TIMES = listOf(
            R.id.widgetScreenTimeTime1, R.id.widgetScreenTimeTime2, R.id.widgetScreenTimeTime3,
            R.id.widgetScreenTimeTime4, R.id.widgetScreenTimeTime5
        )

        fun draw(context: Context, manager: AppWidgetManager, widgetId: Int) {
            val settings = OwnSettings.screenTime.of(context, widgetId)
            val size = OwnViews.size(manager, widgetId)
            val views = RemoteViews(context.packageName, R.layout.widget_screen_time)
            val text = OwnViews.ground(context, views, R.id.widgetScreenTimeRoot, settings.panel, widgetId)
            views.setTextColor(R.id.widgetScreenTimeLabel, text.secondary)
            views.setTextColor(R.id.widgetScreenTimeTotal, text.main)
            views.setTextColor(R.id.widgetScreenTimeAsk, text.main)

            val granted = ScreenTime.granted(context)
            OwnViews.show(views, R.id.widgetScreenTimeTotal, granted)
            OwnViews.show(views, R.id.widgetScreenTimeAsk, !granted)
            val apps = if (granted) ScreenTime.today(context) else emptyList()
            views.setTextViewText(R.id.widgetScreenTimeTotal, duration(context, apps.sumOf { it.second }))
            val fit = ((size.heightDp - HEAD_DP) / ROW_DP).coerceAtLeast(0)
            // The total counts a private app's time; no row names it.
            val private = com.supernova.launcher.ui.PrivateApps.packages(context)
            val listed = apps.filterNot { it.first in private }.take(minOf(settings.apps, fit))
            ROWS.forEachIndexed { index, row ->
                val app = listed.getOrNull(index)
                OwnViews.show(views, row, app != null)
                if (app != null) {
                    views.setTextViewText(NAMES[index], label(context, app.first))
                    views.setTextColor(NAMES[index], text.main)
                    views.setTextViewText(TIMES[index], duration(context, app.second))
                    views.setTextColor(TIMES[index], text.secondary)
                }
            }
            val tap = if (granted) {
                OwnViews.broadcast(context, ScreenTimeWidgetProvider::class.java, ACTION_AGAIN, widgetId)
            } else {
                WidgetIntents.opens(context, "screen-time/$widgetId", Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
            }
            views.setOnClickPendingIntent(R.id.widgetScreenTimeRoot, tap)
            manager.updateAppWidget(widgetId, views)
            val midnight = WidgetTimes.nextMidnight(System.currentTimeMillis(), ZoneId.systemDefault())
            OwnViews.wake(context, ScreenTimeWidgetProvider::class.java, ACTION_MIDNIGHT, widgetId, midnight)
        }

        private fun label(context: Context, packageName: String): CharSequence = runCatching {
            val manager = context.packageManager
            manager.getApplicationLabel(manager.getApplicationInfo(packageName, 0))
        }.getOrDefault(packageName)

        fun duration(context: Context, ms: Long): String {
            val (hours, minutes) = ScreenTime.hoursAndMinutes(ms)
            return if (hours > 0) {
                context.getString(R.string.widget_duration_h_min, hours, minutes)
            } else {
                context.getString(R.string.widget_duration_min, minutes)
            }
        }
    }
}
