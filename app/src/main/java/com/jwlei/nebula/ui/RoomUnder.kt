package com.jwlei.nebula.ui

import com.jwlei.nebula.data.LauncherPrefs

// Nebula: the room under the home screen's grid or the drawer's apps as it is
// stored, in one number (GridRoom, DrawerAppsRoom). Until somebody sets it, it
// is as much as the room over them, UNSET. Moving that one leaves this where
// it is, held at what it was, which is still not a value somebody set: it is
// stored under UNSET, and what a search bar adds to it (GridRoom) goes with
// the bar.
internal object RoomUnder {

    const val UNSET = -1

    // The least that is stored, where the room over them goes up to maxDp.
    fun least(maxDp: Int): Int = held(maxDp)

    fun isSet(stored: Int): Boolean = stored >= 0

    // What it is while it isn't set: held, or as much as over them.
    fun unset(stored: Int, top: Int): Int = if (stored < UNSET) UNSET - 1 - stored else top

    // What its row is reset by: the value somebody set, or else what it is
    // without one, held whether or not that is as much as over them.
    fun own(stored: Int, top: Int): Int = if (isSet(stored)) stored else held(unset(stored, top))

    // That stored again: held only where it isn't as much as over them.
    fun ofOwn(own: Int, top: Int): Int = if (own == held(top)) UNSET else own

    // Stored for a room of dp: as unset where that is the same, so it goes on
    // following. band: what a search bar adds to an unset one.
    fun with(stored: Int, top: Int, dp: Int, band: Int = 0): Int = when {
        dp != unset(stored, top) + band -> dp
        isSet(stored) -> UNSET
        else -> stored
    }

    // Stored for the same room with the one over it moved from top to newTop.
    fun withTop(stored: Int, top: Int, newTop: Int, band: Int = 0): Int = when {
        isSet(stored) -> with(stored, newTop, stored, band)
        else -> ofOwn(own(stored, top), newTop)
    }

    private fun held(dp: Int): Int = UNSET - 1 - dp
}

// Nebula: how such a room's row goes back to a default (RowReset), and what in
// it is no change of its own. stored, top: the room as stored and the one over
// it; with: the prefs with another top and stored one, in that order.
internal class RoomUnderReset(
    private val stored: (LauncherPrefs) -> Int,
    private val top: (LauncherPrefs) -> Int,
    private val with: (LauncherPrefs, Int, Int) -> LauncherPrefs
) {
    fun own(prefs: LauncherPrefs): Int = RoomUnder.own(stored(prefs), top(prefs))

    // The prefs with what another setup's comes to (own).
    fun withOwn(prefs: LauncherPrefs, own: Int): LauncherPrefs =
        top(prefs).let { with(prefs, it, RoomUnder.ofOwn(own, it)) }

    // The defaults with the room over it as it is now, which one that isn't
    // set follows (SettingItem.movedBy).
    fun following(now: LauncherPrefs, fresh: LauncherPrefs): LauncherPrefs = with(fresh, top(now), RoomUnder.UNSET)
}
