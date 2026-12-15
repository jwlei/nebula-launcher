package com.supernova.launcher.ui

import com.supernova.launcher.data.withMoved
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

    // fold: the menu's Add to, which takes the adding row as "Dock".
    fun app(menu: SupernovaPopupMenu, app: LaunchableApp, fold: SupernovaPopupMenu.Fold? = null) = row(
        menu, DrawerDock.appKey(app.userSerial, app.packageName, app.className),
        R.string.drawer_dock_add, R.string.drawer_dock_remove, fold
    )

    fun folder(menu: SupernovaPopupMenu, group: DrawerGroup, fold: SupernovaPopupMenu.Fold? = null) = row(
        menu, DrawerDock.folderKey(group.id), R.string.drawer_dock_move, R.string.drawer_dock_move_back, fold
    )

    // One place left or right in the dock, for an entry that has a place
    // that way.
    fun moves(menu: SupernovaPopupMenu, tab: String?, key: String) {
        val extras = DrawerExtras.of(viewModel.state.value.prefs)
        val keys = extras.dock.entriesFor(tab)
        val at = keys.indexOf(key)
        // A locked drawer (Settings' Lock app drawer) keeps its dock as it is.
        if (at < 0 || extras.locked) return
        fun move(to: Int) =
            viewModel.set(Pref.drawerExtras, extras.copy(dock = extras.dock.withMoved(tab, key, to)).encode())
        if (at > 0) {
            menu.addRow(context.getString(R.string.drawer_dock_move_left), R.drawable.ic_chevron_left) { move(at - 1) }
        }
        if (at < keys.lastIndex) {
            menu.addRow(context.getString(R.string.drawer_dock_move_right), R.drawable.ic_chevron_right) {
                move(at + 1)
            }
        }
    }

    private fun row(menu: SupernovaPopupMenu, key: String, add: Int, remove: Int, fold: SupernovaPopupMenu.Fold?) {
        val extras = DrawerExtras.of(viewModel.state.value.prefs)
        val dock = extras.dock
        if (!dock.enabled || !drawer.isVisible) return
        val tab = drawer.dockTab
        if (dock.holds(tab, key)) {
            moves(menu, tab, key)
            menu.addRow(context.getString(remove), R.drawable.ic_menu_remove_item) {
                viewModel.set(Pref.drawerExtras, extras.copy(dock = dock.withRemoved(tab, key)).encode())
            }
        } else {
            val onAdd = {
                if (dock.isFull(tab, drawer.dockColumns())) {
                    Toast.makeText(context, R.string.drawer_dock_full, Toast.LENGTH_SHORT).show()
                } else {
                    viewModel.set(Pref.drawerExtras, extras.copy(dock = dock.withAdded(tab, key)).encode())
                }
            }
            if (fold != null) {
                fold.add(
                    context.getString(R.string.add_to_dock_short), R.drawable.ic_menu_add, context.getString(add), onAdd
                )
            } else {
                menu.addRow(context.getString(add), R.drawable.ic_menu_add, onClick = onAdd)
            }
        }
    }
}
