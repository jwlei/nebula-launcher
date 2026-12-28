package com.supernova.launcher.widget

import android.appwidget.AppWidgetHostView
import android.content.ComponentName
import android.content.Context
import com.supernova.launcher.widget.own.SystemLook
import kotlin.math.roundToInt

// Nebula: the box Nebula's own widgets work their texts and rows out for.
// Nebula's home screen tells a widget the whole room it has (WidgetSizing),
// which is Android's default widget padding more than it told before, when
// the system took that off. The own widgets' sizes were made for the smaller
// number, and a Clock one row tall would be cut off at the larger, so there
// they take the padding off themselves. Another launcher's number stays.
internal object HostedBox {

    data class Room(val acrossDp: Int, val downDp: Int)

    private val NONE = Room(0, 0)

    fun room(context: Context, widgetId: Int): Room {
        if (!SystemLook.inNebula(context, widgetId)) return NONE
        val own = ComponentName(context, ClockWidgetProvider::class.java)
        val padding = AppWidgetHostView.getDefaultPaddingForWidget(context, own, null)
        val density = context.resources.displayMetrics.density
        return Room(
            ((padding.left + padding.right) / density).roundToInt(),
            ((padding.top + padding.bottom) / density).roundToInt()
        )
    }

    // The size told, less that room; null when none was told yet.
    fun inside(toldDp: Int, roomDp: Int): Int? = toldDp.takeIf { it > 0 }?.let { (it - roomDp).coerceAtLeast(1) }
}
