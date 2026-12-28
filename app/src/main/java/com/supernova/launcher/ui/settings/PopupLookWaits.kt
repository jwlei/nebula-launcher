package com.supernova.launcher.ui.settings

import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.ui.PopupExtraRow
import com.supernova.launcher.ui.PopupRows

// Nebula: when the long-press menu has nothing for its shortcut looks to
// show on: App shortcuts is unticked in both of its lists, the home screen's
// and the drawer's (Long-press menu items).
internal object PopupLookWaits {

    // Card behind shortcuts.
    fun noShortcuts(prefs: LauncherPrefs): Boolean =
        PopupExtraRow.SHORTCUTS !in PopupRows.decode(prefs.popupItemsHome, PopupRows.homeDefaults) &&
            PopupExtraRow.SHORTCUTS !in PopupRows.decode(prefs.popupItemsDrawer, PopupRows.drawerDefaults)

    // Shortcuts on tiles, which puts the notifications on tiles too.
    fun noTiles(prefs: LauncherPrefs): Boolean = noShortcuts(prefs) && !prefs.popupNotifications
}
