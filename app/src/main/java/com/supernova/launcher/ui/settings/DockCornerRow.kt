package com.supernova.launcher.ui.settings

import android.content.Context
import com.supernova.launcher.R
import com.supernova.launcher.data.LauncherPreferences
import com.supernova.launcher.ui.DockPill
import com.supernova.launcher.ui.LauncherViewModel

// Nebula (H1): the dock's one Corner radius, ending at Full, the pill
// (DockPill.cornerDp), in place of Pill shape, Pill radius and
// Background radius.
internal object DockCornerRow {

    fun row(context: Context, viewModel: LauncherViewModel): SettingItem = SettingItem.Slider(
        R.string.style_corner_radius, min = 0, max = DockPill.FULL_DP,
        get = DockPill::cornerDp,
        set = { viewModel.setAll(DockPill.cornerWrites(viewModel.state.value.prefs, it)) },
        display = { dp ->
            if (dp >= DockPill.FULL_DP) context.getString(R.string.dock_corner_full)
            else context.getString(R.string.padding_dp_value, dp)
        },
        preview = { prefs, dp -> LauncherPreferences.applied(prefs, DockPill.cornerWrites(prefs, dp)) }
    ).searchableBy(R.string.dock_corner_keywords)
}
