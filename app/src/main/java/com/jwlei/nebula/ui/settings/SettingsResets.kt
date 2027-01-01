package com.jwlei.nebula.ui.settings

import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.google.android.material.snackbar.BaseTransientBottomBar
import com.google.android.material.snackbar.Snackbar
import com.jwlei.nebula.R
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.ui.LauncherViewModel
import com.jwlei.nebula.ui.PillBar
import com.jwlei.nebula.ui.UndoBar
import com.jwlei.nebula.ui.destructive
import com.jwlei.nebula.ui.outlinedDialog
import com.jwlei.nebula.ui.PillToast
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

// Nebula: putting settings back to their defaults (E2): a page's More menu
// resets every row on it, after a question that says how many (one tap in a
// menu was too easy to make by mistake), and a bar offers Undo, which writes
// the rows back to the prefs from just before.
class SettingsResets(
    private val activity: AppCompatActivity,
    private val viewModel: LauncherViewModel,
    // Shows a one-line menu at the view, and what a pick does.
    private val menu: (View, List<CharSequence>, (Int) -> Unit) -> Unit,
    // Where the Undo bar shows.
    private val host: () -> View,
    // Nebula: true while a reset and its Undo bar are under way. Resetting the
    // Settings colours recreates the page, which would stop the reset partway
    // and take its Undo along, so the activity holds that until the bar is gone.
    val hold: (Boolean) -> Unit = {}
) {
    val defaults by lazy { RowReset.defaults(activity) }

    fun offerPage(section: SettingsSection, anchor: View) {
        menu(anchor, listOf(activity.getString(R.string.reset_page))) {
            // Not those with a place of their own elsewhere (ownPlace), which
            // this page doesn't show: it took a lock off unsaid.
            val rows = RowReset.changed(section.items.filter { it.ownPlace == null }, prefs(), defaults)
            if (rows.isEmpty()) {
                PillToast.makeText(activity, R.string.reset_page_nothing, Toast.LENGTH_SHORT).show()
            } else {
                confirm(rows.size) { reset(rows, activity.getString(R.string.reset_page_done)) }
            }
        }
    }

    // One row of Changed settings, from a hold on it. No question first: it
    // is one row, named in the bar that offers Undo.
    fun offerRow(row: SettingItem, name: CharSequence, anchor: View) =
        offerOne(anchor, activity.getString(R.string.reset)) { resetOne(row, name) }

    // A row held to reset it (HoldToReset): at once, as the bar offers Undo.
    // over: a view in the window it is in, for that bar.
    fun resetHeld(row: SettingItem, name: CharSequence, over: View = host()) {
        if (RowReset.changed(listOf(row), prefs(), defaults).isEmpty()) {
            PillToast.makeText(activity, R.string.reset_row_nothing, Toast.LENGTH_SHORT).show()
        } else {
            resetOne(row, name, over)
        }
    }

    private fun resetOne(row: SettingItem, name: CharSequence, over: View = host()) {
        val parts = listOf(name, activity.getString(R.string.option_default))
        reset(listOf(row), parts.joinToString(activity.getString(R.string.separator)), over)
    }

    private fun confirm(count: Int, onYes: () -> Unit) {
        outlinedDialog(activity)
            .setTitle(R.string.reset_page_q)
            .setMessage(activity.resources.getQuantityString(R.plurals.reset_page_confirm, count, count))
            .setPositiveButton(R.string.reset) { _, _ -> onYes() }
            .setNegativeButton(R.string.cancel, null)
            .show()
            .destructive()
    }

    private fun reset(rows: List<SettingItem>, done: String, over: View = host()) {
        val before = prefs()
        hold(true)
        activity.lifecycleScope.launch {
            if (RowReset.toDefaults(rows, defaults, ::prefs, updates) == 0) {
                hold(false)
                return@launch
            }
            PillBar.make(over, done, UndoBar.DURATION_MS)
                .setAction(R.string.undo) {
                    activity.lifecycleScope.launch {
                        RowReset.run(rows, before, ::prefs, updates)
                        hold(false)
                    }
                }
                .addCallback(releaseOnDismiss())
                .show()
        }
    }

    // Undo lets go once its writes are back; any other way the bar goes
    // lets go at once.
    private fun releaseOnDismiss() = object : BaseTransientBottomBar.BaseCallback<Snackbar>() {
        override fun onDismissed(transientBottomBar: Snackbar?, event: Int) {
            if (event != DISMISS_EVENT_ACTION) hold(false)
        }
    }

    // Nebula (F2): a change kept outside the prefs (one folder's own look),
    // and what puts it back.
    fun offerUndoOf(done: CharSequence, undo: () -> Unit) {
        PillBar.make(host(), done, UndoBar.DURATION_MS)
            .setAction(R.string.undo) { undo() }
            .show()
    }

    // A one-line menu at the view, as a row's reset is offered.
    fun offerOne(view: View, label: CharSequence, pick: () -> Unit) = menu(view, listOf(label)) { pick() }

    private fun prefs(): LauncherPrefs = viewModel.state.value.prefs

    private val updates = viewModel.state.map { it.prefs }
}
