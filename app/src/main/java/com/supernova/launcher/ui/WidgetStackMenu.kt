package com.supernova.launcher.ui

import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import com.google.android.material.snackbar.Snackbar
import com.supernova.launcher.R
import com.supernova.launcher.data.LauncherItem
import com.supernova.launcher.data.WidgetStacks
import com.supernova.launcher.data.isBlurPanel

// Nebula: a widget's long-press rows for its stack (WidgetStacks).
class WidgetStackMenu(
    private val activity: AppCompatActivity,
    private val viewModel: LauncherViewModel,
    private val widgets: WidgetController,
    private val dock: View
) {
    fun addRows(menu: SupernovaPopupMenu, item: LauncherItem) {
        val size = WidgetStacks.of(item).size
        if (size in 1 until WidgetStacks.MAX && !item.isBlurPanel) {
            menu.addRow(activity.getString(R.string.stack_add), R.drawable.ic_menu_add) { widgets.addToStack(item) }
        }
        if (size > 1) {
            menu.addRow(activity.getString(R.string.stack_remove_one), R.drawable.ic_menu_remove) { removeShown(item) }
        }
        if (WidgetStacks.isStack(item)) {
            menu.addRow(activity.getString(R.string.stack_settings), R.drawable.ic_menu_settings) {
                StackSettingsDialog(activity, viewModel, widgets).show(item)
            }
        }
    }

    // What the menu's Remove takes: the whole stack, and it says so.
    fun removeLabel(item: LauncherItem): String =
        activity.getString(if (WidgetStacks.isStack(item)) R.string.stack_remove else R.string.remove)

    // Its host id is kept while the Undo bar shows, as a removed widget's is.
    private fun removeShown(item: LauncherItem) {
        val index = widgets.shownIn(item)
        val removed = WidgetStacks.of(item).getOrNull(index) ?: return
        viewModel.editStack(item.id) { it - removed }
        if (!viewModel.state.value.prefs.undoRemove) {
            widgets.releaseId(removed.appWidgetId)
            return
        }
        val bar = Snackbar.make(activity.findViewById(android.R.id.content), R.string.item_removed, UNDO_MS)
            .setAction(R.string.undo) {
                viewModel.editStack(item.id) { it.toMutableList().apply { add(index.coerceAtMost(size), removed) } }
            }
        if (dock.isVisible) bar.anchorView = dock
        bar.addCallback(object : Snackbar.Callback() {
            override fun onDismissed(transientBottomBar: Snackbar?, event: Int) {
                if (event != DISMISS_EVENT_ACTION) widgets.releaseId(removed.appWidgetId)
            }
        })
        bar.show()
    }

    private companion object {
        const val UNDO_MS = 4000
    }
}
