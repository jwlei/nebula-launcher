package com.supernova.launcher.ui

import kotlin.math.abs
import kotlin.math.min

// Nebula: where each home page stands while edit mode is open, opens or
// closes. Every page is a small home screen of its own: the one in view on
// the card (EditCard), those beside it a little smaller, a gap apart. Pure
// arithmetic, in px, for tests.
//
// open: how far edit mode is in, 0 to 1. Closed, the pages stand a window
// apart at full size, as the pager has them.
internal class EditCarousel(
    private val width: Int,
    private val height: Int,
    val card: EditCard,
    private val gap: Float,
    private val open: Float
) {
    // A page p places right of the one in view (left below 0, parts of a
    // place while one is swiped): its corner, its scale, how far it is dimmed.
    data class Page(val left: Float, val top: Float, val scale: Float, val dim: Float)

    // A view's scale and translation, about a pivot in its own px.
    data class Shift(val scale: Float, val x: Float, val y: Float)

    private val cardWidth: Float get() = width * card.scale

    fun page(p: Float): Page {
        val shrink = 1f - (1f - NEIGHBOR) * min(abs(p), 1f) * open
        val scale = card.scale * shrink
        val centerX = card.left + cardWidth / 2 + offset(p)
        val centerY = card.top + height * card.scale / 2
        return Page(centerX - width * scale / 2, centerY - height * scale / 2, scale, min(abs(p), 1f) * open)
    }

    // From the middle of the card to the middle of page p.
    fun offset(p: Float): Float {
        val beside = cardWidth * NEIGHBOR
        val away = abs(p)
        val first = min(away, 1f) * (cardWidth / 2 + gap + beside / 2)
        val carousel = first + (away - 1f).coerceAtLeast(0f) * (beside + gap)
        val slide = away * cardWidth
        return (slide + (carousel - slide) * open) * if (p < 0) -1f else 1f
    }

    // The page a point is on, among the one in view (0) and its two
    // neighbors (-1, 1); null for none.
    fun pageAt(x: Float, y: Float): Int? = intArrayOf(0, -1, 1).firstOrNull { p ->
        val page = page(p.toFloat())
        x >= page.left && x < page.left + width * page.scale && y >= page.top && y < page.top + height * page.scale
    }

    // The pager put on the card: it lies at (left, top) in the window and is
    // turned about the middle of its top edge.
    fun pager(left: Int, top: Int, pagerWidth: Int): Shift = Shift(
        card.scale,
        card.left + left * card.scale - left - pagerWidth / 2f * (1f - card.scale),
        card.top + top * card.scale - top
    )

    // Page p's own view inside that pager, which has it at viewLeft, turned
    // about its corner.
    fun inPager(p: Float, viewLeft: Int, pagerLeft: Int, pagerTop: Int): Shift {
        val page = page(p)
        val shrink = page.scale / card.scale
        return Shift(
            shrink,
            (page.left - card.left) / card.scale + pagerLeft * shrink - pagerLeft - viewLeft,
            (page.top - card.top) / card.scale + pagerTop * shrink - pagerTop
        )
    }

    companion object {
        // A page beside the one in view, to its size.
        const val NEIGHBOR = 0.86f
        const val GAP_DP = 14
    }
}
