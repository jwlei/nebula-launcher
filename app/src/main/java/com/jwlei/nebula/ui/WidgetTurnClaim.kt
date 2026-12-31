package com.jwlei.nebula.ui

import kotlin.math.abs

// Nebula: a swipe left or right that starts on an open folder in a paged
// dock, between the folder and the dock's pages: the folder has it the ways
// it had more to bring as it was pressed, and the dock turns on the others.
// Once the folder has the swipe it keeps it to the lift: it may reach its
// last page under the finger, and the dock would turn as well.
internal class WidgetTurnClaim(private val slop: Int) {

    private var left = false
    private var right = false
    private var kept = false

    // Every press on the dock: the ways what is under it turns.
    fun down(left: Boolean, right: Boolean) {
        this.left = left
        this.right = right
        kept = false
    }

    // Whether a move that way (below 0 left) from the press is the folder's.
    fun claims(dx: Float): Boolean {
        val turns = (dx < 0f && left) || (dx > 0f && right)
        if (turns && abs(dx) > slop) kept = true
        return turns || kept
    }
}
