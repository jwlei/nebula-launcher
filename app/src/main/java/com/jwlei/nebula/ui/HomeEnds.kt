package com.jwlei.nebula.ui

import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.gesture.GestureDefaults
import com.jwlei.nebula.ui.BottomChrome.BarSlot

// Nebula: what a settings preview that shows an end of the home screen
// (HomeEnd) needs of it besides the dock and the search bar, which it has
// already: the page over the foot, and the top. The rules are BottomChrome's.
internal object HomeEnds {

    // What stands over the foot, as LauncherActivity.applyDockChrome gives
    // it to the layout: a dock the grid runs under, the swipe arrow and the
    // page indicator, and the page's room under its grid, in px.
    class Page(
        val dockOverlay: Boolean,
        val arrowWanted: Boolean,
        val indicatorOn: Boolean,
        val padding: Int,
        val roomSet: Boolean
    )

    fun page(prefs: LauncherPrefs, density: Float) = Page(
        dockOverlay = prefs.dock.dockOverlay,
        arrowWanted = prefs.drawer.drawerSwipeIndicator && prefs.dock.dockEnabled &&
            GestureDefaults.swipeUpOpensDrawer(prefs.gestures.gestureBindings),
        indicatorOn = prefs.home.pageIndicatorStyle != IndicatorStyle.NONE,
        padding = pagePaddingVPx(GridRoom.pageBottom(prefs), density, false),
        roomSet = GridRoom.isSet(prefs)
    )

    // The top: the status bar's lower edge, a search bar under it (from, to)
    // and where the grid starts, each a depth under the window's top in px.
    // gridFrom: where the room over the grid starts, the status bar's edge or
    // a little under the bar.
    class Head(val status: Int, val bar: Pair<Int, Int>?, val grid: Int, val gridFrom: Int)

    // statusInset: the status bar's height in px; barHeightDp: the bar's.
    fun head(prefs: LauncherPrefs, density: Float, statusInset: Int, barHeightDp: Int): Head {
        val bar = SearchBarConfig.decode(prefs.search.searchBarConfig).desktop
        val top = if (barAtTop(prefs)) {
            BottomChrome.topBar(density, statusInset, SearchBarGap.top(bar), barHeightDp)
        } else {
            null
        }
        val room = pagePaddingVPx(prefs.home.desktopPaddingV, density, false)
        return Head(
            status = statusInset,
            bar = top?.let { it.barTop to it.barTop + (barHeightDp * density).toInt() },
            grid = (top?.pagerTop ?: statusInset) + room,
            gridFrom = top?.pagerTop ?: statusInset
        )
    }

    fun barAtTop(prefs: LauncherPrefs): Boolean {
        val bar = SearchBarConfig.decode(prefs.search.searchBarConfig).desktop
        return DockShape.slot(DockShape.barPlacement(prefs, bar), prefs.dock.dockEnabled) == BarSlot.TOP
    }
}
