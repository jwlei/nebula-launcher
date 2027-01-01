package com.jwlei.nebula.ui

import com.jwlei.nebula.data.GesturePick
import com.jwlei.nebula.data.IconGesture
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GestureDraftTest {

    private val camera = GesturePick("com.camera/.Main@0", "Camera")
    private val clock = GesturePick("com.clock/.Main@0", "Clock")

    // An icon with an action on its swipe up alone.
    private fun draft() = GestureDraft { if (it == IconGesture.UP) camera else GesturePick.NONE }

    @Test
    fun `a sheet just opened has nothing to save`() {
        assertEquals(camera, draft()[IconGesture.UP])
        assertEquals(GesturePick.NONE, draft()[IconGesture.DOWN])
        assertTrue(draft().changes().isEmpty())
    }

    @Test
    fun `picks are held, and each changed gesture is one change`() {
        val draft = draft()
        draft[IconGesture.UP] = clock
        draft[IconGesture.DOUBLE_TAP] = camera
        assertEquals(clock, draft[IconGesture.UP])
        assertEquals(mapOf(IconGesture.UP to clock, IconGesture.DOUBLE_TAP to camera), draft.changes())
    }

    @Test
    fun `a gesture picked back to what it was is no change`() {
        val draft = draft()
        draft[IconGesture.UP] = clock
        draft[IconGesture.UP] = camera
        assertTrue(draft.changes().isEmpty())
    }

    @Test
    fun `reset clears every gesture, and only those that had an action are changes`() {
        val draft = draft()
        draft[IconGesture.LEFT] = clock
        draft.clear()
        IconGesture.entries.forEach { assertEquals(GesturePick.NONE, draft[it]) }
        assertEquals(mapOf(IconGesture.UP to GesturePick.NONE), draft.changes())
    }

    @Test
    fun `what is taken to store is no change after it, until picked anew`() {
        val draft = draft()
        draft[IconGesture.UP] = clock
        assertEquals(mapOf(IconGesture.UP to clock), draft.take())
        assertTrue(draft.take().isEmpty())
        draft[IconGesture.UP] = camera
        assertEquals(mapOf(IconGesture.UP to camera), draft.take())
    }

    @Test
    fun `a reset undone puts every gesture back`() {
        val draft = draft()
        val before = draft.held()
        draft.clear()
        draft.take()
        draft.restore(before)
        assertEquals(mapOf(IconGesture.UP to camera), draft.take())
    }
}
