package com.supernova.launcher.ui.settings

import androidx.annotation.StringRes
import com.supernova.launcher.R
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.data.Pref
import com.supernova.launcher.data.PrefWrite

// Nebula: what an item may be dropped on top of, one choice over the two
// switches it was: over widgets (widgetOverlap) and over anything
// (overlapWhenPlacing). Both are stored as they were, so a layout or a
// backup from before reads the same. Over anything holds for a drop
// whatever the other says, so both on reads as that, and stays stored as
// it is until something is picked.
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
    }
}
