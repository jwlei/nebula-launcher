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
    private fun base(prefs: LauncherPrefs): Int = if (prefs.dock.dockBgStyle == DockBgStyle.NONE) 0 else DockFrame.ROOM

    // The room as seen over the icons and under them, in dp.
    fun top(prefs: LauncherPrefs): Int = drawn(prefs, prefs.dock.dockPaddingV) + base(prefs)

    // Behind the navigation bar the background's foot is the screen's, and
    // the room under the icons never less than none (DockFrame).
    fun bottom(prefs: LauncherPrefs): Int {
        val room = drawn(prefs, SurfaceSpacing.dockBottomPadding(prefs)) + base(prefs)
        return if (DockShape.edgesWhenOn(prefs).behindNav) room.coerceAtLeast(0) else room
    }

    // What the slider holds: the smaller of the two. One step of it is a dp
    // at each end.
    fun room(prefs: LauncherPrefs): Int = minOf(top(prefs), bottom(prefs))

    // The room past what the dock has unset, the same with a background and
    // without: what its reset goes by.
    fun extra(prefs: LauncherPrefs): Int = room(prefs) - base(prefs)

    fun withExtra(prefs: LauncherPrefs, extra: Int): LauncherPrefs = with(prefs, extra + base(prefs))

    // As far as every value it moves can go, so a way there and back leaves
    // them as they were. Never tighter than the icons and labels need, but
    // for a dock that already is.
    fun range(prefs: LauncherPrefs): IntRange {
        val room = room(prefs)
        val own = listOfNotNull(drawn(prefs, prefs.dock.dockPaddingV), ownBottom(prefs))
        val most = room + (SurfaceSpacing.PADDING_MAX - own.max()).coerceAtLeast(0)
        val least = room - (own.min() - SurfaceSpacing.PADDING_MIN).coerceAtLeast(0)
        return maxOf(minOf(0, room), least)..most
    }

    fun with(prefs: LauncherPrefs, room: Int): LauncherPrefs {
        val by = room.coerceIn(range(prefs)) - room(prefs)
        if (by == 0) return prefs
        return SurfaceSpacing.with(prefs, SurfaceId.DOCK) { it.copy(paddingBottom = ownBottom(prefs)?.plus(by)) }
            .withDock { copy(dockPaddingV = drawn(prefs, dockPaddingV) + by) }
    }

    // A padding below what is drawn counts as what is drawn, or the first
    // steps up would show nothing.
    private fun drawn(prefs: LauncherPrefs, padding: Int): Int =
        padding.coerceAtLeast(if (base(prefs) == 0) 0 else SurfaceSpacing.PADDING_MIN)

    // The bottom's own, null while it follows the top's.
    private fun ownBottom(prefs: LauncherPrefs): Int? =
        SurfaceSpacing.of(prefs, SurfaceId.DOCK).paddingBottom?.let { drawn(prefs, it) }
}
