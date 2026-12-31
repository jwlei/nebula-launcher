package com.jwlei.nebula.ui

import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.ui.theme.Spacing
import com.jwlei.nebula.ui.theme.SurfaceId
import com.jwlei.nebula.ui.theme.SurfaceSpacing

// Nebula: the dock's background, apart from its icons. The dock's view is
// its background, so the view's margins and padding are worked out here. The
// room over and under the icons is the background's reach too: one value for
// each end, as the dock looks (DockPaddingMove has what they were apart).
object DockFrame {

    // How far a background's edge comes in over its icons at the most: a
    // little past the edge of the icon, under the room round it.
    const val PADDING_MIN = -20
    const val PADDING_MAX = 48
    // The room a background has above and below its icons with no padding set,
    // which the stored padding is counted from. Less than that, its edge comes
    // in over the icons' own empty room, and the view's padding goes below 0.
    const val ROOM = 8

    // The dock's sides, in px from the screen's: where the icons' edge is, and
    // where the background's is (null: with the icons').
    class Room(val icons: Int, val background: Int?)

    class Frame(val margin: Int, val padSide: Int, val padTop: Int, val padBottom: Int) {

        // What a widget as tall as the dock takes of the room over and under
        // the icons: all of it but what a background keeps (`kept`, in px).
        fun widgetReach(kept: Int): Reach =
            Reach((padTop - kept).coerceAtLeast(0), (padBottom - kept).coerceAtLeast(0))
    }

    // In px, past the rows' top and bottom.
    data class Reach(val over: Int, val under: Int) {
        companion object {
            val NONE = Reach(0, 0)
        }
    }

    // The room a widget leaves at each end of the dock, in dp.
    fun keptDp(prefs: LauncherPrefs): Int = if (prefs.dock.dockBgStyle != DockBgStyle.NONE) ROOM else 0

    // side: in from the screen's sides, the icons' padding included. top,
    // bottom: the room over and under the icons. edgeToEdge: the background
    // runs to the screen's sides (behind nav, or no side margin); behindNav:
    // under the navigation bar to the screen's bottom.
    class Spec(
        val background: Boolean,
        val edgeToEdge: Boolean,
        val behindNav: Boolean,
        val side: Room,
        val top: Int,
        val bottom: Int
    )

    // The view's margin at the sides and its padding. A background narrower
    // than its icons pushes them in.
    fun of(s: Spec): Frame {
        // No background: the slots stand on the grid's columns, as always.
        if (!s.background) return Frame(0, s.side.icons, s.top, s.bottom)
        val margin = if (s.edgeToEdge) 0 else s.side.background ?: s.side.icons
        val padSide = (s.side.icons - margin).coerceAtLeast(0)
        // Behind the navigation bar the background reaches the screen's
        // bottom whatever its padding, which then only holds the icons up.
        val bottom = if (s.behindNav) s.bottom.coerceAtLeast(0) else s.bottom
        return Frame(margin, padSide, s.top, bottom)
    }

    // Nebula: the frame the home screen gives its dock as set, in px
    // (LauncherActivity), also the first run's home screen's
    // (HomePreviewView). A background gets ROOM above and below the icons,
    // so they don't touch its edges. screenDp: the screen's width upright,
    // which the dock's Width stops by (BarWidth.drawn).
    fun of(
        prefs: LauncherPrefs,
        density: Float,
        edgeToEdge: Boolean,
        behindNav: Boolean,
        screenDp: Int = BarWidth.ANY_SCREEN
    ): Frame {
        fun px(dp: Int): Int = (dp * density).toInt()
        val bg = prefs.dock.dockBgStyle != DockBgStyle.NONE
        fun end(padding: Int): Int = if (bg) px(padding) + px(ROOM) else DockPill.paddingPx(padding, 0, density)
        val side = DockWidth.side(prefs)
        // Set for a wider screen, it is that much further out, icons and all.
        val out = px(side - DockWidth.of(prefs, screenDp, density).drawn(side))
        val iconSide = if (bg) px(iconSide(prefs)) else 0
        return of(
            Spec(
                background = bg,
                edgeToEdge = edgeToEdge,
                behindNav = behindNav,
                side = Room(
                    iconSide + DockPill.paddingPx(prefs.dock.dockPaddingH, 0, density) - out, px(bgSide(prefs)) - out
                ),
                top = end(prefs.dock.dockPaddingV),
                bottom = end(SurfaceSpacing.dockBottomPadding(prefs))
            )
        )
    }

    // The icons' gap to the screen's sides, in dp, under a background. Until
    // the background has a margin of its own it runs edge to edge, its icons
    // with it (the old inset switch on was carried in as that margin).
    fun iconSide(prefs: LauncherPrefs): Int =
        if (own(prefs).bgMarginSide == null) 0 else prefs.dock.dockMargin

    fun bgSide(prefs: LauncherPrefs): Int =
        (own(prefs).bgMarginSide ?: iconSide(prefs)).coerceIn(0, SurfaceSpacing.SIDE_LIMIT)

    private fun own(prefs: LauncherPrefs): Spacing = SurfaceSpacing.of(prefs, SurfaceId.DOCK)
}
