package com.jwlei.nebula.ui

import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.withHome
import com.jwlei.nebula.ui.BottomChrome.BarSlot

// Nebula: the home screen's room over its grid and under it. The one under it
// is the whole distance to what is at the bottom, the dock or a search bar
// over it. Unset it is what it always was: as much as over the grid, and over
// a search bar the bar's band too (BottomChrome).
internal object GridRoom {

    const val UNSET = -1

    // The sliders' top; the bottom's can be further out (bottomMax).
    const val MAX_DP = 48

    private const val BAND_DP = (BottomChrome.BAR_BAND_DP - BottomChrome.SEARCH_BAR_HEIGHT_DP) / 2

    // The most an unset one can have come to.
    const val STORED_MAX_DP = MAX_DP + BAND_DP

    fun isSet(prefs: LauncherPrefs): Boolean = prefs.home.desktopPaddingBottom >= 0

    fun bottomUnset(prefs: LauncherPrefs): Int = prefs.home.desktopPaddingV + if (barOnTop(prefs)) BAND_DP else 0

    fun bottom(prefs: LauncherPrefs): Int = if (isSet(prefs)) prefs.home.desktopPaddingBottom else bottomUnset(prefs)

    fun bottomMax(prefs: LauncherPrefs): Int = maxOf(MAX_DP, bottomUnset(prefs))

    // The page's own padding under its grid. Unset, the band is not in it:
    // the page ends over that.
    fun pageBottom(prefs: LauncherPrefs): Int = if (isSet(prefs)) bottom(prefs) else prefs.home.desktopPaddingV

    // Stored as unset where it is the same, so it goes on following the bar.
    fun withBottom(prefs: LauncherPrefs, dp: Int): LauncherPrefs = prefs.withHome {
        copy(desktopPaddingBottom = dp.takeUnless { it == bottomUnset(prefs) } ?: UNSET)
    }

    // The room under the grid stays where it is.
    fun withTop(prefs: LauncherPrefs, dp: Int): LauncherPrefs =
        withBottom(prefs.withHome { copy(desktopPaddingV = dp) }, bottom(prefs))

    // Whether a search bar is what the grid ends on.
    private fun barOnTop(prefs: LauncherPrefs): Boolean {
        val bar = SearchBarConfig.decode(prefs.search.searchBarConfig).desktop
        return when (DockShape.slot(DockShape.barPlacement(prefs, bar), prefs.dock.dockEnabled)) {
            BarSlot.ABOVE_DOCK -> !prefs.dock.dockOverlay
            BarSlot.BOTTOM -> true
            else -> false
        }
    }
}
