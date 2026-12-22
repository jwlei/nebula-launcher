package com.supernova.launcher.widget.own

import android.content.Context
import com.supernova.launcher.widget.BlurPanelConfig

// Nebula: the panel Nebula's own widgets draw under what they show. It
// fills the widget, over the background picked for it on its page
// (WidgetLooks), so a background picked there turns the panel off
// (HeldWidget.write). Only a pick does: a widget that already had both keeps
// both until one of them is changed.
internal object BuiltInPanel {

    // Where each kind keeps it. None for a Photo frame, which has no panel.
    private class Kept<T>(
        private val store: SettingsOf<T>,
        private val get: (T) -> Boolean,
        private val put: (T, Boolean) -> T
    ) {
        fun of(context: Context, widgetId: Int): Boolean = get(store.of(context, widgetId))

        fun set(context: Context, widgetId: Int, on: Boolean) =
            store.save(context, widgetId, put(store.of(context, widgetId), on))
    }

    private val kept: Map<OwnWidget, Kept<*>> = mapOf(
        OwnWidget.MEDIA to Kept(OwnSettings.media, { it.panel }) { s, on -> s.copy(panel = on) },
        OwnWidget.BATTERY to Kept(OwnSettings.battery, { it.panel }) { s, on -> s.copy(panel = on) },
        OwnWidget.GLANCE to Kept(OwnSettings.glance, { it.panel }) { s, on -> s.copy(panel = on) },
        OwnWidget.SCREEN_TIME to Kept(OwnSettings.screenTime, { it.panel }) { s, on -> s.copy(panel = on) }
    )

    fun has(kind: OwnWidget?): Boolean = kind in kept

    fun shown(context: Context, kind: OwnWidget?, widgetId: Int): Boolean =
        kept[kind]?.of(context, widgetId) == true

    // Stored and drawn again, if that changes anything.
    fun show(context: Context, kind: OwnWidget?, widgetId: Int, on: Boolean) {
        val panel = kept[kind] ?: return
        if (panel.of(context, widgetId) == on) return
        panel.set(context, widgetId, on)
        kind?.redraw(context, widgetId)
    }

    // Whether a change of the look picked a background: there is one to see,
    // and it isn't the one there was. Both looks as drawn (WidgetLooks.worn).
    fun givesWay(before: BlurPanelConfig, after: BlurPanelConfig): Boolean =
        after.showsBackground && !sameBackground(before, after)

    fun sameBackground(before: BlurPanelConfig, after: BlurPanelConfig): Boolean =
        before.color == after.color && before.blur == after.blur && before.gradientPick() == after.gradientPick()
}
