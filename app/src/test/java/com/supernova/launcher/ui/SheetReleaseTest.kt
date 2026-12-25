package com.supernova.launcher.ui

import com.google.android.material.bottomsheet.BottomSheetBehavior.STATE_DRAGGING
import com.google.android.material.bottomsheet.BottomSheetBehavior.STATE_EXPANDED
import com.google.android.material.bottomsheet.BottomSheetBehavior.STATE_SETTLING
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SheetReleaseTest {
    private val release = SheetRelease()

    private fun letGo() {
        release.onState(STATE_DRAGGING)
        release.onState(STATE_SETTLING)
    }

    private fun step(from: Float, to: Float, state: Int = STATE_SETTLING, animated: Boolean = false) =
        release.end(state, from, to, animated)

    @Test
    fun `the first step after letting go says where the sheet lands`() {
        letGo()
        assertEquals(SheetRelease.End.CLOSED, step(from = 0.8f, to = 0.7f))
        letGo()
        assertEquals(SheetRelease.End.OPEN, step(from = 0.8f, to = 0.9f))
    }

    @Test
    fun `a step that moves nothing waits for the next`() {
        letGo()
        assertNull(step(from = 0.8f, to = 0.8f))
        assertEquals(SheetRelease.End.CLOSED, step(from = 0.8f, to = 0.7f))
    }

    @Test
    fun `it lands once`() {
        letGo()
        step(from = 0.8f, to = 0.7f)
        assertNull(step(from = 0.7f, to = 0.6f))
    }

    @Test
    fun `under the finger, and with animations on, the sheet moves as it does`() {
        release.onState(STATE_DRAGGING)
        assertNull(step(from = 0.8f, to = 0.7f, state = STATE_DRAGGING))
        release.onState(STATE_SETTLING)
        assertNull(step(from = 0.8f, to = 0.7f, animated = true))
    }

    @Test
    fun `a sheet no finger moved is left alone`() {
        release.onState(STATE_SETTLING)
        assertNull(step(from = 1f, to = 0.3f))
        letGo()
        release.onState(STATE_EXPANDED)
        release.onState(STATE_SETTLING)
        assertNull(step(from = 1f, to = 0.3f))
    }
}
