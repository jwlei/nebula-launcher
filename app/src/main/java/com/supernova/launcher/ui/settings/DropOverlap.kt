package com.supernova.launcher.ui.settings

import android.content.Context
import androidx.annotation.StringRes
import com.supernova.launcher.R
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.data.Pref
import com.supernova.launcher.data.PrefWrite
import com.supernova.launcher.ui.LauncherViewModel

// Nebula: what an item may be dropped or resized on top of, on a page, in the home
// screen's dock (DockSpans.Overlap) and in the drawer's (DrawerDockRules): one choice over two stored
// switches, over widgets (widgetOverlap) and over anything (overlapWhenPlacing),
// so an older layout or backup reads the same. Over anything wins, so both on
// reads as that, and stays stored as it is until something is picked.
internal enum class DropOverlap(
    @StringRes val label: Int,
    private val widgets: Boolean,
    private val anything: Boolean
) {
    NOT_ALLOWED(R.string.drop_overlap_none, widgets = false, anything = false),
    WIDGETS(R.string.drop_overlap_widgets, widgets = true, anything = false),
    ANYTHING(R.string.drop_overlap_anything, widgets = false, anything = true);

    fun writes(): List<PrefWrite<Boolean>> = listOf(
        PrefWrite(Pref.widgetOverlap, widgets),
        PrefWrite(Pref.overlapWhenPlacing, anything)
    )

    companion object {
        fun of(prefs: LauncherPrefs): DropOverlap = when {
            prefs.overlapWhenPlacing -> ANYTHING
            prefs.widgetOverlap -> WIDGETS
            else -> NOT_ALLOWED
        }

        // The row, on Language and app as it goes for the pages and both
        // docks alike; their pages lead to it (SeeAlso).
        fun row(context: Context, rows: SettingsCatalogue.Rows, viewModel: LauncherViewModel): SettingItem =
            rows.choice(
                R.string.drop_overlap, entries, ::of, { it.label },
                { context.getString(R.string.drop_overlap_where, context.getString(of(it).label)) }
            ) { viewModel.setAll(it.writes()) }
                // Nothing is dropped on a locked layout.
                .blockedWhen { prefs -> R.string.desktop_locked_toast.takeIf { prefs.desktopLocked } }
    }
}
