package com.jwlei.nebula.ui

import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.withDrawer

// Nebula: the app drawer's room over its apps and under them, the tab bar with
// them at its end. The one under them is as much as over them until it is set,
// as it always was. As the home screen's (GridRoom).
internal object DrawerAppsRoom {

    const val UNSET = RoomUnder.UNSET
    const val MAX_DP = 48

    val STORED = RoomUnder.least(MAX_DP)..MAX_DP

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
