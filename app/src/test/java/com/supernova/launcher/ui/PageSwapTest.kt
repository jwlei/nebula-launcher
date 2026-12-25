package com.supernova.launcher.ui

import android.animation.TimeInterpolator
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

// The Swap in place page effect. The curves are the launcher's own on a
// phone; here they are straight, which the timing shows best on.
class PageSwapTest {

    private val straight = TimeInterpolator { it }
    private val swap = PageSwap(straight, straight)
    private val steps = (1..99).map { it / 100f }

    private fun old(column: Int, swipe: Float, columns: Int = 4) = swap.share(column.toFloat(), columns, -swipe)
    private fun new(column: Int, swipe: Float, columns: Int = 4) = swap.share(column.toFloat(), columns, 1f - swipe)

    private fun spot(place: ItemPlace, position: Float) = ItemSpot().also { swap.place(place, position, it) }

    @Test
    fun atRestAllOfAPageShows() = listOf(1, 4, 5, 12).forEach { columns ->
        for (column in 0 until columns) {
            assertEquals(1f, swap.share(column.toFloat(), columns, 0f), 0.0001f)
            assertEquals(1f, old(column, 0.0001f, columns), 0.001f)
            assertEquals(1f, new(column, 0.9999f, columns), 0.001f)
        }
    }

    @Test
    fun aPageAwayNoneOfItShows() = (0 until 4).forEach {
        assertEquals(0f, old(it, 0.9999f))
        assertEquals(0f, new(it, 0.0001f))
    }

    @Test
    fun theOldPageIsGoneByFiftyFivePercentAndTheNewOneComesFromFortyFive() {
        assertEquals(0f, old(0, 0.4f), 0.001f)
        assertTrue(old(3, 0.54f) > 0f)
        assertEquals(0f, old(3, 0.55f), 0.001f)
        assertEquals(0f, new(0, 0.45f), 0.001f)
        assertTrue(new(0, 0.46f) > 0f)
        assertEquals(0f, new(3, 0.6f), 0.001f)
    }

    @Test
    fun theWaveRunsFromTheFirstColumnAndSwipedBackFromTheLast() = steps.forEach { swipe ->
        for (column in 0 until 3) {
            assertTrue(old(column, swipe) <= old(column + 1, swipe))
            assertTrue(new(column, swipe) >= new(column + 1, swipe))
        }
        for (column in 0 until 4) assertEquals(new(3 - column, 1f - swipe), old(column, swipe), 0.001f)
    }

    @Test
    fun anIconShrinksToNothingAndAWidgetOnlyFades() {
        val icon = spot(ItemPlace().apply { set(0f, 1f, 4, large = false) }, -0.4f)
        assertEquals(0f, icon.scale, 0.001f)
        assertEquals(0f, icon.alpha, 0.001f)
        val widget = ItemPlace().apply { set(0f, 4f, 4, large = true) }
        val fading = steps.map { spot(widget, -it) }
        assertEquals(0f, fading.minOf { it.alpha }, 0.001f)
        assertEquals(0.9f, fading.minOf { it.scale }, 0.001f)
        assertEquals(1f to 1f, spot(widget, 0f).let { it.scale to it.alpha })
    }

    @Test
    fun aWidgetTakesItsTurnByItsMiddleAndNothingSlides() = steps.forEach { swipe ->
        val widget = spot(ItemPlace().apply { set(1f, 3f, 5, large = true) }, -swipe)
        assertEquals(old(2, swipe, 5), widget.alpha)
        assertEquals(0f, widget.x)
    }
}
