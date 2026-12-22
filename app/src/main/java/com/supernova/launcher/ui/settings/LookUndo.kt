package com.supernova.launcher.ui.settings

import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.google.android.material.snackbar.BaseTransientBottomBar
import com.google.android.material.snackbar.Snackbar
import com.supernova.launcher.R
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.data.PrefRevert
import com.supernova.launcher.data.PrefWrite
import com.supernova.launcher.ui.LauncherViewModel
import com.supernova.launcher.ui.UndoBar
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

// Nebula: a whole look put on at once (a preset, a theme, Reset all colors),
// then a bar with Undo, which writes back every setting it changed. Held as
// a page reset is (SettingsResets.hold): the new accent recreates Settings,
// which would take the bar with it before Undo could be tapped. The
// Automatic backup the look saves first stays the way back after the bar.
class LookUndo(
    private val activity: AppCompatActivity,
    private val viewModel: LauncherViewModel,
    private val hold: (Boolean) -> Unit,
    // Where the bar shows, and what it sits above (the tabs, when shown).
    private val host: () -> View,
    private val anchor: () -> View?
) {

    // writes: what the look writes, worked out from the prefs as they are
    // now; apply puts it on and says whether it could. A failure says
    // `failed` and offers nothing.
    fun putOn(done: CharSequence, failed: CharSequence, writes: List<PrefWrite<*>>, apply: suspend () -> Boolean) {
        val back = PrefRevert.of(writes, prefs())
        hold(true)
        activity.lifecycleScope.launch {
            if (apply()) {
                offer(done, back)
            } else {
                hold(false)
                Toast.makeText(activity.applicationContext, failed, Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun offer(done: CharSequence, back: List<PrefWrite<*>>) {
        Snackbar.make(host(), done, UndoBar.DURATION_MS)
            .apply { anchorView = anchor() }
            .setAction(R.string.undo) {
                activity.lifecycleScope.launch {
                    val now = prefs()
                    viewModel.setAll(back)
                    // Let go once the writes are back, so Settings is made
                    // again once, in the look from before.
                    withTimeoutOrNull(WRITE_WAIT_MS) { viewModel.state.map { it.prefs }.first { it != now } }
                    hold(false)
                }
            }
            .addCallback(object : BaseTransientBottomBar.BaseCallback<Snackbar>() {
                override fun onDismissed(transientBottomBar: Snackbar?, event: Int) {
                    if (event != DISMISS_EVENT_ACTION) hold(false)
                }
            })
            .show()
    }

    private fun prefs(): LauncherPrefs = viewModel.state.value.prefs

    private companion object {
        const val WRITE_WAIT_MS = 1500L
    }
}
