package com.supernova.launcher.ui

// Nebula: the touch areas TouchRoom gives small buttons, worked out on plain
// boxes so the sums can be tested off a phone. A box under the least size
// grows by half its shortfall on each side, as far as the room's edge and
// the midpoint of the gap to any other box, so no two areas overlap.
object TouchRoomMath {

    // A view's place in its room, in pixels.
    data class Box(val left: Int, val top: Int, val right: Int, val bottom: Int)

    // targets grow; others only stand in their way (a bar, a text field).
    // bounds is the room they are all in. The grown boxes come back in the
    // targets' order.
    fun grow(targets: List<Box>, others: List<Box>, bounds: Box, least: Int): List<Box> =
        targets.mapIndexed { index, box ->
            val room = Room(box, bounds, least)
            targets.forEachIndexed { other, neighbour -> if (other != index) room.holdBack(neighbour) }
            others.forEach(room::holdBack)
            room.grown()
        }

    private class Room(private val box: Box, bounds: Box, least: Int) {
        private val wide = (least - (box.right - box.left)).coerceAtLeast(0)
        private val tall = (least - (box.bottom - box.top)).coerceAtLeast(0)
        private var left = (wide / 2).coerceAtMost(box.left - bounds.left).coerceAtLeast(0)
        private var right = (wide - wide / 2).coerceAtMost(bounds.right - box.right).coerceAtLeast(0)
        private var top = (tall / 2).coerceAtMost(box.top - bounds.top).coerceAtLeast(0)
        private var bottom = (tall - tall / 2).coerceAtMost(bounds.bottom - box.bottom).coerceAtLeast(0)

        // The two keep apart along the axis with the wider gap between them
        // (the only one, for boxes side by side), each taking up to half of
        // it. Boxes that already overlap leave this one as it is.
        fun holdBack(other: Box) {
            val across = gap(box.left, box.right, other.left, other.right)
            val down = gap(box.top, box.bottom, other.top, other.bottom)
            when {
                across < 0 && down < 0 -> {
                    left = 0
                    right = 0
                    top = 0
                    bottom = 0
                }
                across >= down -> {
                    if (other.left >= box.right) right = minOf(right, across / 2) else left = minOf(left, across / 2)
                }
                else -> {
                    if (other.top >= box.bottom) bottom = minOf(bottom, down / 2) else top = minOf(top, down / 2)
                }
            }
        }

        fun grown() = Box(box.left - left, box.top - top, box.right + right, box.bottom + bottom)
    }

    // The space between two spans on one axis, or -1 when they overlap.
    private fun gap(start: Int, end: Int, otherStart: Int, otherEnd: Int): Int = when {
        otherStart >= end -> otherStart - end
        start >= otherEnd -> start - otherEnd
        else -> -1
    }
}
