package com.jwlei.nebula.ui.settings

import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.withHome
import com.jwlei.nebula.gesture.GestureBinding
import com.jwlei.nebula.gesture.HomeButtonAction
import com.jwlei.nebula.modes.HomeScreens

// Nebula: the Home button's action in the style on the home screen, and how
// its row goes back to that style's default: the List's does nothing until it
// is given something (StyleGestures.home), where the others open the drawer.
internal object HomeButtonReset {

    fun current(prefs: LauncherPrefs): GestureBinding =
        HomeButtonAction.effective(HomeScreens.onHome(prefs).gestures.homeButtonAction)

    // write: LauncherViewModel.setHomeButton.
    fun of(write: (GestureBinding) -> Unit): RowReset =
        RowReset({ a, b -> current(a) != current(b) }, ::inStyleOf) { write(current(it)) }

    // A fresh install's settings, in the style now on the home screen: a
    // fresh one itself is on the grid.
    private fun inStyleOf(now: LauncherPrefs, fresh: LauncherPrefs): LauncherPrefs =
        fresh.withHome { copy(homeScreens = HomeScreens(experimental = true, mode = HomeScreens.mode(now)).encode()) }
}
