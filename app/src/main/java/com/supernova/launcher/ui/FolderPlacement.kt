package com.supernova.launcher.ui

import com.supernova.launcher.data.FolderDirection
import com.supernova.launcher.data.FolderGrow
import com.supernova.launcher.data.FolderLook
import com.supernova.launcher.data.FolderOpen
import com.supernova.launcher.ui.backdrop.PointedDrawable

// Nebula: where an open folder's card rests, in its window: on the row above
// its icon for one in the lower half, below for one in the upper half, away
// from the finger, and the other side when that has no room. A folder in the
// dock opens above it. A folder can be set to open up or down
// (FolderLook.direction), the other side still taken when that has no room,
// or over its icon (ON_ICON).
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
        val top = when {
            open == FolderOpen.STATIC -> staticTop(look.growEdge, room.margin, floor, cardH)
            // Over its icon, as cards first opened. Not from the dock: the
            // card stays above it, so there it is the row above.
            look.direction == FolderDirection.ON_ICON && icon.top < floor -> icon.centerY - cardH / 2
            else -> rowTop(room, floor, cardH, icon, look.direction)
        }
        return left to top.coerceIn(room.margin, (floor - cardH).coerceAtLeast(room.margin))
    }

    // Show arrow's arrow: where the middle of its base meets the card's
    // edge, and whether it points down (a card above its icon) or up.
    // slant: how far its tip leans to the side for each pixel it is high,
    // rightwards above 0; 0 for one that stands straight.
    class Arrow(val centerX: Int, val edgeY: Int, val down: Boolean, val slant: Float = 0f)

    // For a card at left and top. Over the icon's middle, but inset from the
    // card's sides, clear of its round corners; kept off the middle by a
    // corner (an icon in the screen's first or last column, under a wide
    // card), it leans to point at it all the same. Null with nothing to point
    // at: the card lies over its icon (On the icon, or no room on either row),
    // or the icon's middle is outside its span (Centered, an icon by the
    // screen's edge).
    fun arrow(left: Int, top: Int, card: Card, icon: Box, inset: Int): Arrow? {
        val first = left + inset
        val x = icon.centerX.coerceIn(first, (left + card.width - inset).coerceAtLeast(first))
        val foot = top + card.height
        return when {
            icon.centerX !in left..left + card.width -> null
            foot <= icon.top -> Arrow(x, foot, down = true, slant = slant(x, foot, icon))
            top >= icon.bottom -> Arrow(x, top, down = false, slant = slant(x, top, icon))
            else -> null
        }
    }

    // Along the line from the arrow's base to the icon's middle, as far as
    // an arrow can lean and still be one.
    private fun slant(x: Int, edgeY: Int, icon: Box): Float {
        val along = kotlin.math.abs(icon.centerY - edgeY).coerceAtLeast(1)
        return ((icon.centerX - x).toFloat() / along).coerceIn(-MAX_SLANT, MAX_SLANT)
    }

    // The arrow as the card's plate takes it (PointedDrawable): on the top
    // edge for a card under its icon, its base's middle from the card's left.
    fun onCard(arrow: Arrow, cardLeft: Int, heightPx: Float) = PointedDrawable.Arrow(
        if (arrow.down) PointedDrawable.Edge.BOTTOM else PointedDrawable.Edge.TOP,
        (arrow.centerX - cardLeft).toFloat(), heightPx, lean = arrow.slant * heightPx
    )

    // The arrow of a card beside its icon, as the card's plate takes it: on
    // the side to the icon, at its middle, inset from the card's round corners
    // where the card is tall enough. icon: from the card's corner. No folder
    // opens there: it is the Folders page's preview's (FolderStage). Null for a
    // card that isn't beside it.
    fun besideArrow(card: Card, icon: Box, inset: Int, heightPx: Float): PointedDrawable.Arrow? {
        val edge = when {
            icon.centerY !in 0..card.height -> null
            icon.left + icon.width <= 0 -> PointedDrawable.Edge.LEFT
            icon.left >= card.width -> PointedDrawable.Edge.RIGHT
            else -> null
        }
        val first = minOf(inset, card.height / 2)
        val middle = icon.centerY.coerceIn(first, card.height - first).toFloat()
        return edge?.let { PointedDrawable.Arrow(it, middle, heightPx) }
    }

    // Whether a card at translationY is at its rest, restingY (null: not
    // placed yet, so taken as at rest). Lifted over the keyboard it is not.
    fun atRest(translationY: Float, restingY: Float?): Boolean =
        restingY == null || kotlin.math.abs(translationY - restingY) < REST_SLOP

    private const val REST_SLOP = 1f

    // The most an arrow leans: its tip this many times its height aside.
    private const val MAX_SLANT = 1.5f

    private fun staticTop(grow: FolderGrow, ceiling: Int, floor: Int, cardH: Int): Int = when (grow) {
        FolderGrow.TOP -> ceiling
        FolderGrow.CENTER -> (ceiling + floor - cardH) / 2
        FolderGrow.BOTTOM -> floor - cardH
    }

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
            FolderDirection.ON_ICON, FolderDirection.AWAY, null -> icon.centerY > (room.margin + floor) / 2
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
