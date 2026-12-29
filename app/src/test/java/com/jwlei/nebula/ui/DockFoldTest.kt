package com.jwlei.nebula.ui

import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.withFolders
import com.jwlei.nebula.ui.DockFold.Event
import com.jwlei.nebula.ui.DockFold.Hold
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

// The foldable dock: what expands it, what folds it and what keeps it open.
class DockFoldTest {

    private val told = mutableListOf<Boolean>()

    private fun fold(expandable: Boolean = true, closeOnLaunch: Boolean = true) =
        DockFold { told += it }.apply { set(expandable, closeOnLaunch) }

    private fun expanded(closeOnLaunch: Boolean = true) =
        fold(closeOnLaunch = closeOnLaunch).apply { on(Event.SWIPE_UP) }

    @Test
    fun `the home screen is as dark behind the expanded dock as behind a folder there`() {
        val unset = LauncherPrefs()
        assertEquals(FolderBehind.FULL_SCREEN_DIM, DockFold.shadePercent(unset))
        assertEquals(30, DockFold.shadePercent(unset.withFolders { copy(folderDim = 30) }))
        assertEquals("Darken set to none", 0, DockFold.shadePercent(unset.withFolders { copy(folderDim = 0) }))
    }

    @Test
    fun `a dock that doesn't expand never does and takes no event`() {
        val dock = fold(expandable = false)
        Event.entries.forEach { assertFalse("$it", dock.on(it)) }
        dock.hold(Hold.EDIT_MODE, up = true)
        assertFalse(dock.expanded)
        assertEquals(emptyList<Boolean>(), told)
    }

    @Test
    fun `a swipe up expands the folded dock, and goes on from the expanded one`() {
        val dock = fold()
        assertFalse(dock.expanded)
        assertTrue(dock.on(Event.SWIPE_UP))
        assertTrue(dock.expanded)
        assertFalse("to the home screen's own swipe up", dock.on(Event.SWIPE_UP))
        assertTrue(dock.expanded)
        assertEquals(listOf(true), told)
    }

    @Test
    fun `what the dock says it takes is what it then takes`() {
        val own = listOf(Event.SWIPE_UP, Event.SWIPE_DOWN, Event.TAP_OUTSIDE, Event.BACK, Event.TOGGLE)
        val docks = listOf(
            "folded" to { fold() }, "expanded" to { expanded() },
            "held" to { fold().apply { hold(Hold.RESIZE, up = true) } },
            "plain" to { fold(expandable = false) }
        )
        docks.forEach { (name, make) ->
            Event.entries.forEach { event ->
                val dock = make()
                val says = dock.takes(event)
                assertEquals("$event on a $name dock", says, dock.on(event))
                if (event !in own) assertFalse("$event", says)
            }
        }
    }

    @Test
    fun `a drag that leaves the dock folds it`() {
        val dock = expanded()
        dock.hold(Hold.DRAG, up = true)
        dock.hold(Hold.DRAG, up = false)
        assertTrue(dock.expanded)
        assertFalse(dock.on(Event.DRAG_LEFT))
        assertFalse(dock.expanded)
    }

    @Test
    fun `a swipe down, a tap outside and Back fold the expanded dock and are its own`() {
        listOf(Event.SWIPE_DOWN, Event.TAP_OUTSIDE, Event.BACK).forEach { event ->
            val dock = expanded()
            assertTrue("$event", dock.on(event))
            assertFalse("$event", dock.expanded)
            assertFalse("$event on the folded dock", dock.on(event))
        }
    }

    @Test
    fun `Home and leaving the home screen fold it and go on`() {
        listOf(Event.HOME, Event.LEFT_HOME).forEach { event ->
            val dock = expanded()
            assertFalse("$event", dock.on(event))
            assertFalse("$event", dock.expanded)
        }
    }

    @Test
    fun `a launch folds it unless that is turned off`() {
        val closing = expanded()
        assertFalse(closing.on(Event.LAUNCHED))
        assertFalse(closing.expanded)
        val staying = expanded(closeOnLaunch = false)
        staying.on(Event.LAUNCHED)
        assertTrue(staying.expanded)
    }

    @Test
    fun `the toggle expands and folds`() {
        val dock = fold()
        assertTrue(dock.on(Event.TOGGLE))
        assertTrue(dock.expanded)
        assertTrue(dock.on(Event.TOGGLE))
        assertFalse(dock.expanded)
        assertEquals(listOf(true, false), told)
    }

    @Test
    fun `a hold expands the dock and nothing folds it meanwhile`() {
        Hold.entries.forEach { hold ->
            val dock = fold()
            dock.hold(hold, up = true)
            assertTrue("$hold", dock.expanded)
            listOf(Event.SWIPE_DOWN, Event.TAP_OUTSIDE, Event.BACK, Event.TOGGLE).forEach {
                assertFalse("$it under $hold goes on", dock.on(it))
                assertTrue("$it under $hold", dock.expanded)
            }
        }
    }

    @Test
    fun `the dock stays expanded as the last hold lets go, until it is folded`() {
        val dock = fold()
        dock.hold(Hold.DRAG, up = true)
        dock.hold(Hold.EDIT_MODE, up = true)
        dock.hold(Hold.DRAG, up = false)
        assertFalse("edit mode still holds it", dock.on(Event.BACK))
        dock.hold(Hold.EDIT_MODE, up = false)
        assertTrue(dock.expanded)
        assertTrue(dock.on(Event.BACK))
        assertFalse(dock.expanded)
        assertEquals(listOf(true, false), told)
    }

    // Home in edit mode, or a launch from an item's menu: whichever of the
    // two the activity hears of first, the dock ends up folded.
    @Test
    fun `Home, leaving and a launch under a hold fold the dock as the hold lets go`() {
        listOf(Event.HOME, Event.LEFT_HOME, Event.DRAG_LEFT, Event.LAUNCHED).forEach { event ->
            val dock = fold()
            dock.hold(Hold.ITEM_MENU, up = true)
            dock.on(event)
            assertTrue("$event", dock.expanded)
            dock.hold(Hold.ITEM_MENU, up = false)
            assertFalse("$event", dock.expanded)
        }
        val staying = fold(closeOnLaunch = false)
        staying.hold(Hold.ITEM_MENU, up = true)
        staying.on(Event.LAUNCHED)
        staying.hold(Hold.ITEM_MENU, up = false)
        assertTrue(staying.expanded)
    }

    @Test
    fun `a dock that stops expanding is folded, and one that starts under a hold is expanded`() {
        val dock = expanded()
        dock.set(expandable = false, closeOnLaunch = true)
        assertFalse(dock.expanded)
        dock.set(expandable = true, closeOnLaunch = true)
        assertFalse("it was folded", dock.expanded)
        val held = fold(expandable = false)
        held.hold(Hold.EDIT_MODE, up = true)
        held.set(expandable = true, closeOnLaunch = true)
        assertTrue(held.expanded)
    }
}
