package com.jwlei.nebula.ui

import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.ui.BottomChrome.BarSlot

// Nebula: how far the home search bar stands over the navigation bar while it
// is the lowest thing on the home screen: under the dock, or at the bottom
// with no dock. Its own, apart from the dock's bottom margin, which is the
// same distance while the dock is the lowest (SurfaceSpacing). Unset, the bar
// stands in the middle of its band, as it always has (BottomChrome).
internal object SearchBarFoot {

    const val MAX_DP = SearchBarGap.MAX_DP

    // Where a bar nobody has moved stands on an upright screen.
    const val UNSET_DP = (BottomChrome.BAR_BAND_DP - BottomChrome.SEARCH_BAR_HEIGHT_DP) / 2

    fun of(bar: DesktopSearchBarConfig): Int = stored(bar) ?: UNSET_DP

    // Null while unset: the layout then spaces the bar as it always has.
    fun px(bar: DesktopSearchBarConfig, density: Float): Int? = stored(bar)?.let { (it * density).toInt() }

    // The default is written as unset, which keeps the old layout in
    // landscape too, where the bar stands lower.
    fun with(bar: DesktopSearchBarConfig, dp: Int) = bar.copy(bottomGap = dp.takeUnless { it == UNSET_DP })

    // Where the bar stands against the dock as the home screen has them.
    fun slot(prefs: LauncherPrefs): BarSlot? {
        val bar = SearchBarConfig.decode(prefs.search.searchBarConfig).desktop
        return DockShape.slot(DockShape.barPlacement(prefs, bar), prefs.dock.dockEnabled)
    }

    fun isUnderDock(prefs: LauncherPrefs): Boolean = slot(prefs) == BarSlot.BELOW_DOCK

    // Whether the bar is the lowest thing: then the distance is the bar's.
    fun isLowest(prefs: LauncherPrefs): Boolean = slot(prefs).let { it == BarSlot.BELOW_DOCK || it == BarSlot.BOTTOM }

    private fun stored(bar: DesktopSearchBarConfig): Int? = bar.bottomGap?.coerceIn(0, MAX_DP)
}
