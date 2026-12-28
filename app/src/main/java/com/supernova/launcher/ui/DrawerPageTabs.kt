package com.supernova.launcher.ui

import com.supernova.launcher.data.DrawerExtras
import com.supernova.launcher.data.LauncherPrefs

// Nebula: Swipe between tabs in the Horizontal pages style (Supernova #712).
// The pager holds one tab's pages. A swipe past the last of them, or back from
// the first, is the lists' own tab swipe (TabSwipeDrag): the pages move with
// the finger and the next tab's page comes in beside them (DrawerController's
// pagePeek), as if all the tabs' pages were one row.
internal object DrawerPageTabs {

    // Kept apart from the lists' own switch (drawerTabsNoSwipe), which is on
    // until turned off; this one is off until turned on.
    fun on(prefs: LauncherPrefs): Boolean = DrawerExtras.of(prefs).drawerPagesSwipeTabs

    // Loop drawer pages, which leaves a tab no last page to swipe past: with
    // tabs to go to, the swipe between them wins.
    fun pagesLoop(prefs: LauncherPrefs, hasTabs: Boolean): Boolean =
        prefs.drawerInfiniteScroll && !(hasTabs && on(prefs))

    // The tab beside `tab` in a bar of `tabs`, 1 the next and -1 the previous;
    // null past an end, where Loop tabs goes on to the other one. The lists'
    // swipe goes by it too.
    fun beside(tab: Int, tabs: Int, delta: Int, loop: Boolean): Int? {
        if (tab !in 0 until tabs) return null
        val next = tab + delta
        val at = if (loop) Math.floorMod(next, tabs) else next
        return at.takeIf { it != tab && it in 0 until tabs }
    }

    // The page of `pages` a tab shows first: back from the tab after it (-1)
    // its last, the one next to the page left; else its first, also for a tab
    // picked on the bar (0).
    fun landing(pages: Int, delta: Int): Int = if (delta < 0) (pages - 1).coerceAtLeast(0) else 0
}
