package com.supernova.launcher.widget

import android.content.Context
import android.content.res.ColorStateList
import android.os.Build
import android.widget.RemoteViews
import androidx.core.content.edit
import com.supernova.launcher.R
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.ui.theme.MaterialSurfaces
import com.supernova.launcher.ui.theme.Styles
import kotlinx.serialization.json.Json

// Nebula: the Clock and Calendar widgets' colours: their own, or Material
// You's while that is on in Theme (MaterialSurfaces). The launcher works them
// out and keeps them here, since a widget can be redrawn (an alarm, midnight)
// with no launcher running to ask.
object WidgetTheme {

    private const val FILE = "nebula_widget_theme"
    private const val KEY = "colors"

    // From the launcher, with each change of settings or wallpaper: the
    // widgets are drawn again only when their colours moved.
    fun sync(context: Context, prefs: LauncherPrefs) {
        val styles = Styles.resolve(context, prefs)
        // Nebula: the colours a widget look following the style wears.
        WidgetLooks.follow(
            context, styles.of(com.supernova.launcher.ui.theme.SurfaceId.WIDGETS),
            com.supernova.launcher.ui.theme.WidgetRoom.padding(prefs)
        )
        val next = styles.widget?.let(::encode).orEmpty()
        val store = context.getSharedPreferences(FILE, Context.MODE_PRIVATE)
        if (store.getString(KEY, "") == next) return
        store.edit { putString(KEY, next) }
        ClockWidgetProvider.updateAll(context)
        CalendarWidgetProvider.refreshAll(context)
        com.supernova.launcher.widget.own.OwnWidgets.redrawAll(context)
    }

    // Nebula: whether Nebula's own widget colours apply (Material You on).
    fun styled(context: Context): Boolean = stored(context) != null

    private fun stored(context: Context): MaterialSurfaces.WidgetColors? =
        decode(context.getSharedPreferences(FILE, Context.MODE_PRIVATE).getString(KEY, "").orEmpty())

    // What stands straight on the wallpaper: the Clock.
    fun onWallpaper(context: Context): Text {
        val colors = stored(context) ?: return plain(context)
        return Text(colors.onWallpaper, colors.onWallpaperMuted)
    }

    // What stands on the panel: the Calendar. Its own below Android 12,
    // where a widget's panel can't be tinted.
    fun onPanel(context: Context): Text {
        val colors = stored(context)?.takeIf { tintsPanels } ?: return plain(context)
        return Text(colors.ink, colors.muted)
    }

    // Sets the panel either way: the host redraws a widget in the view it
    // has, which would otherwise keep the last look.
    fun applyPanel(context: Context, views: RemoteViews, viewId: Int) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
        val panel = stored(context)?.panel
        views.setInt(
            viewId, "setBackgroundResource",
            if (panel == null) R.drawable.bg_widget_panel else R.drawable.bg_widget_panel_solid
        )
        views.setColorStateList(viewId, "setBackgroundTintList", panel?.let(ColorStateList::valueOf))
    }

    // Nebula: the colour behind a Widget stack (StackStyle.backgroundAlpha
    // sets how much of it shows): the widgets' panel, opaque.
    fun panelColor(context: Context): Int = (stored(context)?.panel ?: PLAIN_PANEL) or OPAQUE

    private const val PLAIN_PANEL = 0xFF121218.toInt()
    private const val OPAQUE = 0xFF000000.toInt()

    private val tintsPanels: Boolean get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    private fun plain(context: Context) =
        Text(context.getColor(R.color.widgetText), context.getColor(R.color.widgetTextSecondary))

    class Text(val main: Int, val secondary: Int)

    internal fun encode(colors: MaterialSurfaces.WidgetColors): String =
        Json.encodeToString(MaterialSurfaces.WidgetColors.serializer(), colors)

    // Null for none, and for anything that can't be read.
    internal fun decode(raw: String): MaterialSurfaces.WidgetColors? =
        if (raw.isEmpty()) {
            null
        } else {
            runCatching { Json.decodeFromString(MaterialSurfaces.WidgetColors.serializer(), raw) }.getOrNull()
        }
}
