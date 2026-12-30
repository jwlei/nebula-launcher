package com.jwlei.nebula.ui

import com.jwlei.nebula.ui.DockFoldTouch.Way
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

// The swipes and presses that expand and fold the dock, and those that are
// left to the icon under the finger and to the home screen.
class DockFoldTouchTest {

    private val fold = DockFold().apply { set(expandable = true, closeOnLaunch = true) }
    private val touch = DockFoldTouch(fold)
    private val min = 50f

    private fun expand() {
        fold.on(DockFold.Event.SWIPE_UP)
    }

    @Test
    fun `a swipe up on the folded dock expands it once it has gone the distance`() {
        // The home screen's swipe up is kept out of it.
        assertEquals(setOf(Way.UP), touch.pressOnDock(100f, 900f, free = true))
        assertFalse(touch.moved(100f, 860f, min))
        assertFalse(fold.expanded)
        assertTrue(touch.moved(102f, 850f, min))
        assertTrue(fold.expanded)
        assertFalse("once a stream", touch.moved(102f, 700f, min))
    }

    @Test
    fun `a swipe down on the folded dock and up on the expanded one are the home screen's`() {
        touch.pressOnDock(100f, 900f, free = true)
        assertFalse(touch.moved(100f, 960f, min))
        expand()
        assertEquals(setOf(Way.DOWN), touch.pressOnDock(100f, 600f, free = true))
        assertFalse(touch.moved(100f, 500f, min))
        assertTrue(fold.expanded)
    }

    @Test
    fun `a swipe down on the expanded dock folds it`() {
        expand()
        touch.pressOnDock(100f, 600f, free = true)
        assertTrue(touch.moved(100f, 650f, min))
        assertFalse(fold.expanded)
    }

    @Test
    fun `a press beside the dock that took the resize frame down is dropped, and the dock stays`() {
        fold.hold(DockFold.Hold.RESIZE, up = true)
        assertFalse("the frame's first", touch.pressOutside())
        fold.hold(DockFold.Hold.RESIZE, up = false)
        assertTrue(touch.usedOutside())
        assertTrue(touch.swallows(ends = true))
        assertTrue(fold.expanded)
        assertTrue("the next one folds it", touch.pressOutside())
        assertFalse("beside a folded dock the press goes on", touch.usedOutside())
    }

    @Test
    fun `the pressed icon's own swipe wins`() {
        touch.pressOnDock(100f, 900f, free = true)
        touch.iconClaims(setOf(Way.UP))
        assertFalse(touch.moved(100f, 800f, min))
        assertFalse(fold.expanded)
        // Its swipe down leaves the dock its swipe up.
        touch.pressOnDock(100f, 900f, free = true)
        touch.iconClaims(setOf(Way.DOWN))
        assertTrue(touch.moved(100f, 800f, min))
    }

    @Test
    fun `a widget that scrolls that way, a drag and a menu keep the swipe`() {
        assertEquals(emptySet<Way>(), touch.pressOnDock(100f, 900f, free = true, claimed = setOf(Way.UP)))
        assertFalse(touch.moved(100f, 800f, min))
        assertEquals(emptySet<Way>(), touch.pressOnDock(100f, 900f, free = false))
        assertFalse(touch.moved(100f, 800f, min))
        // A long press armed a drag since the press.
        touch.pressOnDock(100f, 900f, free = true)
        assertFalse(touch.moved(100f, 800f, min, free = false))
        assertFalse(touch.moved(100f, 800f, min))
        assertFalse(fold.expanded)
    }

    @Test
    fun `a second finger mid-swipe leaves the dock as it is`() {
        touch.pressOnDock(100f, 900f, free = true)
        assertFalse(touch.moved(100f, 870f, min))
        touch.secondFinger()
        assertFalse(touch.moved(100f, 800f, min))
        assertFalse(touch.lifted(100f, 800f, min))
        assertFalse(fold.expanded)
    }

    @Test
    fun `a swipe the system may take waits for the lift`() {
        val ways = touch.pressOnDock(100f, 900f, free = true, systems = setOf(Way.UP))
        assertEquals("still kept from the home screen", setOf(Way.UP), ways)
        assertFalse(touch.moved(100f, 700f, min))
        assertFalse(fold.expanded)
        assertTrue(touch.lifted(100f, 700f, min))
        assertTrue(fold.expanded)
        // Down is the system's in the one-handed zone.
        touch.pressOnDock(100f, 900f, free = true, systems = setOf(Way.DOWN))
        assertFalse(touch.moved(100f, 960f, min))
        assertFalse("back where it began", touch.lifted(100f, 910f, min))
        assertTrue(fold.expanded)
        touch.pressOnDock(100f, 900f, free = true, systems = setOf(Way.DOWN))
        assertTrue(touch.lifted(100f, 960f, min))
        assertFalse(fold.expanded)
    }

    @Test
    fun `a swipe sideways is not the dock's, nor what it turns into`() {
        touch.pressOnDock(100f, 900f, free = true)
        assertFalse(touch.moved(160f, 880f, min))
        assertFalse(touch.moved(160f, 700f, min))
        assertFalse(fold.expanded)
        // More sideways than up, short of the distance: still open.
        touch.pressOnDock(100f, 900f, free = true)
        assertFalse(touch.moved(130f, 880f, min))
        assertTrue(touch.moved(130f, 820f, min))
    }

    @Test
    fun `a press outside folds the expanded dock and is used up to its lift`() {
        assertFalse("folded: the press is the page's", touch.pressOutside())
        assertFalse(touch.swallows(ends = false))
        expand()
        assertTrue(touch.pressOutside())
        assertFalse(fold.expanded)
        assertTrue(touch.swallows(ends = false))
        assertTrue(touch.swallows(ends = true))
        assertFalse(touch.swallows(ends = false))
    }

    @Test
    fun `a press outside under a hold is left to what holds the dock`() {
        fold.hold(DockFold.Hold.RESIZE, up = true)
        assertFalse(touch.pressOutside())
        assertTrue(fold.expanded)
    }

    @Test
    fun `a dock that doesn't expand takes nothing`() {
        fold.set(expandable = false, closeOnLaunch = true)
        assertEquals(emptySet<Way>(), touch.pressOnDock(100f, 900f, free = true))
        assertFalse(touch.moved(100f, 700f, min))
        assertFalse(touch.pressOutside())
    }

    // #47: the drawer opens with that swipe.
    @Test
    fun `with Swipe up to expand off the swipe is the home screen's and the rest stays`() {
        touch.swipeExpands = false
        assertFalse("the drawer's arrow shows", touch.expandsOnSwipe)
        assertEquals(emptySet<Way>(), touch.pressOnDock(100f, 900f, free = true))
        assertFalse(touch.moved(100f, 700f, min))
        assertFalse(fold.expanded)

        assertTrue("by the Expand dock action", fold.on(DockFold.Event.TOGGLE))
        assertEquals(setOf(Way.DOWN), touch.pressOnDock(100f, 600f, free = true))
        assertTrue(touch.moved(100f, 650f, min))
        assertFalse(fold.expanded)
    }
}
