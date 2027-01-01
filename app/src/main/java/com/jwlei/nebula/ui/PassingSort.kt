package com.jwlei.nebula.ui

import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.withDrawer

// Nebula: the order picked with the drawer's Sort button. It is a way to look
// at the list for now: nothing is stored, and the drawer forgets it as it
// closes (DrawerController.dropPassingSort), back to Sort order in Settings.
// With a separate order for other tabs (DrawerTabOrder), All and the others each
// have their own.
internal class PassingSort {

    private var all: DrawerSort? = null
    private var others: DrawerSort? = null

    // tab: the showing tab's key, null for All.
    fun pick(prefs: LauncherPrefs, tab: String?, sort: DrawerSort) {
        val apart = DrawerTabOrder.stored(prefs).own
        if (tab == null || !apart) all = sort
        if (tab != null || !apart) others = sort
    }

    // True when there was one to forget.
    fun clear(): Boolean {
        val had = all != null || others != null
        all = null
        others = null
        return had
    }

    // The prefs a tab's list goes by, with the picked order in place of its own.
    fun over(prefs: LauncherPrefs, tab: String?): LauncherPrefs {
        val shown = DrawerTabOrder.shown(prefs, tab)
        val sort = if (tab == null) all else others
        return if (sort == null) shown else shown.withDrawer { copy(drawerSort = sort) }
    }
}
