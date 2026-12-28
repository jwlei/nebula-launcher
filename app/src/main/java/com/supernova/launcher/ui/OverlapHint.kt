package com.supernova.launcher.ui

import android.content.Context
import android.content.Intent
import android.view.View
import androidx.core.content.edit
import com.supernova.launcher.R
import com.supernova.launcher.SettingsActivity
import com.supernova.launcher.data.DockSpans
import com.supernova.launcher.data.LauncherPrefs

// Nebula: the first time something is dropped on, or resized or nudged into,
// another item while Overlapping apps and widgets is Not allowed, a tip says
// they can overlap, with a button to the setting. Told once, as the swipes'
// tips are, and kept with them on this device only (GestureHintStore).
internal object OverlapHint {

    // Whether it is due. Over widgets only is a choice made: nothing to tell.
    fun due(prefs: LauncherPrefs, told: Boolean): Boolean =
        !told && !prefs.desktopLocked && DockSpans.Overlap.of(prefs) == DockSpans.Overlap.NONE

    // True when it was told, in place of whatever else would say why.
    fun tell(context: Context, viewModel: LauncherViewModel): Boolean {
        val activity = PackageLock.activityOf(context)
        val host = activity?.findViewById<View>(android.R.id.content)
        val store = context.getSharedPreferences(GestureHintStore.FILE, Context.MODE_PRIVATE)
        if (host == null || !due(viewModel.state.value.prefs, store.getBoolean(TOLD, false))) return false
        store.edit { putBoolean(TOLD, true) }
        val bar = PillBar.make(host, R.string.hint_overlap, DURATION_MS)
            .setAction(R.string.open_settings) {
                activity.startActivity(
                    Intent(activity, SettingsActivity::class.java)
                        .putExtra(SettingsActivity.EXTRA_SECTION_TITLE_RES, R.string.settings_section_home)
                        .putExtra(SettingsActivity.EXTRA_HIGHLIGHT_TITLE_RES, R.string.drop_overlap)
                )
            }
        with(DesktopLock) { bar.overOverlays(host) }.show()
        return true
    }

    private const val TOLD = "overlap_told"

    // Long enough to read it and reach the button: it comes only once.
    private const val DURATION_MS = 7000
}
