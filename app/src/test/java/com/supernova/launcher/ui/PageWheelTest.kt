package com.supernova.launcher.ui

import kotlin.math.cos
import kotlin.math.sin
import kotlin.test.Test
import kotlin.test.assertTrue

// The Wheel page effect: a turn about a point under the screen, which has a
// page out of view by the time it is a page away.
class PageWheelTest {

    // Phone, small preview, tablet, phone on its side.
    private val sizes = listOf(411f to 800f, 300f to 340f, 1200f to 800f, 914f to 360f)

    // The corner that leaves last is the lower one towards the screen.
    @Test
    fun aPageAPageAwayIsOutOfViewOnEitherSide() = sizes.forEach { (width, height) ->
        for (side in listOf(1f, -1f)) {
            val turn = Math.toRadians((PageWheel.turn(side) * side).toDouble())
            val left = width / 2 - width / 2 * cos(turn) + PageWheel.depth(width, height) * sin(turn)
            assertTrue(left >= width - 0.5, "$width x $height, side $side: $left")
        }
    }
}
