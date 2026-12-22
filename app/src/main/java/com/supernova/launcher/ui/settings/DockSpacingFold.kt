package com.supernova.launcher.ui.settings

import android.content.Context
import com.supernova.launcher.R
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.ui.LauncherViewModel
import com.supernova.launcher.ui.theme.SurfaceSpacing

// Nebula (H2): the Dock page's "Padding & margins", one fold: its bottom
// margin, then the icons' room (side, top, bottom) and, with a
// background, the background's own (side, top, bottom). The icons' side is
// one row over the two values the page had a row each for (DockSidePadding).
internal object DockSpacingFold {

    // barUnder: why a row does nothing while the search bar is under the dock.
    fun rows(
        context: Context,
        viewModel: LauncherViewModel,
        bgHidden: (LauncherPrefs) -> SettingItem.HiddenBy?,
        barUnder: (LauncherPrefs) -> Int?
    ): List<SettingItem> {
        val spacing = SpacingRows(context, viewModel)
        val background = spacing.dockBackground().mapIndexed { index, row ->
            // Behind the navigation bar the background runs to the
            // screen's sides and bottom; its top still has room to give. A
            // search bar under the dock keeps it off the navigation bar.
            val underNav = index != 1 // all but the top padding
            row.hiddenWhen {
                val behindNav = it.dockBgBehindNav && barUnder(it) == null
                bgHidden(it) ?: needsOff(R.string.dock_bg_behind_nav, underNav && behindNav)
            }
        }
        return SettingsFold.of(
            R.string.padding_margins,
            summary = { summary(context, it) },
            rows = listOf(
                spacing.dockBottomMargin(barUnder),
                SettingsFold.label(R.string.dock_spacing_icons)
            ) + spacing.dockIcons() +
                SettingsFold.label(R.string.dock_spacing_background) { bgHidden(it) == null } +
                background
        )
    }

    // The icons' side, top and bottom, as the fold's closed value.
    private fun summary(context: Context, prefs: LauncherPrefs): String = SettingsFold.named(
        context,
        R.string.spacing_side to DockSidePadding.of(prefs),
        R.string.tab_bar_top to prefs.dockPaddingV,
        R.string.tab_bar_bottom to SurfaceSpacing.dockBottomPadding(prefs)
    )
}
