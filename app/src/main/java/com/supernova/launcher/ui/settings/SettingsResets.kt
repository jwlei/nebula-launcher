package com.supernova.launcher.ui.settings

import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.google.android.material.snackbar.BaseTransientBottomBar
import com.google.android.material.snackbar.Snackbar
import com.supernova.launcher.R
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.ui.LauncherViewModel
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

// Nebula: putting settings back to their defaults (E2). A row's long press
// offers its own default in a menu at the row; a page's More menu resets
// every row on it. Either way a bar offers Undo, which writes the rows back
// to the prefs from just before.
class SettingsResets(
    private val activity: AppCompatActivity,
    private val viewModel: LauncherViewModel,
    // Shows a one-line menu at the view, and what a pick does.
    private val menu: (View, List<CharSequence>, (Int) -> Unit) -> Unit,
    // Where the Undo bar shows.
    private val host: () -> View,
    // Nebula: true while a reset and its Undo bar are under way, false
    // after. A reset of the Settings colours recreates the page, which
    // would stop the reset partway and take its Undo with it, so the
    // activity holds that until the bar is gone.
    val hold: (Boolean) -> Unit = {},
    // Nebula: what the bar sits above (the Settings/Theme tabs, when shown),
    // so it doesn't cover them.
    private val anchor: () -> View? = { null }
) {
    val defaults by lazy { RowReset.defaults(activity) }

    fun offerRow(row: SettingItem, view: View) {
        val label = RowReset.label(activity, row, RowReset.defaultOf(row, prefs(), defaults)) ?: return
        val name = rowName(row)
        menu(view, listOf(activity.getString(R.string.reset_row, label))) {
            reset(listOf(row), activity.getString(R.string.reset_row_done, name))
        }
    }

    fun offerPage(section: SettingsSection, anchor: View) {
        menu(anchor, listOf(activity.getString(R.string.reset_page))) {
            val rows = RowReset.changed(section.items, prefs(), defaults)
            if (rows.isEmpty()) {
                Toast.makeText(activity, R.string.reset_page_nothing, Toast.LENGTH_SHORT).show()
            } else {
                reset(rows, activity.getString(R.string.reset_page_done))
            }
        }
    }

    private fun reset(rows: List<SettingItem>, done: String) {
        val before = prefs()
        hold(true)
        activity.lifecycleScope.launch {
            if (RowReset.toDefaults(rows, defaults, ::prefs, updates()) == 0) {
                hold(false)
                return@launch
            }
            Snackbar.make(host(), done, Snackbar.LENGTH_LONG)
                .apply { anchorView = anchor() }
                .setAction(R.string.undo) {
                    activity.lifecycleScope.launch {
                        RowReset.run(rows, before, ::prefs, updates())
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

    // Nebula: an override started from what is drawn (OverrideStart); Undo
    // writes what it had kept back.
    fun offerUndo(undo: (LauncherPrefs) -> List<com.supernova.launcher.data.PrefWrite<*>>) {
        Snackbar.make(host(), R.string.override_started_as_shown, Snackbar.LENGTH_LONG)
            .apply { anchorView = anchor() }
            .setAction(R.string.undo) { viewModel.setAll(undo(prefs())) }
            .show()
    }

    // Nebula (F2): a change kept outside the prefs (one folder's own look),
    // and what puts it back.
    fun offerUndoOf(done: CharSequence, undo: () -> Unit) {
        Snackbar.make(host(), done, Snackbar.LENGTH_LONG)
            .apply { anchorView = anchor() }
            .setAction(R.string.undo) { undo() }
            .show()
    }

    // A one-line menu at the view, as a row's reset is offered.
    fun offerOne(view: View, label: CharSequence, pick: () -> Unit) = menu(view, listOf(label)) { pick() }

    private fun prefs(): LauncherPrefs = viewModel.state.value.prefs

    private fun updates() = viewModel.state.map { it.prefs }

    private fun rowName(row: SettingItem): CharSequence = when {
        row is SettingItem.Toggle && row.titleText != null -> row.titleText
        row is SettingItem.Row && row.titleText != null -> row.titleText
        row.title != 0 -> activity.getString(row.title)
        else -> ""
    }
}
