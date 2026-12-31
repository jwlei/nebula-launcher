package com.jwlei.nebula.ui

import android.content.Intent
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import com.jwlei.nebula.R
import com.jwlei.nebula.SettingsActivity

// Nebula: the dock's own long-press menu, folded or expanded: held on an
// empty slot or on the bar around its icons, where nothing else has a menu.
//
// open: shows a menu at the anchor with the rows `rows` puts in it.
class DockMenu(
    private val activity: AppCompatActivity,
    private val fold: DockFold,
    private val open: (anchor: View, rows: (NebulaPopupMenu) -> Unit) -> Unit
) {

    // The bar is told apart by name for a screen reader, which stops on it
    // now that it has a long press.
    fun attachToBar(bar: View) {
        bar.contentDescription = activity.getString(R.string.settings_section_dock)
        attach(bar)
    }

    fun attach(view: View) = view.setOnLongClickListener { held ->
        open(held, ::addRows)
        true
    }

    private fun addRows(menu: NebulaPopupMenu) {
        // Only on a dock that expands.
        if (fold.takes(DockFold.Event.TOGGLE)) {
            val (label, icon) = if (fold.expanded) {
                R.string.dock_fold_action to R.drawable.ic_gesture_down
            } else {
                R.string.dock_expand_action to R.drawable.ic_gesture_up
            }
            // The menu is gone by the tap, and with it its hold on the dock.
            menu.addRow(activity.getString(label), icon) { fold.on(DockFold.Event.TOGGLE) }
        }
        menu.addRow(activity.getString(R.string.dock_settings), R.drawable.ic_menu_settings) {
            activity.startActivity(
                Intent(activity, SettingsActivity::class.java)
                    .putExtra(SettingsActivity.EXTRA_SECTION_TITLE_RES, R.string.settings_section_dock)
            )
        }
    }
}
