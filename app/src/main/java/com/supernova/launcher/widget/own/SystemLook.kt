package com.supernova.launcher.widget.own

import android.appwidget.AppWidgetHost
import android.content.Context
import android.content.res.ColorStateList
import android.content.res.Configuration
import android.os.Build
import android.widget.RemoteViews
import androidx.annotation.RequiresApi
import com.supernova.launcher.R
import com.supernova.launcher.ui.theme.MaterialSurfaces
import com.supernova.launcher.ui.theme.PaletteFactory
import com.supernova.launcher.ui.theme.PaletteSourceMode
import com.supernova.launcher.widget.SupernovaWidgetHost
import com.supernova.launcher.widget.WidgetTheme

// Nebula: Nebula's own widgets in another launcher, coloured from the
// phone's Material You palette. The rule:
//  - Nebula's widget colours (Material You on in its Theme) win everywhere:
//    the user picked them, and one look follows their widgets around.
//  - Without them, a widget on Nebula's own home screen keeps Nebula's plain
//    look (Material You was left off there on purpose), and one in another
//    launcher takes the system's palette on Android 12 and up, as that
//    launcher's own widgets do.
//  - Before Android 12 there is no system palette: the plain look.
// The colours are read at each drawing, so a new wallpaper's palette shows
// from the widget's next redraw.
internal object SystemLook {

    // Whether the system palette colours a widget. inNebula is asked last:
    // it is a call to Android's widget service.
    fun applies(sdk: Int, styled: Boolean, inNebula: () -> Boolean): Boolean =
        sdk >= Build.VERSION_CODES.S && !styled && !inNebula()

    // The background and text colours, or null where the rule says no.
    fun ground(context: Context, views: RemoteViews, rootId: Int, panel: Boolean, widgetId: Int): WidgetTheme.Text? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return null
        val system = applies(Build.VERSION.SDK_INT, WidgetTheme.styled(context)) { inNebula(context, widgetId) }
        return if (system) paint(context, views, rootId, panel) else null
    }

    @RequiresApi(Build.VERSION_CODES.S)
    private fun paint(context: Context, views: RemoteViews, rootId: Int, panel: Boolean): WidgetTheme.Text {
        val night = (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES
        val palette = PaletteFactory.resolve(context, PaletteSourceMode.SYSTEM, "", FALLBACK_SEED)
        val colors = MaterialSurfaces.widget(palette, night)
        views.setInt(rootId, "setBackgroundResource", if (panel) R.drawable.bg_widget_panel_solid else 0)
        views.setColorStateList(
            rootId, "setBackgroundTintList", if (panel) ColorStateList.valueOf(colors.panel) else null
        )
        return if (panel) {
            WidgetTheme.Text(colors.ink, colors.muted)
        } else {
            WidgetTheme.Text(colors.onWallpaper, colors.onWallpaperMuted)
        }
    }

    // Nebula's home screen holds the widget: its id is one of Nebula's host's.
    // Unsure, it is taken as Nebula's, which keeps the look it had.
    private fun inNebula(context: Context, widgetId: Int): Boolean = runCatching {
        widgetId in AppWidgetHost(context, SupernovaWidgetHost.HOST_ID).appWidgetIds
    }.getOrDefault(true)

    // Only reached when the system gives no palette, which Android 12 always does.
    private const val FALLBACK_SEED = 0xFF6750A4.toInt()
}
