package com.supernova.launcher.ui

import android.content.Context
import com.supernova.launcher.data.DrawerDock
import com.supernova.launcher.data.DrawerDockRules
import com.supernova.launcher.data.DrawerExtras
import com.supernova.launcher.data.adding
import com.supernova.launcher.data.dropped
import com.supernova.launcher.data.withShortcut
import com.supernova.launcher.data.withoutPackage

// Nebula: one of the drawer's extras changed in what the store holds as the
// change lands, not in the prefs on screen, which trail it: of two quick
// changes the second took back the first.
internal fun LauncherViewModel.editDrawerExtras(change: DrawerExtras.() -> DrawerExtras) = changeDrawerExtras(change)

internal fun LauncherViewModel.editDrawerDock(change: DrawerDock.() -> DrawerDock) =
    editDrawerExtras { copy(dock = dock.change()) }

// Added where one still fits in the dock as stored: what was asked before
// this, on the dock shown, can be an entry behind. at: the column it was let
// go at (DrawerDock.dropped).
internal fun LauncherViewModel.addToDrawerDock(
    tab: String?,
    key: String,
    columns: Int,
    rules: DrawerDockRules,
    at: Int? = null
) = editDrawerDock { dropped(tab, key, columns, rules, at) ?: this }

// An app or one of its shortcuts picked for the dock; false with no room for it.
internal fun LauncherViewModel.addPickToDrawerDock(
    context: Context,
    tab: String?,
    columns: Int,
    pick: ActionPick
): Boolean {
    val app = (pick as? ActionPick.App)?.app ?: (pick as? ActionPick.Shortcut)?.app ?: return true
    val shortcut = pick as? ActionPick.Shortcut
    val key = shortcut?.let { DrawerDock.shortcutKey(app.userSerial, app.packageName, it.shortcutId) }
        ?: DrawerDock.appKey(app.userSerial, app.packageName, app.className)
    val rules = DrawerDockPanels.rules(context, state.value.prefs)
    val added: DrawerDock.() -> DrawerDock? = {
        val dock = adding(tab, key, columns, rules)
        if (shortcut == null) dock else dock?.withShortcut(tab, key, shortcut.label)
    }
    val fits = DrawerExtras.of(state.value.prefs).dock.added() != null
    if (fits) editDrawerDock { added() ?: this }
    return fits
}

// An uninstalled app leaves the drawer dock as it leaves the home screen
// (PackageRemoval). Nothing is written when the dock held none of it.
internal fun LauncherViewModel.dropFromDrawerDock(packageName: String, userSerial: Long) {
    val dock = DrawerExtras.of(state.value.prefs).dock
    if (dock.withoutPackage(userSerial, packageName) != dock) {
        editDrawerDock { withoutPackage(userSerial, packageName) }
    }
}
