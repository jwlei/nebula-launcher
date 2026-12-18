package com.supernova.launcher.ui

// Nebula: which side of what it was opened from an item's menu takes, and
// how tall it may grow there, in pixels down the window. Below when it
// fits, else above when it fits; too tall for both, the side with more
// room, the menu scrolling inside it, so it doesn't cover its icon (a phone
// in landscape). Only when neither side has a useful amount of room (a
// widget that fills the page) does it lie over the anchor, from the top of
// the screen down. Pure, for tests.
object MenuSide {

    // above: the menu ends at the anchor and grows upward. room: the most
    // it may take there, for one that covers all of usable.
    data class Slot(val above: Boolean, val covers: Boolean, val room: Int)

    // anchor: its top and bottom. usable: what the system bars leave of the
    // window. gap: between the menu and the anchor. minRoom: the least room
    // worth opening a menu in beside the anchor.
    fun of(anchor: IntRange, usable: IntRange, height: Int, gap: Int, minRoom: Int): Slot {
        val below = usable.last - anchor.last - gap
        val above = anchor.first - gap - usable.first
        val more = maxOf(below, above)
        return when {
            height <= below -> Slot(above = false, covers = false, room = below)
            height <= above -> Slot(above = true, covers = false, room = above)
            more >= minRoom -> Slot(above = above > below, covers = false, room = more)
            else -> Slot(above = false, covers = true, room = usable.last - usable.first)
        }
    }

    // The menu's top, for a menu of height (at most the slot's room).
    fun top(slot: Slot, anchor: IntRange, usable: IntRange, height: Int, gap: Int): Int = when {
        slot.covers -> usable.first
        slot.above -> anchor.first - gap - height
        else -> anchor.last + gap
    }

    // How tall the menu may grow where it stands (a fold opened in it): up
    // to the usable top when it opened above, down to the usable bottom else.
    fun growRoom(slot: Slot, top: Int, height: Int, usable: IntRange): Int =
        if (slot.above) top + height - usable.first else usable.last - top
}
