package com.supernova.launcher.ui

import com.supernova.launcher.data.DrawerExtras
import com.supernova.launcher.data.LauncherPrefs

// Nebula: what the app drawer remembers. Remember position
// (drawerRememberPosition) reopens it on the tab it was left on; Remember
// scroll position under it (DrawerExtras.drawerRememberScroll) where that
// tab's list was; and For every tab under that (drawerRememberEveryTab)
// each tab's place when another tab is picked.
internal data class DrawerMemory(val tab: Boolean, val scroll: Boolean, val everyTab: Boolean = false) {
    val keepsTab: Boolean get() = tab

    // Only with the tab kept: another tab's place means nothing on the default.
    val keepsScroll: Boolean get() = tab && scroll

    val keepsEveryTab: Boolean get() = keepsScroll && everyTab

    companion object {
        fun of(prefs: LauncherPrefs): DrawerMemory {
            val extras = DrawerExtras.of(prefs)
            return DrawerMemory(
                tab = prefs.drawerRememberPosition,
                scroll = extras.drawerRememberScroll,
                everyTab = extras.drawerRememberEveryTab
            )
        }
    }
}

// Each tab's place in the drawer's list, for the session only: a list's
// scroll state and, in the paged style, its page. Keyed by the tab's key
// (DrawerController.dockKey), the main list under ALL.
internal class TabPlaces<P : Any> {
    private val places = HashMap<String, P>()

    fun keep(key: String?, place: P) {
        places[key ?: ALL] = place
    }

    fun of(key: String?): P? = places[key ?: ALL]

    fun clear() = places.clear()

    private companion object {
        const val ALL = ""
    }
}
