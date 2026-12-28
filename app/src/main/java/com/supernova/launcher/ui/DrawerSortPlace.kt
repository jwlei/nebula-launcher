package com.supernova.launcher.ui

import com.supernova.launcher.data.DrawerExtras
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.data.SettingEnumSerializer

// Nebula: where the drawer's Sort button is set to go (DrawerExtras.sortSide):
// every place Search by index's button has, in the same order, by names of its
// own as START and END were stored before it had the search bar's.
@kotlinx.serialization.Serializable(with = DrawerSortSide.Names::class)
enum class DrawerSortSide(val place: IndexButtonPlace) {
    START(IndexButtonPlace.TABS_START),
    END(IndexButtonPlace.TABS_END),
    BAR_START(IndexButtonPlace.BAR_START),
    BAR_BESIDE_END(IndexButtonPlace.BAR_BESIDE_END),
    BAR_END(IndexButtonPlace.BAR_END);

    // Its name in the store and in a backup, read back leniently.
    object Names : SettingEnumSerializer<DrawerSortSide>("DrawerSortSide", entries, END)

    companion object {
        fun at(place: IndexButtonPlace): DrawerSortSide = entries.first { it.place == place }
    }
}

// Nebula: where the drawer's Sort button is: beside the search bar or in it
// while the drawer has one and it is set there, else in the tab bar's row while
// that shows, on the same side, so it takes no room from the apps, else in a
// strip of its own over them. The one rule for the drawer, a tab swiped in and
// the settings' preview.
enum class DrawerSortPlace(val searchRow: Boolean = false) {
    OFF,
    TABS_START,
    TABS_END,
    BAR_START(searchRow = true),
    BAR_BESIDE_END(searchRow = true),
    BAR_END(searchRow = true),
    LIST;

    companion object {
        // hasTabs: the bar has tabs on it now (DrawerTabSet); the search bar's
        // places are the same with and without.
        fun of(prefs: LauncherPrefs, hasTabs: Boolean): DrawerSortPlace {
            val set = DrawerExtras.of(prefs).sortSide.place
            return when {
                !prefs.drawerSortButtons -> OFF
                set.bar && DrawerSearchRow.hasField(prefs) -> inSearchRow(set)
                !DrawerTabsRow.shows(prefs, hasTabs) -> LIST
                set.side == DrawerIndexButton.START -> TABS_START
                else -> TABS_END
            }
        }

        private fun inSearchRow(set: IndexButtonPlace): DrawerSortPlace = when (set) {
            IndexButtonPlace.BAR_START -> BAR_START
            IndexButtonPlace.BAR_BESIDE_END -> BAR_BESIDE_END
            else -> BAR_END
        }
    }
}
