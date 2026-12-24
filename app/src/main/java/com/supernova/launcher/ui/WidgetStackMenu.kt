package com.supernova.launcher.ui

import android.view.View
import androidx.appcompat.app.AppCompatActivity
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
            // The one showing as the menu opens, which its other rows are
            // about too: the stack may have turned by itself by the tap.
            val shown = widgets.shownIn(item)
            menu.addRow(activity.getString(R.string.stack_remove_one), R.drawable.ic_menu_remove) {
                removeOne(item, shown)
            }
        }
    }

    // What the menu's Remove takes: the whole stack, and it says so.
    fun removeLabel(item: LauncherItem): String =
        activity.getString(if (WidgetStacks.isStack(item)) R.string.stack_remove else R.string.remove)

    // Its host id is kept while the Undo bar shows, as a removed widget's is.
    private fun removeOne(item: LauncherItem, index: Int) {
        val removed = WidgetStacks.of(item).getOrNull(index) ?: return
        viewModel.editStack(item.id) { it - removed }
        if (!UndoBar.afterRemove(viewModel.state.value.prefs)) {
            widgets.releaseId(removed.appWidgetId)
            return
        }
        val host = activity.findViewById<View>(android.R.id.content)
        val bar = UndoBar.make(host, activity.getString(R.string.item_removed), anchor = dock) {
            viewModel.editStack(item.id) { it.toMutableList().apply { add(index.coerceAtMost(size), removed) } }
        }
        bar.addCallback(object : Snackbar.Callback() {
            override fun onDismissed(transientBottomBar: Snackbar?, event: Int) {
                if (event != DISMISS_EVENT_ACTION) widgets.releaseId(removed.appWidgetId)
            }
        })
        bar.show()
    }
}
