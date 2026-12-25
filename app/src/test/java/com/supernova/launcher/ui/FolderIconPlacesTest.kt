package com.supernova.launcher.ui

import com.supernova.launcher.ui.FolderIconFit.Outline
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

// Where FolderIconDrawable draws the apps, in the px of an icon: rounded to
// whole ones they stood up to a px up and to the left, and a round plate cut
// the first app of 3 x 3.
class FolderIconPlacesTest {

    private val circle = Outline(FloatArray(240) {
        val angle = it / 2 * 2 * PI / 120
        (0.5 * if (it % 2 == 0) cos(angle) else sin(angle)).toFloat()
    })

    private val widths = listOf(126, 144, 252, 288)
    private val full = mapOf(
        FolderPreviewStyle.GRID to 4, FolderPreviewStyle.GRID_3X3 to 9,
        FolderPreviewStyle.GRID_AUTO to 9, FolderPreviewStyle.GRID_NESTED to 16
    )

    // An app's box from the icon's middle, fitted to a round plate as drawn.
    private class Box(val left: Float, val top: Float, val side: Float) {
        val right get() = left + side
        val bottom get() = top + side
    }

    private fun boxes(style: FolderPreviewStyle, count: Int, width: Int): List<Box> {
        val fit = FolderIconFit.of(style, false, count, circle, circle)
        return FolderIconApps.of(style, false, count).map { it.drawnIn(width) }.map {
            val side = it.px * it.scale * fit
            Box(it.x * fit - side / 2, it.y * fit - side / 2, side)
        }
    }

    @Test
    fun noRoundAppCrossesARoundPlateInPx() {
        val counts = full.flatMap { (style, most) -> (1..most).map { style to it } }
        for ((style, count) in counts) for (width in widths) {
            val reach = boxes(style, count, width).maxOf {
                hypot(it.left + it.side / 2, it.top + it.side / 2) + it.side / 2
            }
            assertTrue(reach <= width / 2f + SLACK, "$style of $count in $width px reaches $reach")
        }
    }

    @Test
    fun aFullGridStandsAsFarFromEverySide() {
        for ((style, most) in full) for (width in widths) {
            val apps = boxes(style, most, width)
            val left = apps.minOf { it.left }
            assertEquals(left, apps.minOf { it.top }, SLACK, "$style in $width px")
            assertEquals(-left, apps.maxOf { it.right }, SLACK, "$style in $width px")
            assertEquals(-left, apps.maxOf { it.bottom }, SLACK, "$style in $width px")
        }
    }

    // The gaps in the small grids are one width, the one between them another.
    @Test
    fun theSixteenOfAGridInAGridAreEvenlyApart() {
        for (width in widths) {
            val apps = boxes(FolderPreviewStyle.GRID_NESTED, 16, width)
            for (along in listOf<(Box) -> Float>({ it.left }, { it.top })) {
                val starts = apps.map(along).sorted().chunked(4).map { it.first() }
                val gaps = starts.zipWithNext { a, b -> b - a - apps.first().side }
                assertEquals(gaps[0], gaps[2], SLACK, "$width px")
                assertTrue(gaps[1] > gaps[0], "$width px: $gaps")
            }
        }
    }

    // The first lies on top, but in a fan, which is held as cards are.
    @Test
    fun theFanIsDrawnFromItsFirst() {
        fun order(style: FolderPreviewStyle, first: Boolean) = FolderIconApps.drawOrder(style, first, 3).toList()
        assertEquals(listOf(0, 1, 2), order(FolderPreviewStyle.FAN, false))
        assertEquals(listOf(2, 1, 0), order(FolderPreviewStyle.STACK, false))
        assertEquals(listOf(2, 1, 0), order(FolderPreviewStyle.CAROUSEL, false))
    }

    private companion object {
        const val SLACK = 0.01f
    }
}
