package com.jwlei.nebula.ui.settings

import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.ui.PopupExtraRow
import com.jwlei.nebula.ui.PopupMenus

// Nebula: when the long-press menu has nothing for its shortcut looks to
// show on: App shortcuts is unticked in both of its lists, the home screen's
// and the drawer's (Long-press menu items).
internal object PopupLookWaits {

    // Card behind shortcuts.
    fun noShortcuts(prefs: LauncherPrefs): Boolean =
        PopupMenus.of(prefs).let { PopupExtraRow.SHORTCUTS !in it.home && PopupExtraRow.SHORTCUTS !in it.drawer }

    // Shortcuts on tiles, which puts the notifications on tiles too.
    fun noTiles(prefs: LauncherPrefs): Boolean = noShortcuts(prefs) && !PopupMenus.of(prefs).notifies
}
