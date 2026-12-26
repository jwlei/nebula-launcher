package com.supernova.launcher.ui

// The drawer's tab bar in order: the user's group tabs, with the main (All)
// tab before them or wherever it was dragged among them (AllTab), then Work,
// then Private. New (NewApps) comes after them all, added by whoever draws
// it. All goes first until it is moved, so the first swipe from it
// reaches the user's own first tab (#587). The drawer, its settings preview
// and the Drawer groups page all build their bars from here.
sealed class DrawerTabSlot<out T> {
    data object All : DrawerTabSlot<Nothing>()
    data class Group<T>(val group: T) : DrawerTabSlot<T>()
    data object Work : DrawerTabSlot<Nothing>()
    data object Private : DrawerTabSlot<Nothing>()
    data object New : DrawerTabSlot<Nothing>()

    companion object {
        // allAt: how many of the groups come before All (AllTab.placeAmong).
        fun <T> order(
            all: Boolean,
            groups: List<T>,
            work: Boolean,
            private: Boolean,
            allAt: Int = 0
        ): List<DrawerTabSlot<T>> = buildList {
            groups.forEach { add(Group(it)) }
            if (all) add(allAt.coerceIn(0, groups.size), All)
            if (work) add(Work)
            if (private) add(Private)
        }
    }
}
