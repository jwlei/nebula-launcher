package com.jwlei.nebula.ui.settings

import android.content.Context
import com.jwlei.nebula.R
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.ui.LauncherViewModel
import com.jwlei.nebula.ui.theme.SurfaceSpacing

// Nebula (H2): the Dock page's "Padding & margins", one fold: its margins,
// the background's side one, then a row that leads to the bottom one on the
// Home screen page (Space below dock, HomeChromeRows), then the icons' room
// (side, top, bottom) and, with a background, how far that
// reaches over and under them. The icons' side is
// one row over the two values the page had a row each for (DockSidePadding).
internal object DockSpacingFold {

    // barUnder: why a row does nothing while the search bar is under the dock.
    // below: the row that leads to Space below dock.
    fun rows(
        context: Context,
        viewModel: LauncherViewModel,
        bgHidden: (LauncherPrefs) -> SettingItem.HiddenBy?,
        barUnder: (LauncherPrefs) -> Int?,
        below: SettingItem
    ): List<SettingItem> {
        val spacing = SpacingRows(context, viewModel)
        val (side, reach) = spacing.dockBackground().mapIndexed { index, row ->
            // Behind the navigation bar the background runs to the
            // screen's sides and bottom; its top still has room to give. A
            // search bar under the dock keeps it off the navigation bar.
            val underNav = index != 1 // all but the top padding
            row.hiddenWhen {
                val behindNav = it.dock.dockBgBehindNav && barUnder(it) == null
                bgHidden(it) ?: needsOff(R.string.dock_bg_behind_nav, underNav && behindNav)
            }
        }.let { it.take(1) to it.drop(1) }
        return SettingsFold.of(
            R.string.padding_margins,
            summary = { summary(context, it) },
            rows = listOf(SettingsFold.label(R.string.widget_margin)) + side + listOf(
                below,
                SettingsFold.label(R.string.dock_spacing_icons)
            ) + spacing.dockIcons() +
                SettingsFold.label(R.string.dock_spacing_background) { bgHidden(it) == null } +
                reach
        )
    }

    // The icons' side, top and bottom, as the fold's closed value.
    private fun summary(context: Context, prefs: LauncherPrefs): String = SettingsFold.named(
        context,
        R.string.spacing_side to DockSidePadding.of(prefs),
        R.string.tab_bar_top to prefs.dock.dockPaddingV,
        R.string.tab_bar_bottom to SurfaceSpacing.dockBottomPadding(prefs)
    )
}
