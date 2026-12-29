package com.jwlei.nebula.ui

import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.Pref

// Nebula: a home screens setting changed from what is stored now, by one of
// the functions that change it in the prefs (HomeScreens.withList).
internal fun LauncherViewModel.editHomeScreens(change: (LauncherPrefs) -> LauncherPrefs) =
    set(Pref.homeScreens, change(state.value.prefs).home.homeScreens)
