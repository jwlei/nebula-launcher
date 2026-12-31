package com.jwlei.nebula.ui

import android.content.Context
import android.view.View
import android.widget.Toast
import com.jwlei.nebula.R
import com.jwlei.nebula.data.DrawerDock
import com.jwlei.nebula.data.DrawerExtras
import com.jwlei.nebula.data.DrawerGroup
import com.jwlei.nebula.data.LaunchableApp
import com.jwlei.nebula.data.adding

// Nebula: the drawer dock's rows in a drawer app's or folder's menu, while the
// drawer is open and its dock on; for the tab showing, when each tab has its
// own. While the drawer is locked they say so (DrawerLock).
// window: a view in the window that is said in, as DrawerLock's.
// onRemoved hears the dock as it was before one came off, for an Undo.
class DrawerDockRows(
    private val context: Context,
    private val viewModel: LauncherViewModel,
    private val drawer: DrawerController,
    private val window: View? = null,
    private val onRemoved: (DrawerDock) -> Unit = {}
) {

    // fold: the menu's Add to, which takes the adding row as "Dock".
    // offerAdd false: only Remove from the dock, for a menu whose Add to
    // leaves the dock to a drag (an app's, which has Tab there instead).
    fun app(
        menu: NebulaPopupMenu,
        app: LaunchableApp,
        fold: NebulaPopupMenu.Fold? = null,
        offerAdd: Boolean = true
    ) {
        val key = DrawerDock.appKey(app.userSerial, app.packageName, app.className)
        if (offerAdd || held(key)) row(menu, key, R.string.drawer_dock_add, R.string.drawer_dock_remove, fold)
    }

    private fun held(key: String): Boolean {
        val dock = DrawerExtras.of(viewModel.state.value.prefs).dock
        return dock.enabled && drawer.isVisible && dock.holds(drawer.dockTab, key)
    }

    fun folder(menu: NebulaPopupMenu, group: DrawerGroup, fold: NebulaPopupMenu.Fold? = null) = row(
        menu, DrawerDock.folderKey(group.id), R.string.drawer_dock_move, R.string.drawer_dock_move_back, fold
    )

    private fun guarded(action: () -> Unit) = DrawerLock.guarded(context, viewModel, { window }, action)

    private fun row(menu: NebulaPopupMenu, key: String, add: Int, remove: Int, fold: NebulaPopupMenu.Fold?) {
        val extras = DrawerExtras.of(viewModel.state.value.prefs)
        val dock = extras.dock
        if (!dock.enabled || !drawer.isVisible ) return
        val tab = drawer.dockTab
        if (dock.holds(tab, key)) {
            val onRemove = guarded {
                viewModel.editDrawerDock { withRemoved(tab, key) }
                onRemoved(dock)
            }
            menu.addRow(context.getString(remove), R.drawable.ic_menu_remove_item, onRemove, MenuPlace.CONTEXT)
        } else {
            val onAdd = guarded {
                val columns = drawer.dockColumns()
                val rules = DrawerDockPanels.rules(context, viewModel.state.value.prefs)
                if (dock.adding(tab, key, columns, rules) == null) {
                    PillToast.makeText(context, R.string.drawer_dock_full, Toast.LENGTH_SHORT).show()
                } else {
                    viewModel.addToDrawerDock(tab, key, columns, rules)
                }
            }
            if (fold != null) {
                fold.add(
                    context.getString(R.string.add_to_dock_short), R.drawable.ic_menu_add, onAdd, context.getString(add)
                )
            } else {
                menu.addRow(context.getString(add), R.drawable.ic_menu_add, onAdd)
            }
        }
    }
}
