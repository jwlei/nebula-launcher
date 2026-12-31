package com.jwlei.nebula.ui

import com.jwlei.nebula.ui.theme.SurfaceSpacing

// Nebula: the room round the drawer's search bar, in dp: its distance from
// the end of the screen it is at, the status bar over it or the navigation
// bar (or the keyboard) under it, and its side margin. The search row's
// padding, so the Sort and Search by index buttons beside the bar go with it.
// Whatever the other side of the bar meets, the tabs, the dock or the apps,
// keeps the gap it has. Each end keeps its own distance, as the home screen's
// bar does (SearchBarGap).
internal object DrawerBarRoom {

    // The distances' range is the home bar's (SearchBarGap.MAX_DP). How far in
    // from the sides it can stand goes by the screen (BarWidth.drawn).
    private const val SIDE_MAX_DP = SurfaceSpacing.SIDE_LIMIT

    // What the row has always had (activity_launcher.xml): each also the gap
    // on the bar's inner side while it is at the other end.
    const val TOP_DP = 16
    const val BOTTOM_DP = 12
    const val SIDE_DP = 16

    // The buttons beside the bar, which a thinner one doesn't shrink.
    private const val BUTTON_DP = 48

    data class Room(val side: Int, val top: Int, val bottom: Int) {
        // The whole row, with a bar this tall in it.
        fun rowHeight(barDp: Int, buttons: Boolean): Int =
            top + bottom + if (buttons) maxOf(barDp, BUTTON_DP) else barDp
    }

    fun top(bar: DrawerSearchBarConfig): Int = (bar.topGap ?: TOP_DP).coerceIn(0, SearchBarGap.MAX_DP)

    fun bottom(bar: DrawerSearchBarConfig): Int = (bar.bottomGap ?: BOTTOM_DP).coerceIn(0, SearchBarGap.MAX_DP)

    fun side(bar: DrawerSearchBarConfig): Int = (bar.sideMargin ?: SIDE_DP).coerceIn(0, SIDE_MAX_DP)

    fun withTop(bar: DrawerSearchBarConfig, dp: Int) = bar.copy(topGap = dp.takeUnless { it == TOP_DP })

    fun withBottom(bar: DrawerSearchBarConfig, dp: Int) = bar.copy(bottomGap = dp.takeUnless { it == BOTTOM_DP })

    fun withSide(bar: DrawerSearchBarConfig, dp: Int) = bar.copy(sideMargin = dp.takeUnless { it == SIDE_DP })

    // atBottom: where the bar is set to be. lifted: one from there held at the
    // top while it is typed in (before Android 11), at neither end's distance.
    fun of(bar: DrawerSearchBarConfig, atBottom: Boolean, lifted: Boolean = false): Room = Room(
        side = side(bar),
        top = if (atBottom) TOP_DP else top(bar),
        bottom = if (atBottom && !lifted) bottom(bar) else BOTTOM_DP
    )

    // How much taller the row can still get by its page's sliders: the
    // preview keeps that room free, so it doesn't grow under a held one.
    fun spare(bar: DrawerSearchBarConfig, atBottom: Boolean, barDp: Int, buttons: Boolean): Int {
        val now = of(bar, atBottom).rowHeight(barDp, buttons)
        val most = if (atBottom) TOP_DP else BOTTOM_DP
        return most + SearchBarGap.MAX_DP + SearchBarHeight.MAX_DP - now
    }
}
