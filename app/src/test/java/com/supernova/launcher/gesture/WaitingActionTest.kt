package com.supernova.launcher.gesture

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class WaitingActionTest {

    private val action = WaitingAction()
    private val recents = GestureBinding(GestureAction.RECENTS)
    private val panel = GestureBinding(GestureAction.QUICK_SETTINGS)

    @Test
    fun `one that waits runs once`() {
        action.hold(recents, nowMs = 0, fromElsewhere = true)
        assertEquals(recents, action.take(nowMs = 500))
        assertNull(action.take(nowMs = 600))
    }

    @Test
    fun `one that waited too long is gone`() {
        action.hold(recents, nowMs = 0, fromElsewhere = true)
        assertNull(action.take(nowMs = WaitingAction.WAIT_MS + 1))
        assertNull(action.take(nowMs = 1))
    }

    @Test
    fun `Home calls it off`() {
        action.hold(recents, nowMs = 0, fromElsewhere = true)
        action.drop()
        assertNull(action.take(nowMs = 1))
    }

    @Test
    fun `sent again while what it opened is up, it does not open twice`() {
        action.ran(panel)
        action.hold(panel, nowMs = 100, fromElsewhere = false)
        action.focusBack()
        assertNull(action.take(nowMs = 900))
    }

    @Test
    fun `another action waits for what the first one opened to close`() {
        action.ran(panel)
        action.hold(recents, nowMs = 100, fromElsewhere = false)
        action.focusBack()
        assertEquals(recents, action.take(nowMs = 900))
    }

    @Test
    fun `sent again from another app, or after it closed, it runs again`() {
        action.ran(recents)
        action.hold(recents, nowMs = 100, fromElsewhere = true)
        assertEquals(recents, action.take(nowMs = 200))

        action.ran(recents)
        action.focusBack()
        action.hold(recents, nowMs = 300, fromElsewhere = false)
        assertEquals(recents, action.take(nowMs = 400))
    }
}
