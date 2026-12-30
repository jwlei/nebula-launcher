package com.jwlei.nebula.ui

import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.withDrawer

// Nebula: the app drawer's room over its apps and under them, and outside its
// tab bar. The one under the apps is as much as over them until it is set, as
// it always was. As the home screen's (GridRoom).
//
// The tab bar once took the apps' room at its end, and stood against them
// (#353). A setup from then is drawn so until one of the two is set
// (drawerTabGap unset); from there on each has its own (split).
internal object DrawerAppsRoom {

    const val UNSET = RoomUnder.UNSET
    const val MAX_DP = 48

    val STORED = RoomUnder.least(MAX_DP)..MAX_DP

    // over, under: next to the apps, whatever is beyond them. tabs: outside
    // the tab bar, over one at the top and under one at the bottom.
    data class Room(val over: Int, val under: Int, val tabs: Int)

    // tabs: whether the tab bar shows.
    fun of(prefs: LauncherPrefs, tabs: Boolean): Room {
        val over = prefs.drawer.drawerPaddingV
        val under = bottom(prefs)
        val gap = prefs.drawer.drawerTabGap
        return when {
            !tabs -> Room(over, under, 0)
            gap >= 0 -> Room(over, under, gap.coerceAtMost(MAX_DP))
            DrawerSearchRow.tabsAtBottom(prefs) -> Room(over, 0, under)
            else -> Room(0, under, over)
        }
    }

    fun withOver(prefs: LauncherPrefs, tabs: Boolean, dp: Int): LauncherPrefs =
        withTop(if (DrawerSearchRow.tabsAtBottom(prefs)) prefs else split(prefs, tabs), dp)

    fun withUnder(prefs: LauncherPrefs, tabs: Boolean, dp: Int): LauncherPrefs =
        withBottom(if (DrawerSearchRow.tabsAtBottom(prefs)) split(prefs, tabs) else prefs, dp)

    fun withTabs(prefs: LauncherPrefs, dp: Int): LauncherPrefs =
        split(prefs, tabs = true).withDrawer { copy(drawerTabGap = dp) }

    // The same drawer, with the tab bar's room its own.
    private fun split(prefs: LauncherPrefs, tabs: Boolean): LauncherPrefs {
        if (!tabs || prefs.drawer.drawerTabGap >= 0) return prefs
        val outside = of(prefs, tabs = true).tabs
        val cleared = if (DrawerSearchRow.tabsAtBottom(prefs)) withBottom(prefs, 0) else withTop(prefs, 0)
        return cleared.withDrawer { copy(drawerTabGap = outside) }
    }

    fun bottom(prefs: LauncherPrefs): Int = prefs.drawer.drawerPaddingBottom.let {
        if (RoomUnder.isSet(it)) it.coerceAtMost(MAX_DP) else RoomUnder.unset(it, prefs.drawer.drawerPaddingV)
    }

    // Stored as unset where it is the same, so it goes on following.
    fun withBottom(prefs: LauncherPrefs, dp: Int): LauncherPrefs = prefs.withDrawer {
        copy(drawerPaddingBottom = RoomUnder.with(drawerPaddingBottom, drawerPaddingV, dp))
    }

    // The room under the apps stays where it is.
    fun withTop(prefs: LauncherPrefs, dp: Int): LauncherPrefs = prefs.withDrawer {
        copy(
            drawerPaddingV = dp,
            drawerPaddingBottom = RoomUnder.withTop(drawerPaddingBottom, drawerPaddingV, dp)
        )
    }

    val reset = RoomUnderReset(
        stored = { it.drawer.drawerPaddingBottom }, top = { it.drawer.drawerPaddingV },
        with = { p, top, stored -> p.withDrawer { copy(drawerPaddingV = top, drawerPaddingBottom = stored) } }
    )
}
