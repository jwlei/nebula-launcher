package com.supernova.launcher.ui

import android.view.View

// Nebula: the drawer dock's "+n" tapped: the entries past its columns, as
// rows of a launcher menu, each doing what its cell would (open the app,
// the folder, the shortcut). Widgets and empty cells have no row.
// open: the activity's own way to open a menu, so that Back, Home and a tap
// beside it close this one too.
class DrawerDockOverflow(private val open: (View, (SupernovaPopupMenu) -> Unit) -> SupernovaPopupMenu?) {

    private var menu: SupernovaPopupMenu? = null

    fun show(anchor: View, entries: List<FrequentAppsRowView.Entry>) {
        val rows = entries.filter { it.content == null }
        if (rows.isEmpty()) return
        menu = open(anchor) { menu ->
            rows.forEach { entry -> menu.addShortcut(entry.label, entry.icon) { entry.onTap(anchor) } }
        }
    }

    // The drawer closes, whatever closed it.
    fun close() {
        menu?.dismiss()
        menu = null
    }
}
