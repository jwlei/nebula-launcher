package com.jwlei.nebula.ui

import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.withDock
import com.jwlei.nebula.ui.theme.SurfaceId
import com.jwlei.nebula.ui.theme.SurfaceSpacing

// Nebula: the home dock's Height: the room over and under its icons, as much
// at both ends. What is stored is that room (its padding), never a height, so
// a dock whose icons, labels or rows change afterwards grows with them. What
// is set apart between top and bottom stays; so does the dock's lower edge.
internal object DockHeight {

    // The room a background keeps before any padding.
    private val LauncherPrefs.base: Int get() = if (dock.dockBgStyle == DockBgStyle.NONE) 0 else DockFrame.ROOM

    // The room as seen over the icons and under them, in dp.
    fun top(prefs: LauncherPrefs): Int = drawn(prefs, prefs.dock.dockPaddingV) + prefs.base

    // Behind the navigation bar the background's foot is the screen's, and
    // the room under the icons never less than none (DockFrame).
    fun bottom(prefs: LauncherPrefs): Int {
        val room = drawn(prefs, SurfaceSpacing.dockBottomPadding(prefs)) + prefs.base
        return if (DockShape.edgesWhenOn(prefs).behindNav) room.coerceAtLeast(0) else room
    }

    // What the slider holds: the smaller of the two. One step of it is a dp
    // at each end.
    fun room(prefs: LauncherPrefs): Int = minOf(top(prefs), bottom(prefs))

    // The room past what the dock has unset, the same with a background and
    // without: what its reset goes by.
    fun extra(prefs: LauncherPrefs): Int = room(prefs) - prefs.base

    fun withExtra(prefs: LauncherPrefs, extra: Int): LauncherPrefs = with(prefs, extra + prefs.base)

    // The room at each end that Height goes to: a bar about twice as tall as
    // its icons. The padding rows go further (PADDING_MAX).
    const val MOST = 24

    // What the slider offers: a background may come in over its icons, a dock
    // without one has nothing to make thinner. One that is past either end
    // already, by its padding rows, keeps what it has.
    fun range(prefs: LauncherPrefs): IntRange {
        val room = room(prefs)
        val reach = reach(prefs)
        val least = if (prefs.base == 0) maxOf(0, reach.first) else reach.first
        return minOf(room, least)..maxOf(room, minOf(MOST, reach.last))
    }

    // As far as every value it moves can go, so a way there and back leaves
    // them as they were.
    private fun reach(prefs: LauncherPrefs): IntRange {
        val room = room(prefs)
        val own = listOfNotNull(drawn(prefs, prefs.dock.dockPaddingV), ownBottom(prefs))
        val most = room + (SurfaceSpacing.PADDING_MAX - own.max()).coerceAtLeast(0)
        val least = room - (own.min() - DockFrame.PADDING_MIN).coerceAtLeast(0)
        return least..most
    }

    fun with(prefs: LauncherPrefs, room: Int): LauncherPrefs {
        val by = room.coerceIn(reach(prefs)) - room(prefs)
        if (by == 0) return prefs
        return SurfaceSpacing.with(prefs, SurfaceId.DOCK) { it.copy(paddingBottom = ownBottom(prefs)?.plus(by)) }
            .withDock { copy(dockPaddingV = drawn(prefs, dockPaddingV) + by) }
    }

    // A padding below what is drawn counts as what is drawn, or the first
    // steps up would show nothing.
    private fun drawn(prefs: LauncherPrefs, padding: Int): Int =
        padding.coerceAtLeast(if (prefs.base == 0) 0 else DockFrame.PADDING_MIN)

    // The bottom's own, null while it follows the top's.
    private fun ownBottom(prefs: LauncherPrefs): Int? =
        SurfaceSpacing.of(prefs, SurfaceId.DOCK).paddingBottom?.let { drawn(prefs, it) }
}
