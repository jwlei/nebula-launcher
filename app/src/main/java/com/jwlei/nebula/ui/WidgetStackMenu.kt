package com.jwlei.nebula.ui

import android.view.View
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.snackbar.Snackbar
import com.jwlei.nebula.R
import com.jwlei.nebula.data.LauncherItem
import com.jwlei.nebula.data.WidgetStacks
import com.jwlei.nebula.data.isBlurPanel

// Nebula: a widget's long-press rows for its stack (WidgetStacks).
class WidgetStackMenu(
    private val activity: AppCompatActivity,
    private val viewModel: LauncherViewModel,
    private val widgets: WidgetController,
    private val dock: View
) {
    fun addRows(menu: NebulaPopupMenu, item: LauncherItem) {
        val size = WidgetStacks.of(item).size
        if (size in 1 until WidgetStacks.MAX && !item.isBlurPanel) {
            menu.addRow(activity.getString(R.string.stack_add), R.drawable.ic_menu_add, action = guarded {
                widgets.addToStack(item)
            })
        }
        if (size > 1) {
            menu.addRow(activity.getString(R.string.stack_order), R.drawable.ic_drag_handle, action = guarded {
                StackOrderSheet(activity, viewModel, item).show()
            })
            // The one showing as the menu opens, which its other rows are
            // about too: the stack may have turned by itself by the tap.
            val shown = widgets.shownIn(item)
            menu.addRow(activity.getString(R.string.stack_remove_one), R.drawable.ic_menu_remove, action = guarded {
                removeOne(item, shown)
            })
        }
    }

    private fun guarded(action: () -> Unit) = DesktopLock.guarded(activity, viewModel, action = action)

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
