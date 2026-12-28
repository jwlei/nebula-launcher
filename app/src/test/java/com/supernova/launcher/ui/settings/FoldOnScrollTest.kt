package com.supernova.launcher.ui.settings

import com.supernova.launcher.ui.settings.FoldOnScroll.Ask
import kotlin.test.Test
import kotlin.test.assertEquals

// A page's scroll folds its preview once and leaves the rest of that touch
// alone: the fold's own movement of the list isn't answered.
class FoldOnScrollTest {
    private val fold = FoldOnScroll()

    private fun drag() = fold.moved(resting = false, atTop = false, canOpen = false)

    @Test
    fun `a scroll down folds once, and nothing more until the list rests`() {
        drag()
        assertEquals(Ask.FOLD, fold.scrolled(12, canFold = true, busy = false))
        // The list moving under the finger as the preview folds: up, at the top.
        assertEquals(Ask.NONE, fold.scrolled(-80, canFold = false, busy = true))
        assertEquals(Ask.NONE, fold.scrolled(-40, canFold = false, busy = false))
        // Resting at the top after that touch doesn't open it again.
        assertEquals(Ask.NONE, fold.moved(resting = true, atTop = true, canOpen = true))
    }

    @Test
    fun `a later scroll that rests at the top opens it`() {
        drag()
        fold.scrolled(12, canFold = true, busy = false)
        fold.moved(resting = true, atTop = false, canOpen = true)
        drag()
        assertEquals(Ask.NONE, fold.scrolled(-300, canFold = false, busy = false))
        assertEquals(Ask.OPEN, fold.moved(resting = true, atTop = true, canOpen = true))
    }

    @Test
    fun `it stays folded short of the top, after a scroll that ended downward, or folded by hand`() {
        drag()
        fold.scrolled(-300, canFold = false, busy = false)
        assertEquals(Ask.NONE, fold.moved(resting = true, atTop = false, canOpen = true))
        drag()
        fold.scrolled(-300, canFold = false, busy = false)
        fold.scrolled(5, canFold = false, busy = false)
        assertEquals(Ask.NONE, fold.moved(resting = true, atTop = true, canOpen = true))
        drag()
        fold.scrolled(-300, canFold = false, busy = false)
        assertEquals(Ask.NONE, fold.moved(resting = true, atTop = true, canOpen = false))
    }

    @Test
    fun `a pinned or held preview isn't folded, nor one still moving`() {
        drag()
        assertEquals(Ask.NONE, fold.scrolled(12, canFold = false, busy = false))
        assertEquals(Ask.NONE, fold.scrolled(12, canFold = true, busy = true))
    }

    @Test
    fun `a jump the page makes itself folds without a touch to wait out`() {
        assertEquals(Ask.FOLD, fold.scrolled(400, canFold = true, busy = false))
        drag()
        fold.scrolled(-400, canFold = false, busy = false)
        assertEquals(Ask.OPEN, fold.moved(resting = true, atTop = true, canOpen = true))
    }

    // Folding can leave the rows at the top with nowhere further up to go.
    @Test
    fun `a pull at the top that moves nothing opens it, but not the touch that folded it`() {
        drag()
        fold.scrolled(12, canFold = true, busy = false)
        assertEquals(Ask.NONE, fold.moved(resting = true, atTop = true, canOpen = true))
        drag()
        assertEquals(Ask.OPEN, fold.moved(resting = true, atTop = true, canOpen = true))
    }

    // Each frame of the opening, the bar goes back to where it was taken hold
    // of, however little of the opening that frame had.
    @Test
    fun `a held bar stays where it is while the preview opens`() {
        assertEquals(30, FoldOnScroll.kept(moved = 30, row = 300..400, shown = 40..500))
        assertEquals(0, FoldOnScroll.kept(moved = 0, row = 300..400, shown = 40..470))
        // A preview that shrinks under it lets it down again.
        assertEquals(-20, FoldOnScroll.kept(moved = -20, row = 300..400, shown = 40..520))
    }

    @Test
    fun `a held bar gives way to the preview's foot, and is never under the screen's`() {
        // 60 up would have its title under the strip at 40.
        assertEquals(35, FoldOnScroll.kept(moved = 60, row = 75..175, shown = 40..500))
        assertEquals(50, FoldOnScroll.kept(moved = 0, row = 450..550, shown = 40..500))
    }

    @Test
    fun `the preview opens over a bar only where both have room`() {
        assertEquals(true, FoldOnScroll.roomFor(row = 100, shown = 40..500, growth = 360))
        assertEquals(false, FoldOnScroll.roomFor(row = 100, shown = 40..500, growth = 361))
    }

    // The same places as a scroll gives it, asked for from nothing.
    @Test
    fun `a row whose view is gone is laid out where it was, or at the edge of what shows`() {
        assertEquals(300, FoldOnScroll.placed(wanted = 300, height = 100, shown = 40..500))
        assertEquals(400, FoldOnScroll.placed(wanted = 450, height = 100, shown = 40..500))
        assertEquals(40, FoldOnScroll.placed(wanted = -200, height = 100, shown = 40..500))
        assertEquals(40, FoldOnScroll.placed(wanted = 300, height = 600, shown = 40..500))
    }
}
