package com.supernova.launcher.ui.settings

import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.gesture.GestureBinding
import com.supernova.launcher.gesture.HomeButtonAction
import com.supernova.launcher.modes.HomeScreens

// Nebula: the Home button's action in the style on the home screen, and how
// its row goes back to that style's default: the List's does nothing until it
// is given something (StyleGestures.home), where the others open the drawer.
internal object HomeButtonReset {

    fun current(prefs: LauncherPrefs): GestureBinding =
        HomeButtonAction.effective(HomeScreens.onHome(prefs).homeButtonAction)

    // write: LauncherViewModel.setHomeButton.
    fun of(write: (GestureBinding) -> Unit): RowReset =
        RowReset({ a, b -> current(a) != current(b) }, ::inStyleOf) { write(current(it)) }

    // A fresh install's settings, in the style now on the home screen: a
    // fresh one itself is on the grid.
    private fun inStyleOf(now: LauncherPrefs, fresh: LauncherPrefs): LauncherPrefs =
        fresh.copy(homeScreens = HomeScreens(experimental = true, mode = HomeScreens.mode(now)).encode())
}
