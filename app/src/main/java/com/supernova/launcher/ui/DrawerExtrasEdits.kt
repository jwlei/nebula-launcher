package com.supernova.launcher.ui

import com.supernova.launcher.data.DrawerDock
import com.supernova.launcher.data.DrawerExtras
import com.supernova.launcher.data.Pref

// Nebula: one of the drawer's extras changed from what is stored now.
internal fun LauncherViewModel.editDrawerExtras(change: DrawerExtras.() -> DrawerExtras) =
    set(Pref.drawerExtras, DrawerExtras.with(state.value.prefs, change).drawerExtras)

internal fun LauncherViewModel.editDrawerDock(change: DrawerDock.() -> DrawerDock) =
    editDrawerExtras { copy(dock = dock.change()) }
