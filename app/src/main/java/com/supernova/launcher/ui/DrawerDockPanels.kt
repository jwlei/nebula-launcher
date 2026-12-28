package com.supernova.launcher.ui

import android.appwidget.AppWidgetManager
import android.content.Context
import com.supernova.launcher.data.DockSpans
import com.supernova.launcher.data.DrawerDock
import com.supernova.launcher.data.DrawerDockRules
import com.supernova.launcher.data.DrawerExtras
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.widget.BlurPanels

// Nebula: what may lie over what in the drawer dock now: Dropping onto other
// items' choice, and which of the dock's widgets are Blur panels, which the
// system is asked, as the dock keeps a widget by its id alone.
internal object DrawerDockPanels {

    // adding: a widget about to go in, too.
    fun rules(context: Context, prefs: LauncherPrefs, adding: Int? = null): DrawerDockRules {
        val manager = AppWidgetManager.getInstance(context)
        val panels = (DrawerExtras.of(prefs).dock.widgetIds() + listOfNotNull(adding))
            .filter { id -> BlurPanels.isPanel(runCatching { manager.getAppWidgetInfo(id) }.getOrNull()) }
        return DrawerDockRules(DockSpans.Overlap.of(prefs), panels.mapTo(HashSet(), DrawerDock::widgetKey))
    }
}
