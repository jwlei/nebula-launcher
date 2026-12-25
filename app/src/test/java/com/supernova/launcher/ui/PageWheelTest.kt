package com.supernova.launcher.ui

import kotlin.math.cos
import kotlin.math.sin
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

// The Wheel page effect: a turn about a point under the screen, which has a
// page out of view by the time it is a page away.
class PageWheelTest {

    // Phone, small preview, tablet, phone on its side.
    private val sizes = listOf(411f to 800f, 300f to 340f, 1200f to 800f, 914f to 360f)

    @Test
    fun aPageInViewIsNotTurned() = assertEquals(0f, PageWheel.turn(0f))

    @Test
    fun neighboursStandATurnApartAndTheTwoSidesMirror() {
        assertEquals(21f, PageWheel.turn(1f))
        listOf(0.1f, 0.5f, 0.9f).forEach {
            assertEquals(PageWheel.turn(it), -PageWheel.turn(-it))
            // The page leaving and the one coming in stay as far apart.
            assertEquals(21f, PageWheel.turn(1f - it) - PageWheel.turn(-it), 0.001f)
        }
    }

    @Test
    fun theWheelsMiddleIsWellBelowTheScreen() = sizes.forEach { (width, height) ->
        assertTrue(PageWheel.depth(width, height) >= 1.2f * height)
    }

    // The corner that leaves last is the lower one towards the screen.
    @Test
    fun aPageAPageAwayIsOutOfView() = sizes.forEach { (width, height) ->
        val turn = Math.toRadians(PageWheel.turn(1f).toDouble())
        val left = width / 2 - width / 2 * cos(turn) + PageWheel.depth(width, height) * sin(turn)
        assertTrue(left >= width - 0.5, "$width x $height: $left")
    }
}
