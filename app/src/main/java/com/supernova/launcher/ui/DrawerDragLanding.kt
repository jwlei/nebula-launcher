package com.supernova.launcher.ui

// Nebula: what letting go of an item held in the drawer's list does
// (DrawerReorderDrag): back where it was, onto the dock, into the tab the
// drag brought up, together with the item under it, or the rows' new order.
enum class DrawerDragLanding {
    BACK, DOCK, TAB, MERGE, ORDER;

    // What the finger is over.
    enum class Over { LIST, DOCK, TAB }

    companion object {

        // changedTab: the drag has brought another tab up. merging: held on
        // an item long enough. moved: its row is not where it started.
        // Let go on a tab before the hold brought it up, it goes nowhere:
        // the rows it passed on its way there were not an order asked for.
        fun of(over: Over, changedTab: Boolean, merging: Boolean, moved: Boolean): DrawerDragLanding = when {
            over == Over.DOCK -> DOCK
            changedTab -> TAB
            over == Over.TAB -> BACK
            merging -> MERGE
            moved -> ORDER
            else -> BACK
        }
    }
}
