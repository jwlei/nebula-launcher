package com.supernova.launcher.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

// Nebula: the small pages' places in edit mode: 400 x 800 px at half size,
// 14 px apart.
class EditCarouselTest {

    private val card = EditCard(scale = 0.5f, left = 100f, top = 90f)
    private fun carousel(open: Float = 1f, card: EditCard = this.card) = EditCarousel(400, 800, card, 14f, open)

    @Test
    fun `the page in view is the card, those beside it smaller and dimmed`() {
        val carousel = carousel()
        assertEquals(EditCarousel.Page(100f, 90f, 0.5f, 0f), carousel.page(0f))

        val next = carousel.page(1f)
        assertEquals(0.43f, next.scale, EPS)
        assertEquals("a gap after the card", 300f + 14f, next.left, EPS)
        assertEquals("level with its middle", 90f + 200f, next.top + 800 * next.scale / 2, EPS)
        assertEquals(1f, next.dim, EPS)
    }

    @Test
    fun `the pages before mirror those after`() {
        val carousel = carousel()
        val before = carousel.page(-1f)
        assertEquals("a gap before the card", 100f - 14f, before.left + 400 * before.scale, EPS)
        assertEquals(carousel.offset(2f), -carousel.offset(-2f), EPS)
    }

    @Test
    fun `pages further out keep the gap`() {
        val carousel = carousel()
        val next = carousel.page(1f)
        assertEquals(next.left + 400 * next.scale + 14f, carousel.page(2f).left, EPS)
    }

    @Test
    fun `closed, the pages stand a window apart at full size`() {
        val closed = carousel(open = 0f, card = EditCard.FULL)
        assertEquals(EditCarousel.Page(0f, 0f, 1f, 0f), closed.page(0f))
        assertEquals(EditCarousel.Page(400f, 0f, 1f, 0f), closed.page(1f))
        assertEquals(EditCarousel.Shift(1f, 0f, 0f), closed.pager(0, 0, 400))
        assertEquals(EditCarousel.Shift(1f, 0f, 0f), closed.inPager(1f, 400, 0, 0))
    }

    // A point of a page view, through its own shift and the pager's, against
    // where the page is drawn.
    @Test
    fun `the live page lands on its picture`() {
        val carousel = carousel()
        val (left, top, width) = Triple(20, 40, 360)
        val pager = carousel.pager(left, top, width)
        listOf(-1f, 0f, 0.4f, 1f).forEach { p ->
            val viewLeft = (p * width).toInt()
            val own = carousel.inPager(p, viewLeft, left, top)
            val inPagerX = viewLeft + own.x + 30f * own.scale
            val inPagerY = own.y + 50f * own.scale
            val pivot = width / 2f
            val x = left + pager.x + pivot + (inPagerX - pivot) * pager.scale
            val y = top + pager.y + inPagerY * pager.scale
            val page = carousel.page(p)
            assertEquals("x at $p", page.left + (left + 30f) * page.scale, x, EPS)
            assertEquals("y at $p", page.top + (top + 50f) * page.scale, y, EPS)
        }
    }

    @Test
    fun `a point finds the page under it`() {
        val carousel = carousel()
        assertEquals(0, carousel.pageAt(200f, 300f))
        assertEquals(1, carousel.pageAt(330f, 300f))
        assertEquals(-1, carousel.pageAt(60f, 300f))
        assertNull("in the gap", carousel.pageAt(307f, 300f))
        assertNull("over the pages", carousel.pageAt(200f, 40f))
    }

    @Test
    fun `half way open it is half way there`() {
        assertEquals(EditCard(0.75f, 50f, 45f), EditCard.FULL.toward(card, 0.5f))
        assertTrue(carousel(open = 0.5f).page(1f).scale in 0.43f..0.5f)
    }

    private companion object {
        const val EPS = 0.01f
    }
}
