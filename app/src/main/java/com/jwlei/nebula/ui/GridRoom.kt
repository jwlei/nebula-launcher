package com.jwlei.nebula.ui

import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.withHome
import com.jwlei.nebula.ui.BottomChrome.BarSlot

// Nebula: the home screen's room over its grid and under it. The one under it
// is the whole distance to what is at the bottom, the dock or a search bar
// over it. Unset it is what it always was: as much as over the grid, and over
// a search bar the bar's band too (BottomChrome).
internal object GridRoom {

    const val UNSET = RoomUnder.UNSET

    // The sliders' top; the bottom's can be further out (bottomMax).
    const val MAX_DP = 48

    private const val BAND_DP = (BottomChrome.BAR_BAND_DP - BottomChrome.SEARCH_BAR_HEIGHT_DP) / 2

    // The most an unset one can have come to.
    private const val STORED_MAX_DP = MAX_DP + BAND_DP

    val STORED = RoomUnder.least(MAX_DP)..STORED_MAX_DP

    fun isSet(prefs: LauncherPrefs): Boolean = RoomUnder.isSet(prefs.home.desktopPaddingBottom)

    // Without the bar's band.
    private fun ownUnset(prefs: LauncherPrefs): Int =
        RoomUnder.unset(prefs.home.desktopPaddingBottom, prefs.home.desktopPaddingV)

    private fun band(prefs: LauncherPrefs): Int = if (barOnTop(prefs)) BAND_DP else 0

    fun bottomUnset(prefs: LauncherPrefs): Int = ownUnset(prefs) + band(prefs)

    fun bottom(prefs: LauncherPrefs): Int = if (isSet(prefs)) prefs.home.desktopPaddingBottom else bottomUnset(prefs)

    fun bottomMax(prefs: LauncherPrefs): Int = maxOf(MAX_DP, bottomUnset(prefs))

    // The page's own padding under its grid. Unset, the band is not in it:
    // the page ends over that.
    fun pageBottom(prefs: LauncherPrefs): Int = if (isSet(prefs)) bottom(prefs) else ownUnset(prefs)

    // Stored as unset where it is the same, so it goes on following the bar.
    fun withBottom(prefs: LauncherPrefs, dp: Int): LauncherPrefs = prefs.withHome {
        copy(desktopPaddingBottom = RoomUnder.with(desktopPaddingBottom, desktopPaddingV, dp, band(prefs)))
    }

    // The room under the grid stays where it is, upright and sideways.
    fun withTop(prefs: LauncherPrefs, dp: Int): LauncherPrefs = prefs.withHome {
        copy(
            desktopPaddingV = dp,
            desktopPaddingBottom = RoomUnder.withTop(desktopPaddingBottom, desktopPaddingV, dp, band(prefs))
        )
    }

    val reset = RoomUnderReset(
        stored = { it.home.desktopPaddingBottom }, top = { it.home.desktopPaddingV },
        with = { p, top, stored -> p.withHome { copy(desktopPaddingV = top, desktopPaddingBottom = stored) } }
    )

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
