package com.jwlei.nebula.onboarding

import com.jwlei.nebula.data.DrawerExtras
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.Pref
import com.jwlei.nebula.data.PrefWrite
import com.jwlei.nebula.gesture.GestureAction
import com.jwlei.nebula.gesture.GestureBinding
import com.jwlei.nebula.gesture.GestureDefaults
import com.jwlei.nebula.ui.DrawerSearchRow
import com.jwlei.nebula.ui.FolderScroll
import com.jwlei.nebula.ui.IndexButtonPlace
import com.jwlei.nebula.ui.backdrop.CaptureMethod

// Nebula: defaults for a new install only. They are written once, by the first
// run's start (OnboardingChoices.start), rather than set as LauncherPrefs'
// own: a phone set up before would change where it never touched the setting
// (an absent value reads as the field's default). Reset to default and a row's
// own reset read the start too (RowReset.fresh), so they give these.
// - Home pressed on the home screen goes to the default page, and does nothing
//   more there; swipe up still opens the drawer.
// - The drawer opens without the keyboard.
// - The drawer has the Search by index button, inside its search bar at the
//   right end (IndexInBar).
// - An open folder scrolls up and down; it turned pages sideways before.
// - Blur's picture of the wallpaper is taken by Android's screen capture, also
//   once the accessibility service is on for gestures.
internal object NewInstallDefaults {

    val homeAction: String = GestureDefaults.encodeBinding(GestureBinding(GestureAction.DEFAULT_PAGE))

    fun writes(prefs: LauncherPrefs): List<PrefWrite<*>> {
        val indexed = IndexButtonPlace.with(DrawerSearchRow.withIndex(prefs, on = true), IndexButtonPlace.BAR_END)
        val captures = DrawerExtras.with(prefs) { copy(captureMethod = CaptureMethod.SCREEN) }
        return listOf(
            PrefWrite(Pref.homeButtonAction, homeAction),
            PrefWrite(Pref.homeButtonOnMainPage, true),
            PrefWrite(Pref.drawerAutoKeyboard, false),
            PrefWrite(Pref.searchBarConfig, indexed.search.searchBarConfig),
            PrefWrite(Pref.drawerSearchShow, indexed.drawer.drawerSearchShow),
            PrefWrite(Pref.folderScroll, FolderScroll.VERTICAL),
            PrefWrite(Pref.drawerExtras, captures.drawer.drawerExtras)
        )
    }
}
