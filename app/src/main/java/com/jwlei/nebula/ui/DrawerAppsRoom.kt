package com.jwlei.nebula.ui

import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.withDrawer

// Nebula: the app drawer's room over its apps and under them, the tab bar with
// them at its end. The one under them is as much as over them until it is set,
// as it always was. As the home screen's (GridRoom).
internal object DrawerAppsRoom {

    const val UNSET = -1
    const val MAX_DP = 48

    fun bottom(prefs: LauncherPrefs): Int = prefs.drawer.drawerPaddingBottom.let {
        if (it >= 0) it.coerceAtMost(MAX_DP) else prefs.drawer.drawerPaddingV
    }

    // Stored as unset where it is the same, so it goes on following.
    fun withBottom(prefs: LauncherPrefs, dp: Int): LauncherPrefs = prefs.withDrawer {
        copy(drawerPaddingBottom = dp.takeUnless { it == drawerPaddingV } ?: UNSET)
    }

    // The room under the apps stays where it is.
    fun withTop(prefs: LauncherPrefs, dp: Int): LauncherPrefs =
        withBottom(prefs.withDrawer { copy(drawerPaddingV = dp) }, bottom(prefs))
}
