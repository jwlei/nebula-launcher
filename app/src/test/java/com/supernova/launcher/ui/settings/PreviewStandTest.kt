package com.supernova.launcher.ui.settings

import com.supernova.launcher.ui.settings.PreviewSwipe.Way
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

// What a tap, a swipe and the arrow do to a page's preview as it stands, and
// what keeps it open.
class PreviewStandTest {
    private val folded = PreviewStand(folded = true)
    private val whole = PreviewStand()
    private val more = PreviewStand(more = true)
    private val enlarged = PreviewStand(enlarged = true, more = true)

    @Test
    fun `a tap opens the strip, and enlarges or shrinks an open preview with more to show`() {
        assertEquals(PreviewAsk.OPEN, folded.onTap)
        assertEquals(PreviewAsk.OPEN, folded.copy(more = true).onTap)
        assertEquals(PreviewAsk.NONE, whole.onTap)
        assertEquals(PreviewAsk.ENLARGE, more.onTap)
        assertEquals(PreviewAsk.SHRINK, enlarged.onTap)
    }

    @Test
    fun `the arrow points the way its tap takes the preview`() {
        assertEquals(PreviewAsk.OPEN to true, folded.onArrow to folded.arrowDown)
        assertEquals(PreviewAsk.ENLARGE to true, more.onArrow to more.arrowDown)
        assertEquals(PreviewAsk.SHRINK to false, enlarged.onArrow to enlarged.arrowDown)
        assertEquals(PreviewAsk.FOLD to false, whole.onArrow to whole.arrowDown)
    }

    @Test
    fun `a swipe up folds an open preview of any size and one down opens the strip`() {
        listOf(whole, more, enlarged).forEach {
            assertEquals(PreviewAsk.FOLD, it.onSwipe(Way.UP))
            assertEquals(PreviewAsk.NONE, it.onSwipe(Way.DOWN))
        }
        assertEquals(PreviewAsk.OPEN, folded.onSwipe(Way.DOWN))
        assertEquals(PreviewAsk.NONE, folded.onSwipe(Way.UP))
    }

    private val keeps = PreviewKept()

    @Test
    fun `opened by hand after a scroll folded it, it is kept open`() {
        keeps.folded(byScroll = true)
        keeps.opened(byUser = true, folds = true)
        assertTrue(keeps.kept)
    }

    @Test
    fun `a swipe up lets go of it, and opening it again does not keep it`() {
        keeps.folded(byScroll = true)
        keeps.opened(byUser = true, folds = true)
        keeps.folded(byScroll = false)
        assertFalse(keeps.kept)
        keeps.opened(byUser = true, folds = true)
        assertFalse(keeps.kept)
    }

    @Test
    fun `one that opens by itself is not kept open`() {
        keeps.folded(byScroll = true)
        assertTrue(keeps.byScroll)
        keeps.opened(byUser = false, folds = true)
        assertFalse(keeps.kept)
        assertFalse(keeps.byScroll)
    }

    @Test
    fun `with folding on scroll turned off meanwhile there is nothing to keep it from`() {
        keeps.folded(byScroll = true)
        keeps.opened(byUser = true, folds = false)
        assertFalse(keeps.kept)
    }
}
