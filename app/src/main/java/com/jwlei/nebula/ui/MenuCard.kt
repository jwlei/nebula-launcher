package com.jwlei.nebula.ui

// Nebula: how a menu in the Wide card shape lies across the screen, by what it
// was opened from as the other shapes do: as wide as fits and in the middle.
// In pixels; pure, for tests.
object MenuCard {
    private const val SIDE_DP = 24
    private const val WIDEST_DP = 400

    // How wide it is with this much room between the bars at the sides.
    fun width(room: Int, density: Float): Int =
        minOf(room - (2 * SIDE_DP * density).toInt(), (WIDEST_DP * density).toInt())

    // Its left edge: the middle of room (the left edges it may have), or only
    // as far aside as its arrow needs to reach its target (inset: as
    // MenuArrow.left has it).
    fun left(width: Int, target: Float, inset: Float?, room: IntRange): Int {
        val middle = (room.first + room.last) / 2
        if (inset == null || width <= 2 * inset) return middle
        val reaches = (target + inset - width).toInt()..(target - inset).toInt()
        return middle.coerceIn(reaches).coerceIn(room)
    }
}
