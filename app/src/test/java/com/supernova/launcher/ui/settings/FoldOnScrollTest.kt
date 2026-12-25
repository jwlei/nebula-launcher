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

    @Test
    fun `a row the opening preview pushes out comes back, its top never over the start`() {
        val shown = 40..500
        assertEquals(0, FoldOnScroll.pushedOut(300..400, shown))
        assertEquals(60, FoldOnScroll.pushedOut(460..560, shown))
        // Taller than what is left in sight.
        assertEquals(60, FoldOnScroll.pushedOut(100..700, shown))
        // Partly over the start already: left where it is.
        assertEquals(0, FoldOnScroll.pushedOut(0..600, shown))
    }
}
