package com.jwlei.nebula.ui.settings

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import androidx.annotation.StringRes
import com.jwlei.nebula.R
import com.jwlei.nebula.notification.SupernovaNotificationListener
import com.jwlei.nebula.ui.PermissionPrompts
import com.jwlei.nebula.widget.CalendarEvents
import com.jwlei.nebula.widget.CalendarPermissionActivity
import com.jwlei.nebula.widget.own.GlanceSettings

// Nebula: what At a glance needs access to for its lines, both on from the
// start: while one is on without its access, a row under its switch says so,
// and a tap asks. The widget itself shows only the date then, and nothing is
// asked for as it is placed.
internal class GlanceAccess(private val context: Context, private val actions: SettingsCatalogue.Actions) {

    enum class Need(
        @StringRes val title: Int,
        @StringRes val summary: Int,
        private val on: (GlanceSettings) -> Boolean
    ) {
        CALENDAR(R.string.widget_glance_needs_calendar, R.string.widget_glance_needs_calendar_summary, { it.events }),
        NOTIFICATIONS(
            R.string.feed_media_needs_access, R.string.widget_glance_needs_notifications_summary, { it.media }
        );

        fun missing(settings: GlanceSettings, granted: Boolean): Boolean = on(settings) && !granted
    }

    fun missing(need: Need, settings: GlanceSettings): Boolean = need.missing(settings, granted(need))

    // Looks as the catalogue's own rows for a missing access (warningRow).
    fun row(need: Need, settings: () -> GlanceSettings): SettingItem = SettingItem.Row(
        need.title,
        subtitle = { context.getString(need.summary) },
        onClick = { ask(need) },
        look = SettingItem.RowLook(icon = R.drawable.ic_settings_warn, warn = true),
        visibleIf = { missing(need, settings()) }
    )

    // The calendar's question is the Calendar widget's, which draws the
    // widgets again after it; once Android no longer shows it, App info opens
    // instead (askRuntime).
    fun ask(need: Need) {
        when (need) {
            Need.CALENDAR -> (context as? Activity)?.let { activity ->
                PermissionPrompts.askRuntime(activity, Manifest.permission.READ_CALENDAR) {
                    activity.startActivity(Intent(activity, CalendarPermissionActivity::class.java))
                }
            }
            Need.NOTIFICATIONS -> actions.openNotificationAccess()
        }
    }

    private fun granted(need: Need): Boolean = when (need) {
        Need.CALENDAR -> CalendarEvents.granted(context)
        Need.NOTIFICATIONS -> SupernovaNotificationListener.isEnabled(context)
    }
}
