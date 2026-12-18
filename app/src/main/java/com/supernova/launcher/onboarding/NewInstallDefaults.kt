package com.supernova.launcher.onboarding

import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.data.Pref
import com.supernova.launcher.data.PrefWrite
import com.supernova.launcher.gesture.GestureAction
import com.supernova.launcher.gesture.GestureBinding
import com.supernova.launcher.gesture.GestureDefaults
import com.supernova.launcher.ui.DrawerSearchRow
import com.supernova.launcher.ui.IndexButtonPlace

// Nebula: the defaults of 18 December, for a new install only. They are
// written by the first run's start (OnboardingChoices.start), which runs
// once per install, rather than set as LauncherPrefs' own defaults: a phone
// set up before keeps what it had, also where it never touched the setting
// (an absent value reads as the field's default, the old one). Reset to
// default and a row's own reset read the start too (RowReset.fresh), so they
// give these.
// - Home pressed on the home screen goes to the default page, and does
//   nothing more there; swipe up still opens the drawer.
// - The drawer opens without the keyboard.
// - The drawer has the Search by index button, inside its search bar at the
//   right end (IndexInBar).
internal object NewInstallDefaults {

    val homeAction: String = GestureDefaults.encodeBinding(GestureBinding(GestureAction.DEFAULT_PAGE))

    fun writes(prefs: LauncherPrefs): List<PrefWrite<*>> {
        val indexed = IndexButtonPlace.with(DrawerSearchRow.withIndex(prefs, on = true), IndexButtonPlace.BAR_END)
        return listOf(
            PrefWrite(Pref.homeButtonAction, homeAction),
            PrefWrite(Pref.homeButtonOnMainPage, true),
            PrefWrite(Pref.drawerAutoKeyboard, false),
            PrefWrite(Pref.searchBarConfig, indexed.searchBarConfig),
            PrefWrite(Pref.drawerSearchShow, indexed.drawerSearchShow)
        )
    }
}
