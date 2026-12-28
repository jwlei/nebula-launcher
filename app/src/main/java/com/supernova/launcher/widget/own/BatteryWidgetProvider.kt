package com.supernova.launcher.widget.own

import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.util.TypedValue
import android.view.View
import android.widget.RemoteViews
import com.supernova.launcher.R
import com.supernova.launcher.widget.WidgetIntents

// Nebula: the Battery widget: the phone's level as a ring, a bar or the
// number alone, and how long charging has left. A tap opens the phone's
// battery settings.
class BatteryWidgetProvider : OwnWidgetProvider(OwnWidget.BATTERY) {

    override val redrawOn = setOf(ACTION_AGAIN)

    override fun deleted(context: Context, widgetIds: IntArray) =
        OwnViews.unwake(context, BatteryWidgetProvider::class.java, ACTION_AGAIN, widgetIds)

    // The phone's battery now, asked of the system: no broadcast to wait for
    // (the battery's last one is kept by Android, for anyone to read).
    class Level(val percent: Int, val charging: Boolean, val leftMs: Long?) {
        val low: Boolean get() = !charging && percent in 0..Glance.LOW_LEVEL
        val full: Boolean get() = charging && percent >= Glance.FULL_LEVEL

        companion object {
            fun now(context: Context): Level {
                val manager = context.getSystemService(BatteryManager::class.java)
                val percent = manager?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY) ?: UNKNOWN
                val left = manager?.computeChargeTimeRemaining()?.takeIf { it > 0 }
                val last = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
                return Level(percent.coerceIn(UNKNOWN, Glance.FULL_LEVEL), last != null && charging(last), left)
            }

            // Whether a battery broadcast (ACTION_BATTERY_CHANGED) says it
            // charges. Not BatteryManager.isCharging: that waits for the level
            // to be going up, which can be a while after the charger went in.
            fun charging(battery: Intent): Boolean = charging(
                status = battery.getIntExtra(BatteryManager.EXTRA_STATUS, BatteryManager.BATTERY_STATUS_UNKNOWN),
                plugged = battery.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) != 0,
                percent = battery.getIntExtra(BatteryManager.EXTRA_LEVEL, UNKNOWN)
            )

            // A full battery on the charger counts, whatever its status: some
            // phones say "not charging" there.
            fun charging(status: Int, plugged: Boolean, percent: Int): Boolean {
                val said = status == BatteryManager.BATTERY_STATUS_CHARGING ||
                    status == BatteryManager.BATTERY_STATUS_FULL
                return plugged && (said || percent >= Glance.FULL_LEVEL)
            }

            private const val UNKNOWN = -1
        }
    }

    companion object {

        fun draw(context: Context, manager: AppWidgetManager, widgetId: Int) {
            val settings = OwnSettings.battery.of(context, widgetId)
            val size = OwnViews.size(context, manager, widgetId)
            val level = Level.now(context)
            val views = RemoteViews(context.packageName, R.layout.widget_battery)
            val text = OwnViews.ground(context, views, R.id.widgetBatteryRoot, settings.panel, widgetId)
            val density = context.resources.displayMetrics.density
            val color = when {
                level.low -> context.getColor(R.color.widgetBatteryLow)
                level.charging -> context.getColor(R.color.widgetBatteryCharging)
                else -> text.main
            }
            val ink = WidgetBitmaps.Ink(color, WidgetBitmaps.faded(text.main, TRACK_ALPHA))
            val percent = context.getString(R.string.opacity_percent, level.percent.coerceAtLeast(0))
            val status = status(context, level).takeIf { settings.detail }.orEmpty()

            val ring = settings.style == BatterySettings.Style.RING
            OwnViews.show(views, R.id.widgetBatteryRing, ring)
            OwnViews.show(views, R.id.widgetBatteryRows, !ring)
            if (ring) {
                val sideDp = minOf(size.widthDp, size.heightDp) - RING_INSET_DP
                val side = (sideDp * density).toInt().coerceIn(RING_MIN_PX, RING_MAX_PX)
                val picture = WidgetBitmaps.ring(side, level.percent, ink)
                views.setImageViewBitmap(R.id.widgetBatteryRingArt, picture)
                views.setTextViewText(R.id.widgetBatteryRingLevel, percent)
                views.setTextColor(R.id.widgetBatteryRingLevel, text.main)
                val sp = (sideDp * RING_TEXT).coerceIn(RING_TEXT_MIN_SP, RING_TEXT_MAX_SP)
                views.setTextViewTextSize(R.id.widgetBatteryRingLevel, TypedValue.COMPLEX_UNIT_SP, sp)
                // The status only where the ring has room for a second line.
                val roomy = status.isNotEmpty() && sideDp >= RING_STATUS_FROM_DP
                views.setTextViewText(R.id.widgetBatteryRingStatus, status)
                views.setTextColor(R.id.widgetBatteryRingStatus, text.secondary)
                OwnViews.show(views, R.id.widgetBatteryRingStatus, roomy)
            } else {
                views.setTextViewText(R.id.widgetBatteryLevel, percent)
                views.setTextColor(R.id.widgetBatteryLevel, text.main)
                views.setTextViewText(R.id.widgetBatteryStatus, status)
                views.setTextColor(R.id.widgetBatteryStatus, text.secondary)
                OwnViews.show(views, R.id.widgetBatteryStatus, status.isNotEmpty())
                val bar = settings.style == BatterySettings.Style.BAR
                OwnViews.show(views, R.id.widgetBatteryBar, bar)
                if (bar) {
                    val width = ((size.widthDp - BAR_INSET_DP) * density).toInt().coerceIn(1, BAR_MAX_PX)
                    val rtl = context.resources.configuration.layoutDirection == View.LAYOUT_DIRECTION_RTL
                    val picture = WidgetBitmaps.bar(width, (BAR_DP * density).toInt(), level.percent, ink, rtl)
                    views.setImageViewBitmap(R.id.widgetBatteryBar, picture)
                }
            }
            // Nebula: through the lock of the app it opens (WidgetIntents.opens).
            val open = WidgetIntents.opens(context, "battery/$widgetId", Intent(Intent.ACTION_POWER_USAGE_SUMMARY))
            views.setOnClickPendingIntent(R.id.widgetBatteryRoot, open)
            manager.updateAppWidget(widgetId, views)
            // Nebula: only a running app hears the level change (OwnWidgets.start).
            // In another launcher Nebula may not run, and looks this often.
            val next = WidgetTimes.nextLook(System.currentTimeMillis())
            OwnViews.wake(context, BatteryWidgetProvider::class.java, ACTION_AGAIN, widgetId, next)
        }

        // "Charging, 40 min left", "Charging", "Full", "Low battery" or nothing.
        fun status(context: Context, level: Level): String = when {
            level.full -> context.getString(R.string.widget_battery_full)
            level.charging && level.leftMs != null ->
                context.getString(R.string.widget_battery_charging_left, OwnViews.duration(context, level.leftMs))
            level.charging -> context.getString(R.string.widget_battery_charging)
            level.low -> context.getString(R.string.widget_battery_low)
            else -> ""
        }

        private const val ACTION_AGAIN = "com.jwlei.nebula.widget.BATTERY_AGAIN"
        private const val TRACK_ALPHA = 0.22f
        private const val RING_INSET_DP = 24
        private const val RING_MIN_PX = 48
        private const val RING_MAX_PX = 480
        private const val RING_TEXT = 0.2f
        private const val RING_TEXT_MIN_SP = 12f
        private const val RING_TEXT_MAX_SP = 44f
        private const val RING_STATUS_FROM_DP = 130
        private const val BAR_INSET_DP = 28
        private const val BAR_DP = 10
        private const val BAR_MAX_PX = 900
    }
}
