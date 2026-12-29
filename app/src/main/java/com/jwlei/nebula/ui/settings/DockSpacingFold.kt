package com.jwlei.nebula.ui.settings

import android.content.Context
import com.jwlei.nebula.R
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.ui.DockWidth
import com.jwlei.nebula.ui.LauncherViewModel
import com.jwlei.nebula.ui.theme.SurfaceSpacing

// Nebula (H2): the Dock page's "Padding & margins", one fold: under Margin a
// row that leads to the bottom one on the Home screen page (Space below dock,
// HomeChromeRows), then the icons' room (side, top, bottom) and, with a
// background, how far that reaches over and under them. What stands the dock
// in from the sides is its Width, over the fold (BarSizeRows).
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
        val reach = spacing.dockBackground().mapIndexed { index, row ->
            // Behind the navigation bar the background runs to the
            // screen's sides and bottom; its top still has room to give. A
            // search bar under the dock keeps it off the navigation bar.
            val underNav = index != 0 // all but the top padding
            row.hiddenWhen {
                bgHidden(it) ?: needsOff(R.string.dock_bg_behind_nav, underNav && behindNav(it, barUnder))
            }
        }
        // With no background the icons' side is the dock's Width.
        val (iconSide, iconEnds) = spacing.dockIcons().partition { it.title == R.string.dock_padding_side }
        return SettingsFold.of(
            R.string.padding_margins,
            summary = { summary(context, it) },
            rows = listOf(
                SettingsFold.label(R.string.widget_margin, below::shownIn),
                below,
                SettingsFold.label(R.string.dock_spacing_icons)
            ) + iconSide.map { it.hiddenWhen(bgHidden) } + iconEnds +
                SettingsFold.label(R.string.dock_spacing_background) { bgHidden(it) == null } +
                reach
        )
    }

    // Whether the background runs behind the navigation bar, from side to
    // side of the screen: it then has no width to set.
    fun behindNav(prefs: LauncherPrefs, barUnder: (LauncherPrefs) -> Int?): Boolean =
        prefs.dock.dockBgBehindNav && barUnder(prefs) == null

    // The icons' side, top and bottom, as the fold's closed value.
    private fun summary(context: Context, prefs: LauncherPrefs): String = SettingsFold.named(
        context,
        R.string.spacing_side to DockWidth.inset(prefs),
        R.string.tab_bar_top to prefs.dock.dockPaddingV,
        R.string.tab_bar_bottom to SurfaceSpacing.dockBottomPadding(prefs)
    )
}
