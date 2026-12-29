package com.jwlei.nebula.ui.settings

import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.ui.PopupExtraRow
import com.jwlei.nebula.ui.PopupRows

// Nebula: when the long-press menu has nothing for its shortcut looks to
// show on: App shortcuts is unticked in both of its lists, the home screen's
// and the drawer's (Long-press menu items).
internal object PopupLookWaits {

    // Card behind shortcuts.
    fun noShortcuts(prefs: LauncherPrefs): Boolean =
        PopupExtraRow.SHORTCUTS !in PopupRows.decode(prefs.menu.popupItemsHome, PopupRows.homeDefaults) &&
            PopupExtraRow.SHORTCUTS !in PopupRows.decode(prefs.menu.popupItemsDrawer, PopupRows.drawerDefaults)

    // Shortcuts on tiles, which puts the notifications on tiles too.
    fun noTiles(prefs: LauncherPrefs): Boolean = noShortcuts(prefs) && !prefs.menu.popupNotifications
}
