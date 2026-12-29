package com.jwlei.nebula.ui

import com.jwlei.nebula.data.LauncherPrefs

// Nebula: how far the home search bar stands from what it is placed by: the
// dock under it, or the status bar over it. The dock's is from its
// background's top edge, or with no background from its top icons, the first
// thing seen there. Each place keeps its own, so moving the bar brings no gap
// over that was picked against the other.
internal object SearchBarGap {

    // The sliders' top; the dock's can be further out (dockMax).
    const val MAX_DP = 48

    // Where a bar nobody has moved stands on an upright screen: over the
    // dock's area, and under the status bar.
    const val DOCK_DP = BottomChrome.BAR_BAND_TO_DOCK_DP +
        (BottomChrome.BAR_BAND_DP - BottomChrome.SEARCH_BAR_HEIGHT_DP) / 2
    const val TOP_DP = BottomChrome.TOP_BAR_GAP_DP

    // A dock icon's own room over it: its slot's 2dp and its item's 4.
    private const val ICON_ROOM_DP = 2 + IconFitRoom.PADDING_DP

    // The furthest a bar can have stood unset, so the most that is stored: a
    // later, smaller Top padding doesn't pull it in.
    private const val STORED_MAX_DP = DOCK_DP + ICON_ROOM_DP + DockFrame.PADDING_MAX

    // What an unset gap to the dock comes to with this dock.
    fun dockUnset(prefs: LauncherPrefs): Int =
        if (prefs.dock.dockBgStyle != DockBgStyle.NONE) {
            DOCK_DP
        } else {
            DOCK_DP + ICON_ROOM_DP + prefs.dock.dockPaddingV.coerceIn(0, DockFrame.PADDING_MAX)
        }

    // The dock slider's top: a bar can always go back to where it began.
    fun dockMax(prefs: LauncherPrefs): Int = maxOf(MAX_DP, dockUnset(prefs))

    fun dock(prefs: LauncherPrefs): Int = dockStored(barOf(prefs)) ?: dockUnset(prefs)

    fun top(bar: DesktopSearchBarConfig): Int = (bar.topGap ?: TOP_DP).coerceIn(0, MAX_DP)

    // Null while unset: the layout then spaces the bar as it always has.
    fun dockPx(bar: DesktopSearchBarConfig, density: Float): Int? = dockStored(bar)?.let { (it * density).toInt() }

    // The default is written as unset, which keeps the old layout in
    // landscape too, where the gap is smaller.
    fun withDock(bar: DesktopSearchBarConfig, prefs: LauncherPrefs, dp: Int) =
        bar.copy(dockGap = dp.takeUnless { it == dockUnset(prefs) })

    fun withTop(bar: DesktopSearchBarConfig, dp: Int) = bar.copy(topGap = dp.takeUnless { it == TOP_DP })

    private fun dockStored(bar: DesktopSearchBarConfig): Int? = bar.dockGap?.coerceIn(0, STORED_MAX_DP)

    private fun barOf(prefs: LauncherPrefs) = SearchBarConfig.decode(prefs.search.searchBarConfig).desktop
}
