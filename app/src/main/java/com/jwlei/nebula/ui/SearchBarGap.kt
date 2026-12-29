package com.jwlei.nebula.ui

// Nebula: how far the home search bar stands from what it is placed by: the
// dock's top edge under it, or the status bar over it. Each place keeps its
// own, so moving the bar brings no gap over that was picked against the other.
internal object SearchBarGap {

    const val MAX_DP = 48

    // What an unset gap is on an upright screen, as the rows read it. The
    // dock's stays unset in the store: a landscape window's is smaller.
    const val DOCK_DP = BottomChrome.BAR_BAND_TO_DOCK_DP +
        (BottomChrome.BAR_BAND_DP - BottomChrome.SEARCH_BAR_HEIGHT_DP) / 2
    const val TOP_DP = BottomChrome.TOP_BAR_GAP_DP

    fun dock(bar: DesktopSearchBarConfig): Int = (bar.dockGap ?: DOCK_DP).coerceIn(0, MAX_DP)

    fun top(bar: DesktopSearchBarConfig): Int = (bar.topGap ?: TOP_DP).coerceIn(0, MAX_DP)

    // Null while unset: the layout then spaces the bar as it always has.
    fun dockPx(bar: DesktopSearchBarConfig, density: Float): Int? =
        bar.dockGap?.let { (dock(bar) * density).toInt() }

    // The default is written as unset, so a reset brings back the old layout
    // in landscape too.
    fun withDock(bar: DesktopSearchBarConfig, dp: Int) = bar.copy(dockGap = dp.takeUnless { it == DOCK_DP })

    fun withTop(bar: DesktopSearchBarConfig, dp: Int) = bar.copy(topGap = dp.takeUnless { it == TOP_DP })
}
