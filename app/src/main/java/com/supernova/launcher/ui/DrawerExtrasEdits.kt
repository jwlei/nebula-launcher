package com.supernova.launcher.ui

import com.supernova.launcher.data.DrawerDock
import com.supernova.launcher.data.DrawerExtras
import com.supernova.launcher.data.Pref
import com.supernova.launcher.data.withoutPackage

// Nebula: one of the drawer's extras changed from what is stored now.
internal fun LauncherViewModel.editDrawerExtras(change: DrawerExtras.() -> DrawerExtras) =
    set(Pref.drawerExtras, DrawerExtras.with(state.value.prefs, change).drawerExtras)

internal fun LauncherViewModel.editDrawerDock(change: DrawerDock.() -> DrawerDock) =
    editDrawerExtras { copy(dock = dock.change()) }

// An uninstalled app leaves the drawer dock as it leaves the home screen
// (PackageRemoval). Nothing is written when the dock held none of it.
internal fun LauncherViewModel.dropFromDrawerDock(packageName: String, userSerial: Long) {
    val dock = DrawerExtras.of(state.value.prefs).dock
    if (dock.withoutPackage(userSerial, packageName) != dock) {
        editDrawerDock { withoutPackage(userSerial, packageName) }
    }
}
