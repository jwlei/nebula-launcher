package com.supernova.launcher.ui

import com.supernova.launcher.data.FolderDirection
import com.supernova.launcher.data.FolderGrow
import com.supernova.launcher.data.FolderLook
import com.supernova.launcher.data.FolderOpen

// Nebula: where an open folder's card rests, in its window. A card opens on
// the row above its icon or the row below it, whichever side is away from
// the finger: above for an icon in the lower half, below for one in the
// upper half, and the other side when that one has no room. A folder in the
// dock opens above the dock. A folder can be set to open up or down
// (FolderLook.direction), the other side still taken when that has no room.
// Pure, so the rules are tested (FolderPlacementTest).
object FolderPlacement {

    // A rectangle in the window: the folder's icon.
    class Box(val left: Int, val top: Int, val width: Int, val height: Int) {
        val bottom: Int get() = top + height
        val centerX: Int get() = left + width / 2
        val centerY: Int get() = top + height / 2
    }

    // The window and what bounds the card in it: margin round every edge,
    // gap between the card and its icon's row, and floor, the lowest the
    // card's foot may come (above the dock, when there is one).
    class Room(val width: Int, val height: Int, val margin: Int, val gap: Int, val floor: Int)

    // The card's size.
    class Card(val width: Int, val height: Int)

    // The card's left and top.
    // open is the look's, resolved; its grow and direction are the look's.
    fun place(open: FolderOpen, look: FolderLook, room: Room, card: Card, icon: Box): Pair<Int, Int> {
        val cardW = card.width
        val cardH = card.height
        val centred = open == FolderOpen.SAME_ROW || open == FolderOpen.STATIC
        val leftWanted = if (centred) (room.width - cardW) / 2 else icon.centerX - cardW / 2
        val left = leftWanted.coerceIn(room.margin, (room.width - cardW - room.margin).coerceAtLeast(room.margin))
        val floor = room.floor.coerceAtMost(room.height - room.margin)
        val top = if (open == FolderOpen.STATIC) {
            staticTop(look.growEdge, room.margin, floor, cardH)
        } else {
            rowTop(room, floor, cardH, icon, look.direction)
        }
        return left to top.coerceIn(room.margin, (floor - cardH).coerceAtLeast(room.margin))
    }

    private fun staticTop(grow: FolderGrow, ceiling: Int, floor: Int, cardH: Int): Int = when (grow) {
        FolderGrow.TOP -> ceiling
        FolderGrow.CENTER -> (ceiling + floor - cardH) / 2
        FolderGrow.BOTTOM -> floor - cardH
    }

    // Above the icon or below it.
    private fun rowTop(room: Room, floor: Int, cardH: Int, icon: Box, direction: FolderDirection?): Int {
        val above = icon.top - room.gap - cardH
        val below = icon.bottom + room.gap
        // In the dock: above it, the only room there is.
        if (icon.top >= floor) return above
        val fitsAbove = above >= room.margin
        val fitsBelow = below + cardH <= floor
        val lower = when (direction) {
            FolderDirection.UP -> true
            FolderDirection.DOWN -> false
            null -> icon.centerY > (room.margin + floor) / 2
        }
        return when {
            lower && fitsAbove -> above
            !lower && fitsBelow -> below
            fitsAbove -> above
            fitsBelow -> below
            // Room on neither side: as far from the finger as it goes.
            lower -> room.margin
            else -> floor - cardH
        }
    }
}
