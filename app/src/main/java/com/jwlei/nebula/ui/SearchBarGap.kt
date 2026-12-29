package com.jwlei.nebula.ui

import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.ui.theme.SurfaceSpacing

// Nebula: how far the home search bar stands from what it is placed by: the
// dock it is stacked with, or the status bar over it. The dock's is from its
// background's edge, or with no background from its nearest icons, the first
// thing seen there, and is the one gap whichever of the two is on top. Each
// place keeps its own, so moving the bar brings no gap over that was picked
// against the other; its distance from the navigation bar is SearchBarFoot's.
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

    // What an unset gap to the dock comes to with this dock, on the side of
    // it the bar is at.
    // Under the dock its icons are what stay put, so a background that
    // reaches its own way under them changes the gap to it (the frame's lift,
    // in dp at a density of 1).
    // clamped: as the row reads it. Not clamped it is where the bar stands,
    // which a background reaching far under its icons can put past the row's ends.
    fun dockUnset(prefs: LauncherPrefs, clamped: Boolean = true): Int {
        val under = SearchBarFoot.isUnderDock(prefs)
        val padding = if (under) SurfaceSpacing.dockBottomPadding(prefs) else prefs.dock.dockPaddingV
        return when {
            prefs.dock.dockBgStyle == DockBgStyle.NONE ->
                DOCK_DP + ICON_ROOM_DP + padding.coerceIn(0, DockFrame.PADDING_MAX)
            under -> (DOCK_DP + DockFrame.of(prefs, 1f, edgeToEdge = false, behindNav = false).lift)
                .let { if (clamped) it.coerceIn(0, STORED_MAX_DP) else it }
            else -> DOCK_DP
        }
    }

    // The dock slider's top: a bar can always go back to where it began.
    fun dockMax(prefs: LauncherPrefs): Int = maxOf(MAX_DP, dockUnset(prefs))

    fun dock(prefs: LauncherPrefs): Int = stored(prefs)?.coerceIn(0, STORED_MAX_DP) ?: dockUnset(prefs)

    // What is stored for the side of the dock the bar is at; null while unset.
    fun stored(prefs: LauncherPrefs): Int? =
        barOf(prefs).let { if (SearchBarFoot.isUnderDock(prefs)) it.dockGapUnder else it.dockGap }

    fun withStored(bar: DesktopSearchBarConfig, prefs: LauncherPrefs, dp: Int?) =
        if (SearchBarFoot.isUnderDock(prefs)) bar.copy(dockGapUnder = dp) else bar.copy(dockGap = dp)

    fun top(bar: DesktopSearchBarConfig): Int = (bar.topGap ?: TOP_DP).coerceIn(0, MAX_DP)

    // Null while unset: the layout then spaces the bar as it always has.
    // under: the gap of a bar under the dock, which it keeps apart.
    fun dockPx(bar: DesktopSearchBarConfig, density: Float, under: Boolean = false): Int? =
        (if (under) bar.dockGapUnder else bar.dockGap)?.coerceIn(0, STORED_MAX_DP)?.let { (it * density).toInt() }

    // The default is written as unset, which keeps the old layout in
    // landscape too, where the gap is smaller.
    fun withDock(bar: DesktopSearchBarConfig, prefs: LauncherPrefs, dp: Int) =
        withStored(bar, prefs, dp.takeUnless { it == dockUnset(prefs, clamped = false) })

    fun withTop(bar: DesktopSearchBarConfig, dp: Int) = bar.copy(topGap = dp.takeUnless { it == TOP_DP })

    private fun barOf(prefs: LauncherPrefs) = SearchBarConfig.decode(prefs.search.searchBarConfig).desktop
}
