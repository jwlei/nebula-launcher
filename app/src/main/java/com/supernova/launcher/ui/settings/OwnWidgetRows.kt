package com.supernova.launcher.ui.settings

import com.supernova.launcher.R
import com.supernova.launcher.widget.own.BatterySettings
import com.supernova.launcher.widget.own.GlanceSettings
import com.supernova.launcher.widget.own.MediaSettings
import com.supernova.launcher.widget.own.OwnSettings
import com.supernova.launcher.widget.own.OwnWidget
import com.supernova.launcher.widget.own.PhotoPickActivity
import com.supernova.launcher.widget.own.PhotoSettings
import com.supernova.launcher.widget.own.PhotoStore
import com.supernova.launcher.widget.own.ScreenTimeSettings
import com.supernova.launcher.widget.own.SettingsOf

// Nebula: the rows of Nebula's own widgets (widget/own) on their widget
// page, each kind's settings by widget id: stored, and the widget drawn
// again, with every change. Their built-in panel is with the look's rows
// (WidgetLookRows), under the background it covers.
internal class OwnWidgetRows(
    private val held: HeldWidget,
    private val rows: HeldRows,
    actions: SettingsCatalogue.Actions
) {

    private val kind: OwnWidget? = held.own
    private val access = GlanceAccess(held.context, actions)

    fun rows(): List<SettingItem> = when (kind) {
        OwnWidget.MEDIA -> media()
        OwnWidget.BATTERY -> battery()
        OwnWidget.GLANCE -> glance()
        OwnWidget.PHOTO -> photo()
        OwnWidget.SCREEN_TIME -> screenTime()
        null -> emptyList()
    }

    // Back to the kind's defaults.
    fun reset() {
        when (kind) {
            OwnWidget.MEDIA -> Held(OwnSettings.media).set(MediaSettings())
            OwnWidget.BATTERY -> Held(OwnSettings.battery).set(BatterySettings())
            OwnWidget.GLANCE -> Held(OwnSettings.glance).set(GlanceSettings())
            OwnWidget.PHOTO -> Held(OwnSettings.photo).set(PhotoSettings())
            OwnWidget.SCREEN_TIME -> Held(OwnSettings.screenTime).set(ScreenTimeSettings())
            null -> Unit
        }
    }

    // At a glance drawn again: the access it lacked may have come on a system
    // screen, which tells nobody.
    fun resumed() {
        if (kind == OwnWidget.GLANCE) OwnWidget.GLANCE.redraw(held.context, held.id)
    }

    // One widget's settings of its kind, read as each row is bound.
    private inner class Held<T>(private val store: SettingsOf<T>) {
        fun value(): T = store.of(held.context, held.id)

        fun set(next: T) {
            store.save(held.context, held.id, next)
            kind?.redraw(held.context, held.id)
            held.refresh()
        }
    }

    private fun media(): List<SettingItem> {
        val own = Held(OwnSettings.media)
        return listOf(
            SettingItem.Header(R.string.widget_media_title),
            rows.choice(R.string.widget_media_art, MEDIA_ART, { own.value().art }) {
                own.set(own.value().copy(art = it))
            },
            rows.toggle(R.string.widget_media_skip, { own.value().skip }) { own.set(own.value().copy(skip = it)) }
        )
    }

    private fun battery(): List<SettingItem> {
        val own = Held(OwnSettings.battery)
        return listOf(
            SettingItem.Header(R.string.widget_battery_title),
            rows.choice(R.string.widget_battery_style, BATTERY_STYLES, { own.value().style }) {
                own.set(own.value().copy(style = it))
            },
            rows.toggle(R.string.widget_battery_detail, { own.value().detail }) {
                own.set(own.value().copy(detail = it))
            }
        )
    }

    private fun glance(): List<SettingItem> {
        val own = Held(OwnSettings.glance)
        return listOf(
            SettingItem.Header(R.string.widget_glance_title),
            rows.choice(R.string.clock_align, GLANCE_ALIGNS, { own.value().align }) {
                own.set(own.value().copy(align = it))
            },
            // The widget has one line under the date, these in the order it
            // takes them (Glance.pick; charging only with nothing else to say).
            SettingItem.Header(R.string.widget_glance_one_at_a_time),
            rows.toggle(R.string.widget_glance_battery, { own.value().battery }) {
                own.set(own.value().copy(battery = it))
            },
            rows.toggle(R.string.widget_glance_media, { own.value().media }) { own.set(own.value().copy(media = it)) },
            access.row(GlanceAccess.Need.NOTIFICATIONS, own::value),
            rows.toggle(R.string.widget_glance_events, { own.value().events }) {
                own.set(own.value().copy(events = it))
                // Switched on by hand, it asks at once.
                if (access.missing(GlanceAccess.Need.CALENDAR, own.value())) access.ask(GlanceAccess.Need.CALENDAR)
            },
            access.row(GlanceAccess.Need.CALENDAR, own::value),
            rows.toggle(R.string.widget_glance_alarm, { own.value().alarm }) { own.set(own.value().copy(alarm = it)) }
        )
    }

    private fun photo(): List<SettingItem> {
        val own = Held(OwnSettings.photo)
        return listOf(
            SettingItem.Header(R.string.widget_photo_title),
            SettingItem.Row(
                R.string.widget_photo_pick,
                subtitle = { photos() },
                onClick = { held.context.startActivity(PhotoPickActivity.intent(held.context, held.id)) }
            ),
            rows.choice(R.string.widget_photo_shape, PHOTO_SHAPES, { own.value().shape }) {
                own.set(own.value().copy(shape = it))
            },
            rows.choice(R.string.widget_photo_every, PHOTO_EVERY, { own.value().every }) {
                own.set(own.value().copy(every = it))
            },
            rows.choice(R.string.widget_photo_tap, PHOTO_TAPS, { own.value().tap }) {
                own.set(own.value().copy(tap = it))
            }
        )
    }

    // How many it has, and that a new pick replaces them; nothing for none.
    private fun photos(): String? = PhotoStore.files(held.context, held.id).size.takeIf { it > 0 }
        ?.let { held.context.resources.getQuantityString(R.plurals.widget_photo_picked, it, it) }

    private fun screenTime(): List<SettingItem> {
        val own = Held(OwnSettings.screenTime)
        return listOf(
            SettingItem.Header(R.string.widget_screen_time_title),
            rows.slider(R.string.widget_screen_time_apps, 0..ScreenTimeSettings.MAX_APPS, { own.value().apps }, {
                it.toString()
            }) { own.set(own.value().copy(apps = it)) }
        )
    }

    private companion object {
        val MEDIA_ART = listOf(
            MediaSettings.Art.THUMBNAIL to R.string.widget_media_art_thumbnail,
            MediaSettings.Art.BACKGROUND to R.string.widget_media_art_background,
            MediaSettings.Art.HIDDEN to R.string.widget_media_art_hidden
        )
        val BATTERY_STYLES = listOf(
            BatterySettings.Style.RING to R.string.widget_battery_ring,
            BatterySettings.Style.BAR to R.string.widget_battery_bar,
            BatterySettings.Style.NUMBER to R.string.widget_battery_number
        )
        val GLANCE_ALIGNS = listOf(
            GlanceSettings.Align.START to R.string.clock_align_start,
            GlanceSettings.Align.CENTER to R.string.clock_align_center,
            GlanceSettings.Align.END to R.string.clock_align_end
        )
        val PHOTO_SHAPES = listOf(
            PhotoSettings.Shape.ROUNDED to R.string.widget_photo_rounded,
            PhotoSettings.Shape.SQUARE to R.string.widget_photo_square,
            PhotoSettings.Shape.CIRCLE to R.string.widget_photo_circle
        )
        val PHOTO_EVERY = listOf(
            PhotoSettings.Every.NEVER to R.string.widget_photo_every_never,
            PhotoSettings.Every.HALF_HOUR to R.string.widget_photo_every_half_hour,
            PhotoSettings.Every.HOUR to R.string.widget_photo_every_hour,
            PhotoSettings.Every.DAY to R.string.widget_photo_every_day
        )
        val PHOTO_TAPS = listOf(
            PhotoSettings.Tap.NEXT to R.string.widget_photo_tap_next,
            PhotoSettings.Tap.CHOOSE to R.string.widget_photo_tap_choose,
            PhotoSettings.Tap.NOTHING to R.string.widget_photo_tap_nothing
        )
    }
}
