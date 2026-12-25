package com.supernova.launcher.ui

import android.view.View
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.ui.theme.Styles
import com.supernova.launcher.ui.theme.SurfaceId

// Nebula: the drawer dock's "+n" tapped: the entries past its columns, as
// rows of a launcher menu, each doing what its cell would (open the app,
// the folder, the shortcut). Widgets and empty cells have no row.
object DrawerDockOverflow {

    fun show(anchor: View, prefs: LauncherPrefs, entries: List<FrequentAppsRowView.Entry>) {
        val rows = entries.filter { it.content == null }
        if (rows.isEmpty()) return
        val context = anchor.context
        val menu = SupernovaPopupMenu(
            context, Styles.resolve(context, prefs).of(SurfaceId.POPUP), Animations.factor(prefs),
            cardBackground = prefs.popupCardBg, style = prefs.popupStyle
        )
        menu.room = PopupRoom.of(prefs)
        menu.arrow = com.supernova.launcher.data.DrawerExtras.of(prefs).menuArrow
        menu.hint = MenuHintLook.of(prefs)
        menu.shadow = com.supernova.launcher.ui.theme.SurfaceShadows.of(prefs, SurfaceId.POPUP)
        rows.forEach { entry -> menu.addShortcut(entry.label, entry.icon) { entry.onTap(anchor) } }
        menu.show(anchor)
    }
}
