package com.supernova.launcher.ui

import com.supernova.launcher.data.DrawerExtras
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.data.Pref
import com.supernova.launcher.data.PrefWrite
import kotlinx.serialization.Serializable

// Nebula: how the lists of the drawer's other tabs go, apart from All's
// (DrawerExtras.tabOrder): their sort, letters and scrollbar. All's are the
// drawer's own settings, which every tab follows while this is off.
@Serializable
data class DrawerTabOrder(
    // Off: as All, and the rest kept for the next time.
    val own: Boolean = false,
    val sort: DrawerSort = DrawerSort.ALPHA,
    val grouped: Boolean = false,
    val scrollbar: Boolean = true,
    val scrollStyle: DrawerScrollStyle = DrawerScrollStyle.SCROLLBAR
) {

    // The prefs with these in the drawer's place, so whatever sorts, groups or
    // scrolls All's list does the same for another tab's.
    fun over(prefs: LauncherPrefs): LauncherPrefs = DrawerLetters.with(
        prefs.copy(drawerSort = sort, drawerFastScroller = scrollbar, drawerScrollStyle = scrollStyle)
    ) { copy(grouped = this@DrawerTabOrder.grouped) }

    companion object {
        // As stored, whether or not it is in use. Before it ever was, as All,
        // so switching it on moves nothing.
        fun stored(prefs: LauncherPrefs): DrawerTabOrder = DrawerExtras.of(prefs).tabOrder ?: DrawerTabOrder(
            sort = prefs.drawerSort,
            grouped = DrawerLetters.of(prefs).grouped,
            scrollbar = prefs.drawerFastScroller,
            scrollStyle = prefs.drawerScrollStyle
        )

        fun with(prefs: LauncherPrefs, change: DrawerTabOrder.() -> DrawerTabOrder): LauncherPrefs =
            DrawerExtras.with(prefs) { copy(tabOrder = stored(prefs).change()) }

        // The prefs a tab's list goes by. tab: its key
        // (DrawerController.dockTab), null for All.
        fun shown(prefs: LauncherPrefs, tab: String?): LauncherPrefs =
            if (ownFor(prefs, tab)) stored(prefs).over(prefs) else prefs

        // prefs with that sort for the tab, and so for each that shares it.
        fun sorted(prefs: LauncherPrefs, tab: String?, sort: DrawerSort): LauncherPrefs =
            if (ownFor(prefs, tab)) with(prefs) { copy(sort = sort) } else prefs.copy(drawerSort = sort)

        private fun ownFor(prefs: LauncherPrefs, tab: String?): Boolean = tab != null && stored(prefs).own
    }
}

// Nebula: stores a tab's sort (DrawerTabOrder.sorted), with whatever else of
// the drawer's changes with it, in one write.
internal fun LauncherViewModel.setTabSort(
    tab: String?,
    sort: DrawerSort,
    change: DrawerExtras.() -> DrawerExtras = { this }
) {
    val then = DrawerTabOrder.sorted(DrawerExtras.with(state.value.prefs, change), tab, sort)
    setAll(
        listOf(
            PrefWrite(Pref.drawerSort, then.drawerSort),
            PrefWrite(Pref.drawerExtras, then.drawerExtras)
        )
    )
}
