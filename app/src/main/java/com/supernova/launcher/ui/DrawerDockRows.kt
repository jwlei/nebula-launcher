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
// tab has its own. onRemoved hears the dock as it was before one came off
// it, for an Undo.
class DrawerDockRows(
    private val context: Context,
    private val viewModel: LauncherViewModel,
    private val drawer: DrawerController,
    private val onRemoved: (DrawerDock) -> Unit = {}
) {

    // fold: the menu's Add to, which takes the adding row as "Dock".
    // offerAdd false: only Remove from the dock, for a menu whose Add to
    // leaves the dock to a drag (an app's, which has Tab there instead).
    fun app(
        menu: SupernovaPopupMenu,
        app: LaunchableApp,
        fold: SupernovaPopupMenu.Fold? = null,
        offerAdd: Boolean = true
    ) {
        val key = DrawerDock.appKey(app.userSerial, app.packageName, app.className)
        if (offerAdd || held(key)) row(menu, key, R.string.drawer_dock_add, R.string.drawer_dock_remove, fold)
    }

    private fun held(key: String): Boolean {
        val dock = DrawerExtras.of(viewModel.state.value.prefs).dock
        return dock.enabled && drawer.isVisible && dock.holds(drawer.dockTab, key)
    }

    fun folder(menu: SupernovaPopupMenu, group: DrawerGroup, fold: SupernovaPopupMenu.Fold? = null) = row(
        menu, DrawerDock.folderKey(group.id), R.string.drawer_dock_move, R.string.drawer_dock_move_back, fold
    )

    private fun row(menu: SupernovaPopupMenu, key: String, add: Int, remove: Int, fold: SupernovaPopupMenu.Fold?) {
        val extras = DrawerExtras.of(viewModel.state.value.prefs)
        val dock = extras.dock
        if (!dock.enabled || !drawer.isVisible) return
        val tab = drawer.dockTab
        if (dock.holds(tab, key)) {
            menu.addRow(context.getString(remove), R.drawable.ic_menu_remove_item) {
                viewModel.set(Pref.drawerExtras, extras.copy(dock = dock.withRemoved(tab, key)).encode())
                onRemoved(dock)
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
