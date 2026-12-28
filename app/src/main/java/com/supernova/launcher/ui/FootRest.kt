package com.supernova.launcher.ui

import androidx.recyclerview.widget.RecyclerView

// Nebula: whether the app list stands at its start, for the favorites row at
// the bottom (DrawerFootRow), which shows only there. offset: how far the list
// is from its start. spare: how far it scrolls with that row away, which gives
// it the row's room.
internal data class FootRest(val offset: Int, val spare: Int) {

    // Whether the row is away now, was: before. It goes past the slop, so a
    // list that only gives a little keeps it, and comes back at the start
    // itself. A list that fits once the row is gone would go back to its start
    // and bring the row back at once: there it stays, and the list scrolls the
    // last rows out from under it.
    fun away(was: Boolean, slop: Int): Boolean = when {
        offset <= 0 -> false
        offset > slop && spare > slop -> true
        else -> was
    }

    companion object {
        // room: what the list keeps clear for the row now.
        fun of(list: RecyclerView, room: Int) = FootRest(
            offset = list.computeVerticalScrollOffset(),
            spare = list.computeVerticalScrollRange() - list.computeVerticalScrollExtent() - room
        )
    }
}
