package com.supernova.launcher.ui

import android.content.Context
import android.widget.Toast
import com.supernova.launcher.R
import com.supernova.launcher.data.DrawerDock
import com.supernova.launcher.data.DrawerExtras
import com.supernova.launcher.data.DrawerGroup
import com.supernova.launcher.data.LaunchableApp
import com.supernova.launcher.data.Pref

// Nebula: the drawer dock's rows in a drawer app's or folder's menu, while
// the drawer is open and its dock on: add an app or take it off, move a
// folder into the dock or back to the list. For the tab showing, when each
// tab has its own.
class DrawerDockRows(
    private val context: Context,
    private val viewModel: LauncherViewModel,
    private val drawer: DrawerController
) {

    fun app(menu: SupernovaPopupMenu, app: LaunchableApp) = row(
        menu, DrawerDock.appKey(app.userSerial, app.packageName, app.className),
        R.string.drawer_dock_add, R.string.drawer_dock_remove
    )

    fun folder(menu: SupernovaPopupMenu, group: DrawerGroup) = row(
        menu, DrawerDock.folderKey(group.id), R.string.drawer_dock_move, R.string.drawer_dock_move_back
    )

    private fun row(menu: SupernovaPopupMenu, key: String, add: Int, remove: Int) {
        val extras = DrawerExtras.of(viewModel.state.value.prefs)
        val dock = extras.dock
        if (!dock.enabled || !drawer.isVisible) return
        val tab = drawer.dockTab
        if (dock.holds(tab, key)) {
            menu.addRow(context.getString(remove), R.drawable.ic_menu_remove_item) {
                viewModel.set(Pref.drawerExtras, extras.copy(dock = dock.withRemoved(tab, key)).encode())
            }
        } else {
            menu.addRow(context.getString(add), R.drawable.ic_menu_add) {
                if (dock.isFull(tab, drawer.dockColumns())) {
                    Toast.makeText(context, R.string.drawer_dock_full, Toast.LENGTH_SHORT).show()
                } else {
                    viewModel.set(Pref.drawerExtras, extras.copy(dock = dock.withAdded(tab, key)).encode())
                }
            }
        }
    }
}
