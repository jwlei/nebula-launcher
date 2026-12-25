package com.supernova.launcher.ui

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

// Motion.OUT, cubic-bezier(.23, 1, .32, 1), without the phone's own classes.
internal fun outCurve(x: Float): Float {
    fun at(t: Float, a: Float, b: Float) = 3 * (1 - t) * (1 - t) * t * a + 3 * (1 - t) * t * t * b + t * t * t
    var low = 0f
    var high = 1f
    repeat(30) {
        val middle = (low + high) / 2
        if (at(middle, 0.23f, 0.32f) < x) low = middle else high = middle
    }
    return if (x <= 0f || x >= 1f) x else at((low + high) / 2, 1f, 1f)
}

// Unfold: what shows of the window, and when.
class FolderUnfoldTest {

    private val times = UnfoldTimes(::outCurve)
    private val icon = FolderCut.Icon(left = 100f, top = 40f, side = 54f)

    private fun cut(across: Float, down: Float, icon: FolderCut.Icon = this.icon) =
        FolderCut.of(icon, FolderCut.Whole(312f, 330f, 28f), across, down)

    @Test
    fun itStartsAsTheIconsSquareAndEndsAsTheWindow() {
        assertEquals(FolderCut(100f, 40f, 154f, 94f, 54 * 0.315f, 0f, 0f), cut(0f, 0f))
        assertEquals(FolderCut(0f, 0f, 312f, 330f, 28f, 0f, 0f), cut(1f, 1f))
    }

    @Test
    fun withTheWidthThereItIsAStripAsHighAsTheIcon() {
        val strip = cut(1f, 0f)
        assertEquals(listOf(0f, 312f, 40f, 94f), listOf(strip.left, strip.right, strip.top, strip.bottom))
    }

    @Test
    fun theWidthGoesFirstAndTheHeightFortyMsBeforeItIsThere() {
        assertEquals(0f, times.down(120f))
        assertTrue(times.across(119f) < 1f && times.across(119f) > 0.9f)
        assertTrue(times.down(130f) > 0f)
        assertEquals(1f, times.across(160f))
        assertEquals(1f, times.down(280f))
    }

    @Test
    fun theCloseTakesTheHeightFirst() {
        assertEquals(1f, times.downLeft(0f))
        assertEquals(1f, times.acrossLeft(0.42f))
        assertTrue(times.downLeft(0.42f) < 0.1f)
        assertEquals(0f, times.downLeft(0.6f))
        assertEquals(0f, times.acrossLeft(1f))
    }

    // A card on the row above its icon reaches none of it: it starts moved so
    // that its nearest edge is on the icon, and ends where it rests.
    @Test
    fun aCardBesideItsIconStartsOnTheIcon() {
        val below = FolderCut.Icon(left = 100f, top = 350f, side = 54f)
        val start = cut(0f, 0f, below)
        assertEquals(350f, start.top + start.shiftY)
        assertEquals(330f, start.bottom)
        assertEquals(0f, start.shiftX)
        assertEquals(0f, cut(1f, 1f, below).shiftY)
    }

    // A folder of one app can open lower or narrower than its icon.
    @Test
    fun aCardSmallerThanItsIconStartsWhole() {
        val small = FolderCut.of(FolderCut.Icon(-10f, 5f, 60f), FolderCut.Whole(40f, 90f, 28f), 0f, 0f)
        assertEquals(0f, small.left)
        assertEquals(40f, small.right)
        assertEquals(0f, small.shiftX)
    }
}
