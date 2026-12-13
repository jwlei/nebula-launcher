package com.supernova.launcher.ui

// Nebula: where a menu goes and its arrow points, so the arrow ends at what
// the menu was opened from. In pixels along the screen's width; pure, for
// tests.
object MenuArrow {

    // The x it points at: the middle of an icon, but the finger on
    // something wider than the menu (a row of the drawer's list, a bar).
    fun target(anchorLeft: Int, anchorWidth: Int, menuWidth: Int, touchX: Float?): Float =
        if (touchX != null && anchorWidth > menuWidth) touchX else anchorLeft + anchorWidth / 2f

    // The menu's left edge: wanted, or further left where its round corner
    // (inset: the corner and half the arrow, null without an arrow) would
    // keep the arrow from its target; never outside room.
    fun left(wanted: Int, target: Float, inset: Float?, room: IntRange): Int =
        (if (inset == null) wanted else minOf(wanted, (target - inset).toInt())).coerceIn(room)

    // Where on the menu the arrow stands: at the target, or as near as the
    // round corners leave it.
    fun tip(target: Float, menuLeft: Int, menuWidth: Int, inset: Float): Float =
        if (menuWidth <= 2 * inset) menuWidth / 2f else (target - menuLeft).coerceIn(inset, menuWidth - inset)
}
