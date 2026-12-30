package com.jwlei.nebula.ui.settings

import android.content.Context
import com.jwlei.nebula.R
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.ui.DockWidth
import com.jwlei.nebula.ui.LauncherViewModel
import com.jwlei.nebula.ui.theme.SurfaceSpacing

// Nebula (H2): the Dock page's "Padding & margins", one fold: under Margin a
// row that leads to the bottom one on the Home screen page (Space below dock,
// HomeChromeRows), then the icons' room: side, between rows, top and bottom.
// What stands the dock in from the sides is its Width, over the fold
// (BarSizeRows).
internal object DockSpacingFold {

    // below: the row that leads to Space below dock.
    fun rows(
        context: Context,
        viewModel: LauncherViewModel,
        bgHidden: (LauncherPrefs) -> SettingItem.HiddenBy?,
        below: SettingItem
    ): List<SettingItem> {
        val spacing = SpacingRows(context, viewModel)
        // With no background the icons' side is the dock's Width.
        val (iconSide, others) = spacing.dockIcons().partition { it.title == R.string.dock_padding_side }
        return SettingsFold.of(
            R.string.padding_margins,
            summary = { summary(context, it) },
            rows = listOf(
                SettingsFold.label(R.string.widget_margin, below::shownIn),
                below,
                SettingsFold.label(R.string.dock_spacing_icons)
            ) + iconSide.map { it.hiddenWhen(bgHidden) } + others
        )
    }

    // Whether the background runs behind the navigation bar, from side to
    // side of the screen: it then has no width to set. barUnder: why not,
    // while the search bar is under the dock.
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
