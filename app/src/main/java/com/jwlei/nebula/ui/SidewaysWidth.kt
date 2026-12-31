package com.jwlei.nebula.ui

// Nebula: how wide the dock and the search bar are drawn on a screen held
// sideways, where neither spreads across it (LauncherActivity
// .landscapeChromeWidthPx, cap here). Their Width is stored as a side margin,
// which only stands beside a bar of a set width there, so the bar itself takes
// the share of its full width that it has upright. All in px.
// margin: its side margin as drawn. upright: the screen's width upright.
internal class SidewaysWidth(private val margin: Int, private val upright: Int) {

    fun of(full: Int): Int {
        if (upright <= 0) return full
        val share = (upright - 2 * margin).coerceIn(0, upright)
        return (full.toLong() * share / upright).toInt()
    }

    // A phone's dock in a row of its own, padding included: no wider than
    // roomy slots need, but never so narrow its icons lose their tight ones.
    fun ofDock(cap: Int, roomy: Int, tight: Int, available: Int): Int =
        maxOf(of(minOf(cap, roomy)), tight).coerceAtMost(available)
}
