package com.jwlei.nebula.ui

import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.ui.theme.Spacing
import com.jwlei.nebula.ui.theme.SurfaceId
import com.jwlei.nebula.ui.theme.SurfaceSpacing

// Nebula: the dock's background, apart from its icons. The dock's view is
// its background, so the view's margins and padding are worked out here to
// leave the icons where their own settings put them, whatever the
// background's margin and padding (Spacing.bgMarginSide, bgPaddingTop,
// bgPaddingBottom) do. Kept in StyleConfig: LauncherPrefs has no room.
object DockFrame {

    const val PADDING_MAX = 48
    // Below 0 the background's edge comes in over its icons' own room, so the
    // dock is no taller than they are: the view's padding goes below 0 and the
    // icons, which it doesn't clip, stay where they were (the bottom by lift,
    // the top as the dock grows up from its bottom).
    const val BG_PADDING_MIN = -16
    // The background's own room above and below its icons, which the stored
    // icon padding is counted from (of, below).
    private const val ROOM = 8

    // One side of the dock, in px: where the icons' edge is, from the
    // screen's side or from the icons, and where the background's is (null:
    // with the icons').
    class Room(val icons: Int, val background: Int?)

    class Frame(val margin: Int, val padSide: Int, val padTop: Int, val padBottom: Int, val lift: Int)

    // side: in from the screen's sides, the icons' padding included. top,
    // bottom: the room over and under the icons. edgeToEdge: the background
    // runs to the screen's sides (behind nav, or no side margin); behindNav:
    // under the navigation bar to the screen's bottom.
    class Spec(
        val background: Boolean,
        val edgeToEdge: Boolean,
        val behindNav: Boolean,
        val side: Room,
        val top: Room,
        val bottom: Room
    )

    // The view's margin at the sides, its padding, and how much lower its
    // bottom edge goes than the icons' bottom margin puts it (lift), so the
    // icons stay put when the background reaches further under them. A
    // background narrower than its icons pushes them in.
    fun of(s: Spec): Frame {
        // No background: the slots stand on the grid's columns, as always.
        if (!s.background) return Frame(0, s.side.icons, s.top.icons, s.bottom.icons, 0)
        val margin = if (s.edgeToEdge) 0 else s.side.background ?: s.side.icons
        val padSide = (s.side.icons - margin).coerceAtLeast(0)
        // Behind the navigation bar the background reaches the screen's
        // bottom whatever its padding, so the icons keep their own.
        val bottom = if (s.behindNav) s.bottom.icons else s.bottom.background ?: s.bottom.icons
        return Frame(margin, padSide, s.top.background ?: s.top.icons, bottom, s.bottom.icons - bottom)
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
        val room = if (bg) px(ROOM) else 0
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
                top = Room(DockPill.paddingPx(prefs.dock.dockPaddingV, room, density), ownTop(prefs)?.let(::px)),
                bottom = Room(
                    DockPill.paddingPx(SurfaceSpacing.dockBottomPadding(prefs), room, density),
                    ownBottom(prefs)?.let(::px)
                )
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

    // The background's own reach over and under the icons, in dp, null until
    // set: till then it hugs the icons' padding, as it always had.
    fun ownTop(prefs: LauncherPrefs): Int? = own(prefs).bgPaddingTop?.coerceIn(BG_PADDING_MIN, PADDING_MAX)

    fun ownBottom(prefs: LauncherPrefs): Int? = own(prefs).bgPaddingBottom?.coerceIn(BG_PADDING_MIN, PADDING_MAX)

    fun bgTop(prefs: LauncherPrefs): Int = ownTop(prefs) ?: (prefs.dock.dockPaddingV + ROOM).coerceAtLeast(0)

    fun bgBottom(prefs: LauncherPrefs): Int =
        ownBottom(prefs) ?: (SurfaceSpacing.dockBottomPadding(prefs) + ROOM).coerceAtLeast(0)

    // Writes down what the background and icons show, so a bar that moves
    // one no longer drags the other along and nothing jumps on the first move.
    fun pin(prefs: LauncherPrefs): LauncherPrefs {
        val side = bgSide(prefs)
        val top = bgTop(prefs)
        val bottom = bgBottom(prefs)
        val iconSide = iconSide(prefs)
        val icons = if (iconSide == prefs.dock.dockMargin) prefs else SurfaceSpacing.withDockSideMargin(prefs, iconSide)
        return SurfaceSpacing.with(icons, SurfaceId.DOCK) {
            it.copy(bgMarginSide = side, bgPaddingTop = top, bgPaddingBottom = bottom)
        }
    }

    private fun own(prefs: LauncherPrefs): Spacing = SurfaceSpacing.of(prefs, SurfaceId.DOCK)
}
