package com.supernova.launcher.ui.settings

import android.content.Context
import com.supernova.launcher.R
import com.supernova.launcher.data.LauncherPreferences
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.ui.DockPill
import com.supernova.launcher.ui.DockShape
import com.supernova.launcher.ui.LauncherViewModel

// Nebula (H1): the dock's one Corner radius, ending at Full
// (DockPill.cornerDp). It replaced Pill shape, Pill radius and Background
// radius, which still find it in search. Round bottom corners, under it,
// says whether the bottom ones take it too: the bar set that as well once
// (Full round, anything less square), so the dock changed shape one step
// down from Full.
internal object DockCornerRow {

    fun row(context: Context, viewModel: LauncherViewModel): SettingItem = SettingItem.Slider(
        R.string.style_corner_radius, min = 0, max = DockPill.FULL_DP,
        get = DockPill::cornerDp,
        set = { viewModel.setAll(DockPill.cornerWrites(viewModel.state.value.prefs, it)) },
        display = { label(context, viewModel.state.value.prefs, it) },
        preview = { prefs, dp -> LauncherPreferences.applied(prefs, DockPill.cornerWrites(prefs, dp)) }
    ).searchableBy(R.string.dock_corner_keywords)

    // Hidden for a dock off the bottom edge, where all four corners are the
    // radius's either way; Draw behind navigation bar is one way to it.
    // bgHidden: why the dock has no background to round. It hides the bar too,
    // so the switch never shows without the bar it goes on from.
    fun bottom(viewModel: LauncherViewModel, bgHidden: (LauncherPrefs) -> SettingItem.HiddenBy?): SettingItem =
        SettingItem.Toggle(
            R.string.dock_round_bottom,
            get = { it.dockBgPill },
            set = { viewModel.setAll(DockPill.bottomWrites(viewModel.state.value.prefs, it)) },
            subtitle = R.string.dock_round_bottom_summary
        ).hiddenWhen { bgHidden(it) ?: needsOn(R.string.dock_bg_behind_nav, !atBottomEdge(it)) }
            .searchableBy(R.string.dock_round_bottom_keywords)
            .apply { goesOn = true }

    // Full is a pill only where the bottom corners are as round.
    private fun label(context: Context, prefs: LauncherPrefs, dp: Int): String = when {
        dp < DockPill.FULL_DP -> context.getString(R.string.padding_dp_value, dp)
        DockPill.squareBottom(prefs, atBottomEdge(prefs)) -> context.getString(R.string.dock_corner_full_top)
        else -> context.getString(R.string.dock_corner_full)
    }

    private fun atBottomEdge(prefs: LauncherPrefs): Boolean = DockShape.edgesWhenOn(prefs).toBottom
}
