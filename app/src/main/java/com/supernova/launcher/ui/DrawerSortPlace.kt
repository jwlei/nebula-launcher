package com.supernova.launcher.ui

import com.supernova.launcher.data.DrawerExtras
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.data.SettingEnumSerializer

// Nebula: which side of the drawer's tab bar the Sort button is on
// (DrawerExtras.sortSide), as Search by index's button has one.
@kotlinx.serialization.Serializable(with = DrawerSortSide.Names::class)
enum class DrawerSortSide {
    START,
    END;

    // Its name in the store and in a backup, read back leniently.
    object Names : SettingEnumSerializer<DrawerSortSide>("DrawerSortSide", entries, END)
}

// Nebula: where the drawer's Sort button is: in the tab bar's row while that
// shows, so it takes no room from the apps, else in a strip of its own over
// them. The one rule for the drawer, a tab swiped in and the settings' preview.
enum class DrawerSortPlace {
    OFF,
    TABS_START,
    TABS_END,
    LIST;

    companion object {
        // hasTabs: the bar has tabs on it now (DrawerTabSet).
        fun of(prefs: LauncherPrefs, hasTabs: Boolean): DrawerSortPlace = when {
            !prefs.drawerSortButtons -> OFF
            !DrawerTabsRow.shows(prefs, hasTabs) -> LIST
            DrawerExtras.of(prefs).sortSide == DrawerSortSide.START -> TABS_START
            else -> TABS_END
        }
    }
}
