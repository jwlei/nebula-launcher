package com.jwlei.nebula.ui

import com.jwlei.nebula.data.DrawerExtras
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.PartWrite
import com.jwlei.nebula.data.Pref
import com.jwlei.nebula.data.PrefWrite
import com.jwlei.nebula.data.withDrawer
import kotlinx.serialization.Serializable

// Nebula: how the lists of the drawer's other tabs go, apart from All's
// (DrawerExtras.tabOrder): their order (sort and letters) and their scrollbar,
// each with a switch. All's are the drawer's own settings, which every tab
// follows in what is off.
@Serializable
data class DrawerTabOrder(
    // Separate order. Off: as All, and what it was kept for the next time.
    val own: Boolean = false,
    val sort: DrawerSort = DrawerSort.ALPHA,
    val grouped: Boolean = false,
    val scrollbar: Boolean = true,
    val scrollStyle: DrawerScrollStyle = DrawerScrollStyle.SCROLLBAR,
    // Separate scrollbar. Null from when Separate order was the switch for
    // both: as that one is, so a setup from then shows what it did.
    val ownBar: Boolean? = null,
    // Whether each has been on since they are two, and so has something kept:
    // one that hasn't starts as All is when it goes on.
    val orderKept: Boolean = false,
    val barKept: Boolean = false
) {

    val barOwn: Boolean get() = ownBar ?: own

    // The prefs with these in the drawer's place, so whatever sorts, groups or
    // scrolls All's list does the same for another tab's.
    fun over(prefs: LauncherPrefs): LauncherPrefs {
        val ordered = if (own) {
            DrawerLetters.with(prefs.withDrawer { copy(drawerSort = sort) }) {
                copy(grouped = this@DrawerTabOrder.grouped)
            }
        } else {
            prefs
        }
        return if (barOwn) {
            ordered.withDrawer { copy(drawerFastScroller = scrollbar, drawerScrollStyle = scrollStyle) }
        } else {
            ordered
        }
    }

    // Either switch, the other staying as it is. all: how All goes now.
    private fun withOrder(on: Boolean, all: DrawerTabOrder): DrawerTabOrder = split().run {
        val from = if (on && !orderKept) copy(sort = all.sort, grouped = all.grouped) else this
        from.copy(own = on, orderKept = orderKept || on)
    }

    private fun withBar(on: Boolean, all: DrawerTabOrder): DrawerTabOrder = split().run {
        val from = if (on && !barKept) copy(scrollbar = all.scrollbar, scrollStyle = all.scrollStyle) else this
        from.copy(ownBar = on, barKept = barKept || on)
    }

    // One from when they were one switch, as two.
    private fun split(): DrawerTabOrder =
        if (ownBar != null) this else copy(ownBar = own, orderKept = true, barKept = true)

    companion object {
        // As stored, whether or not it is in use. Before it ever was, as All,
        // so switching it on moves nothing.
        fun stored(prefs: LauncherPrefs): DrawerTabOrder = DrawerExtras.of(prefs).tabOrder ?: asAll(prefs)

        private fun asAll(prefs: LauncherPrefs) = DrawerTabOrder(
            sort = prefs.drawer.drawerSort,
            grouped = DrawerLetters.of(prefs).grouped,
            scrollbar = prefs.drawer.drawerFastScroller,
            scrollStyle = prefs.drawer.drawerScrollStyle
        )

        fun with(prefs: LauncherPrefs, change: DrawerTabOrder.() -> DrawerTabOrder): LauncherPrefs =
            DrawerExtras.with(prefs, edit(prefs, change))

        // The same as a change to the extras as stored (editDrawerExtras).
        // prefs: only what the order starts from, where there is none yet.
        fun edit(prefs: LauncherPrefs, change: DrawerTabOrder.() -> DrawerTabOrder): DrawerExtras.() -> DrawerExtras =
            { copy(tabOrder = (tabOrder ?: asAll(prefs)).change()) }

        // The two switches (withOrder, withBar), as edit's change. Where
        // neither was ever on, there is nothing kept for the other.
        fun switchOrder(prefs: LauncherPrefs, on: Boolean): DrawerExtras.() -> DrawerExtras =
            { copy(tabOrder = (tabOrder ?: unused(prefs)).withOrder(on, asAll(prefs))) }

        fun switchBar(prefs: LauncherPrefs, on: Boolean): DrawerExtras.() -> DrawerExtras =
            { copy(tabOrder = (tabOrder ?: unused(prefs)).withBar(on, asAll(prefs))) }

        private fun unused(prefs: LauncherPrefs) = asAll(prefs).copy(ownBar = false)

        // The prefs a tab's list goes by. tab: its key
        // (DrawerController.dockTab), null for All.
        fun shown(prefs: LauncherPrefs, tab: String?): LauncherPrefs =
            if (tab != null) stored(prefs).over(prefs) else AllFolders.over(prefs)

        // What stores that sort for the tab, and so for each that shares it,
        // with change beside it.
        fun sortWrites(
            prefs: LauncherPrefs,
            tab: String?,
            sort: DrawerSort,
            change: DrawerExtras.() -> DrawerExtras = { this }
        ): List<PrefWrite<*>> {
            if (!ownFor(prefs, tab)) return listOf(PrefWrite(Pref.drawerSort, sort), PartWrite.extras(prefs, change))
            val sorted = edit(prefs) { copy(sort = sort) }
            return listOf(PartWrite.extras(prefs) { change().sorted() })
        }

        private fun ownFor(prefs: LauncherPrefs, tab: String?): Boolean = tab != null && stored(prefs).own
    }
}

// Nebula: stores a tab's sort (DrawerTabOrder.sortWrites), with whatever else of
// the drawer's changes with it, in one write.
internal fun LauncherViewModel.setTabSort(
    tab: String?,
    sort: DrawerSort,
    change: DrawerExtras.() -> DrawerExtras = { this }
) = setAll(DrawerTabOrder.sortWrites(state.value.prefs, tab, sort, change))
