package com.supernova.launcher.ui

import com.supernova.launcher.data.DrawerDock
import com.supernova.launcher.data.DrawerExtras
import com.supernova.launcher.data.withoutPackage

// Nebula: one of the drawer's extras changed in what the store holds as the
// change lands, not in the prefs on screen, which trail it: of two quick
// changes the second took back the first.
internal fun LauncherViewModel.editDrawerExtras(change: DrawerExtras.() -> DrawerExtras) = changeDrawerExtras(change)

internal fun LauncherViewModel.editDrawerDock(change: DrawerDock.() -> DrawerDock) =
    editDrawerExtras { copy(dock = dock.change()) }

// Added where one still fits in the dock as stored: what was asked before
// this, on the dock shown, can be an entry behind.
internal fun LauncherViewModel.addToDrawerDock(tab: String?, key: String, columns: Int) =
    editDrawerDock { if (isFull(tab, columns)) this else withAdded(tab, key) }

// An uninstalled app leaves the drawer dock as it leaves the home screen
// (PackageRemoval). Nothing is written when the dock held none of it.
internal fun LauncherViewModel.dropFromDrawerDock(packageName: String, userSerial: Long) {
    val dock = DrawerExtras.of(state.value.prefs).dock
    if (dock.withoutPackage(userSerial, packageName) != dock) {
        editDrawerDock { withoutPackage(userSerial, packageName) }
    }
}
