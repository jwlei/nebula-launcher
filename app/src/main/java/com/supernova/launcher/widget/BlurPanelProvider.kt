package com.supernova.launcher.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.widget.RemoteViews
import com.supernova.launcher.R

// Nebula: the Blur panel widget, a blank panel of blurred wallpaper to set
// behind other widgets. Its own content is an empty, clear view: Nebula's
// host view draws the panel (SupernovaWidgetHostView, BlurPanelDrawable),
// since a widget's views can't see the wallpaper.
class BlurPanelProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val empty = RemoteViews(context.packageName, R.layout.widget_blur_panel)
        ids.forEach { id ->
            // A new panel starts with the default look, stored so the
            // wallpaper's picture is wanted for it (BlurPanels.anyBlur).
            if (!BlurPanels.has(context, id)) BlurPanels.save(context, id, BlurPanelConfig())
            manager.updateAppWidget(id, empty)
        }
    }

    override fun onDeleted(context: Context, ids: IntArray) = BlurPanels.remove(context, ids)
}
