package com.supernova.launcher.ui

import android.content.Intent
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.button.MaterialButton
import com.supernova.launcher.R
import com.supernova.launcher.widget.CalendarEvents
import com.supernova.launcher.widget.CalendarPermissionActivity
import com.supernova.launcher.widget.own.BatterySettings
import com.supernova.launcher.widget.own.GlanceSettings
import com.supernova.launcher.widget.own.MediaSettings
import com.supernova.launcher.widget.own.OwnSettings
import com.supernova.launcher.widget.own.OwnWidget
import com.supernova.launcher.widget.own.PhotoPickActivity
import com.supernova.launcher.widget.own.PhotoSettings
import com.supernova.launcher.widget.own.ScreenTimeSettings
import com.supernova.launcher.widget.own.SettingsOf

// Nebula: the sections of the Style screen for Nebula's own widgets
// (widget/own): each one's settings, stored and the widget drawn again with
// every change, which the screen's preview shows; Back stores what it had.
object OwnWidgetSections {

    // The section for that widget, null for one that isn't Nebula's own.
    fun of(activity: AppCompatActivity, provider: String?, widgetId: Int): StyleSection? =
        when (OwnWidget.of(activity, provider)) {
            OwnWidget.MEDIA -> media(activity, widgetId)
            OwnWidget.BATTERY -> battery(activity, widgetId)
            OwnWidget.GLANCE -> glance(activity, widgetId)
            OwnWidget.PHOTO -> photo(activity, widgetId)
            OwnWidget.SCREEN_TIME -> screenTime(activity, widgetId)
            null -> null
        }

    // One widget's settings while its Style screen is open.
    private class Held<T>(
        private val activity: AppCompatActivity,
        private val widgetId: Int,
        private val kind: OwnWidget,
        private val store: SettingsOf<T>,
        private val default: T
    ) {
        val original: T = store.of(activity, widgetId)
        var value: T = original
            private set

        fun set(next: T) {
            value = next
            store.save(activity, widgetId, next)
            kind.redraw(activity, widgetId)
        }

        fun section(title: Int, rows: (DialogRows) -> Unit) = object : StyleSection {
            override val title: CharSequence = activity.getString(title)
            override fun addRows(rows: DialogRows) = rows(rows)
            override fun reset() = set(default)
            override fun cancel() = set(original)
        }
    }

    private fun media(activity: AppCompatActivity, widgetId: Int): StyleSection {
        val held = Held(activity, widgetId, OwnWidget.MEDIA, OwnSettings.media, MediaSettings())
        return held.section(R.string.widget_media_title) { rows ->
            rows.addChoice(
                R.string.widget_media_art,
                listOf(
                    MediaSettings.Art.THUMBNAIL to R.string.widget_media_art_thumbnail,
                    MediaSettings.Art.BACKGROUND to R.string.widget_media_art_background,
                    MediaSettings.Art.HIDDEN to R.string.widget_media_art_hidden
                ),
                held.value.art
            ) { held.set(held.value.copy(art = it)) }
            rows.addSwitch(R.string.widget_media_skip, held.value.skip) { held.set(held.value.copy(skip = it)) }
            rows.addSwitch(R.string.widget_panel, held.value.panel) { held.set(held.value.copy(panel = it)) }
        }
    }

    private fun battery(activity: AppCompatActivity, widgetId: Int): StyleSection {
        val held = Held(activity, widgetId, OwnWidget.BATTERY, OwnSettings.battery, BatterySettings())
        return held.section(R.string.widget_battery_title) { rows ->
            rows.addChoice(
                R.string.widget_battery_style,
                listOf(
                    BatterySettings.Style.RING to R.string.widget_battery_ring,
                    BatterySettings.Style.BAR to R.string.widget_battery_bar,
                    BatterySettings.Style.NUMBER to R.string.widget_battery_number
                ),
                held.value.style
            ) { held.set(held.value.copy(style = it)) }
            rows.addSwitch(R.string.widget_battery_detail, held.value.detail) { held.set(held.value.copy(detail = it)) }
            rows.addSwitch(R.string.widget_panel, held.value.panel) { held.set(held.value.copy(panel = it)) }
        }
    }

    private fun glance(activity: AppCompatActivity, widgetId: Int): StyleSection {
        val held = Held(activity, widgetId, OwnWidget.GLANCE, OwnSettings.glance, GlanceSettings())
        return held.section(R.string.widget_glance_title) { rows ->
            rows.addChoice(
                R.string.clock_align,
                listOf(
                    GlanceSettings.Align.START to R.string.clock_align_start,
                    GlanceSettings.Align.CENTER to R.string.clock_align_center,
                    GlanceSettings.Align.END to R.string.clock_align_end
                ),
                held.value.align
            ) { held.set(held.value.copy(align = it)) }
            rows.addSwitch(R.string.widget_glance_events, held.value.events) { on ->
                held.set(held.value.copy(events = on))
                // Events need the calendar: asked for here, as the Calendar
                // widget asks from its own tap.
                if (on && !CalendarEvents.granted(activity)) {
                    activity.startActivity(Intent(activity, CalendarPermissionActivity::class.java))
                }
            }
            rows.addSwitch(R.string.widget_glance_alarm, held.value.alarm) { held.set(held.value.copy(alarm = it)) }
            rows.addSwitch(R.string.widget_glance_media, held.value.media) { held.set(held.value.copy(media = it)) }
            rows.addSwitch(R.string.widget_glance_battery, held.value.battery) {
                held.set(held.value.copy(battery = it))
            }
            rows.addSwitch(R.string.widget_panel, held.value.panel) { held.set(held.value.copy(panel = it)) }
        }
    }

    private fun photo(activity: AppCompatActivity, widgetId: Int): StyleSection {
        val held = Held(activity, widgetId, OwnWidget.PHOTO, OwnSettings.photo, PhotoSettings())
        return held.section(R.string.widget_photo_title) { rows ->
            rows.addView(MaterialButton(activity).apply {
                setText(R.string.widget_photo_pick)
                setOnClickListener { activity.startActivity(PhotoPickActivity.intent(activity, widgetId)) }
            })
            rows.addChoice(
                R.string.widget_photo_shape,
                listOf(
                    PhotoSettings.Shape.ROUNDED to R.string.widget_photo_rounded,
                    PhotoSettings.Shape.SQUARE to R.string.widget_photo_square,
                    PhotoSettings.Shape.CIRCLE to R.string.widget_photo_circle
                ),
                held.value.shape
            ) { held.set(held.value.copy(shape = it)) }
            rows.addChoice(
                R.string.widget_photo_every,
                listOf(
                    PhotoSettings.Every.NEVER to R.string.widget_photo_every_never,
                    PhotoSettings.Every.HALF_HOUR to R.string.widget_photo_every_half_hour,
                    PhotoSettings.Every.HOUR to R.string.widget_photo_every_hour,
                    PhotoSettings.Every.DAY to R.string.widget_photo_every_day
                ),
                held.value.every
            ) { held.set(held.value.copy(every = it)) }
            rows.addChoice(
                R.string.widget_photo_tap,
                listOf(
                    PhotoSettings.Tap.NEXT to R.string.widget_photo_tap_next,
                    PhotoSettings.Tap.CHOOSE to R.string.widget_photo_tap_choose,
                    PhotoSettings.Tap.NOTHING to R.string.widget_photo_tap_nothing
                ),
                held.value.tap
            ) { held.set(held.value.copy(tap = it)) }
        }
    }

    private fun screenTime(activity: AppCompatActivity, widgetId: Int): StyleSection {
        val held = Held(activity, widgetId, OwnWidget.SCREEN_TIME, OwnSettings.screenTime, ScreenTimeSettings())
        return held.section(R.string.widget_screen_time_title) { rows ->
            rows.addSlider(
                SliderSpec(R.string.widget_screen_time_apps, 0..ScreenTimeSettings.MAX_APPS, 1) { it.toString() },
                held.value.apps
            ) { held.set(held.value.copy(apps = it)) }
            rows.addSwitch(R.string.widget_panel, held.value.panel) { held.set(held.value.copy(panel = it)) }
        }
    }
}
