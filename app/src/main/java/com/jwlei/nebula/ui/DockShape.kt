package com.jwlei.nebula.ui

import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.modes.HomeScreens
import com.jwlei.nebula.modes.LauncherMode
import com.jwlei.nebula.ui.BottomChrome.BarSlot
import kotlin.math.ceil

// Nebula: the dock's background as the home screen lays it out, worked out
// here for LauncherActivity.applyDockChrome and the Dock page's preview alike.
internal object DockShape {

    // The background behind the navigation bar to the screen's bottom, or
    // resting on it across the full width (no side margin).
    data class Edges(val behindNav: Boolean, val fullBleed: Boolean) {
        val toBottom: Boolean get() = behindNav || fullBleed
    }

    // The bar's placement as the home screen has it: none but in the grid.
    fun barPlacement(prefs: LauncherPrefs, bar: DesktopSearchBarConfig): SearchBarPlacement =
        SearchBarPlacement.onHome(prefs, bar)

    // Where the bar lands against the dock. DOCK_ABOVE/DOCK_BELOW only
    // exist beside a visible dock; PERSISTENT goes to the bare bottom
    // without one; TOP is pinned under the status bar whatever the dock
    // does; WIDGET draws nothing.
    fun slot(placement: SearchBarPlacement, dockEnabled: Boolean): BarSlot? = when (placement) {
        SearchBarPlacement.NONE, SearchBarPlacement.WIDGET -> null
        SearchBarPlacement.DOCK_ABOVE -> BarSlot.ABOVE_DOCK.takeIf { dockEnabled }
        SearchBarPlacement.DOCK_BELOW -> BarSlot.BELOW_DOCK.takeIf { dockEnabled }
        SearchBarPlacement.PERSISTENT -> if (dockEnabled) BarSlot.BELOW_DOCK else BarSlot.BOTTOM
        SearchBarPlacement.TOP -> BarSlot.TOP
    }

    // Neither edge-to-edge style fits a dock that shares its row with the
    // bar (sideBySide) or has the bar under it; behind-nav is the stronger
    // of the two, so it wins.
    fun edges(prefs: LauncherPrefs, slot: BarSlot?, sideBySide: Boolean): Edges {
        val free = !sideBySide && prefs.dock.dockBgStyle != DockBgStyle.NONE && slot != BarSlot.BELOW_DOCK
        val behindNav = free && prefs.dock.dockBgBehindNav
        return Edges(behindNav, free && !behindNav && DockFrame.bgSide(prefs) == 0)
    }

    // The edges of a dock that is on, in a row of its own: what the Dock
    // page's preview shows, and what its rows go by.
    fun edgesWhenOn(prefs: LauncherPrefs): Edges {
        val bar = SearchBarConfig.decode(prefs.search.searchBarConfig).desktop
        return edges(prefs, slot(barPlacement(prefs, bar), dockEnabled = true), sideBySide = false)
    }

    // Behind the navigation bar the dock's bottom corners are the screen's
    // own, unless they are set round (DockPill), as the top ones are.
    fun screenCornered(prefs: LauncherPrefs, edges: Edges, corners: ScreenCorners): Boolean =
        edges.behindNav && corners.hasBottomCorners && !prefs.dock.dockBgPill

    // The rounded dock's Corner radius in dp as a dock with these edges
    // draws it (DockPill.radiusDp): at Full a pill's, unless its bottom
    // corners are square or the screen's own.
    fun radiusDp(prefs: LauncherPrefs, edges: Edges): Int =
        DockPill.radiusDp(prefs, DockPill.squareBottom(prefs, edges.toBottom))

    // [TL, TR, BR, BL] in px: the top ones the Corner radius, the bottom
    // ones the screen's where it meets them, square where the dock runs to
    // the bottom edge, else the same as the top.
    fun radii(prefs: LauncherPrefs, edges: Edges, corners: ScreenCorners, radiusPx: Float): FloatArray =
        if (screenCornered(prefs, edges, corners)) {
            floatArrayOf(radiusPx, radiusPx, corners.bottomRight.toFloat(), corners.bottomLeft.toFloat())
        } else {
            val bottom = if (DockPill.squareBottom(prefs, edges.toBottom)) 0f else radiusPx
            floatArrayOf(radiusPx, radiusPx, bottom, bottom)
        }

    // Those radii as the background is drawn with in a dock so wide and high:
    // where two of them don't fit on a side, all four shrink alike, as
    // Android draws a round rect. The pill (DockPill) comes out half the
    // height all round, one row or three; a round top over a square bottom
    // keeps a radius past half the height.
    fun fitted(radii: FloatArray, width: Float, height: Float): FloatArray {
        // Each side's two are neighbors, clockwise from the top side.
        val scale = radii.indices.minOf { i ->
            val both = radii[i] + radii[(i + 1) % radii.size]
            val side = if (i % 2 == 0) width else height
            if (both > side) side / both else 1f
        }
        return FloatArray(radii.size) { radii[it] * scale }
    }

    // Those radii for a dock that folds, of any height: no rounder than its
    // folded height draws them, so the folded dock looks the same and the
    // expanded one keeps its corners. Full, half its height all round, made
    // the expanded dock near a circle, its corner icons off the background.
    fun heldToFolded(radii: FloatArray, foldedHeight: Int): FloatArray =
        if (foldedHeight > 0) fitted(radii, Float.MAX_VALUE, foldedHeight.toFloat()) else radii

    // A dock's row of icons, in px: its width, its padding at each side,
    // how many slots it splits into, an icon's box and its top's distance
    // from the dock's top.
    class Row(val width: Int, val padLeft: Int, val padRight: Int, val slots: Int, val box: Int, val iconTop: Int)

    // The share of an icon's size its corner is taken to round at: squircles
    // and circles both fit inside such a square.
    const val ICON_CORNER = 0.2f

    // Extra top padding that keeps the end icons clear of a behind-nav dock's
    // top corners, rounded at topRadius (the Background radius). An icon's
    // corner keeps as much room from the arc as the icon has from the dock's
    // straight edges, the nearer of its top and its side.
    fun cornerRoomPx(topRadius: Int, row: Row): Int {
        if (topRadius <= 0) return 0
        val slot = (row.width - row.padLeft - row.padRight) / row.slots.coerceAtLeast(1).toFloat()
        val box = row.box.toFloat()
        val iconCorner = box * ICON_CORNER
        val iconTop = row.iconTop.toFloat()
        fun side(pad: Int): Float {
            val iconSide = pad + (slot - box) / 2f
            return ScreenCorners.extraTop(
                topRadius.toFloat(), iconSide + iconCorner, iconCorner, iconTop,
                gap = minOf(iconTop, iconSide).coerceAtLeast(0f)
            )
        }
        return ceil(maxOf(side(row.padLeft), side(row.padRight))).toInt()
    }
}
