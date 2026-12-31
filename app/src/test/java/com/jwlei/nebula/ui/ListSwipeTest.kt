package com.jwlei.nebula.ui

import com.google.android.material.bottomsheet.BottomSheetBehavior.STATE_COLLAPSED
import com.google.android.material.bottomsheet.BottomSheetBehavior.STATE_EXPANDED
import com.google.android.material.bottomsheet.BottomSheetBehavior.STATE_HIDDEN
import org.junit.Assert.assertEquals
import org.junit.Test

// Where edit mode's sheet of widgets and shortcuts rests after a swipe on its
// list, from part way up unless said otherwise.
class ListSwipeTest {

    private fun rest(movedDp: Int, velocityDp: Float = 0f, open: Boolean = false, atTop: Boolean = true): Int {
        val swipe = ListSwipe(FROM, open, atTop)
        swipe.velocityDp = velocityDp
        return swipe.restAt(FROM + movedDp * 2, density = 2f)
    }

    @Test
    fun `a list scrolled back up leaves the sheet where it is`() {
        assertEquals(STATE_COLLAPSED, rest(movedDp = 0, atTop = false))
        assertEquals(STATE_COLLAPSED, rest(movedDp = 0, velocityDp = 2000f, atTop = false))
        // On past the list's top, which drags the sheet along.
        assertEquals(STATE_COLLAPSED, rest(movedDp = 200, velocityDp = 2000f, atTop = false))
        assertEquals(STATE_EXPANDED, rest(movedDp = 200, open = true, atTop = false))
    }

    @Test
    fun `a swipe up opens it all the way, however it ends`() {
        assertEquals(STATE_EXPANDED, rest(movedDp = -100))
        assertEquals(STATE_EXPANDED, rest(movedDp = -100, velocityDp = 400f))
    }

    @Test
    fun `a swipe down closes it from any height`() {
        for (open in listOf(false, true)) {
            assertEquals(STATE_HIDDEN, rest(movedDp = 120, open = open))
            assertEquals(STATE_HIDDEN, rest(movedDp = 30, velocityDp = 900f, open = open))
        }
    }

    @Test
    fun `a nudge down, or one flicked back up, does not`() {
        assertEquals(STATE_COLLAPSED, rest(movedDp = 20))
        assertEquals(STATE_EXPANDED, rest(movedDp = 20, open = true))
        assertEquals(STATE_COLLAPSED, rest(movedDp = 120, velocityDp = -900f))
    }

    private companion object {
        const val FROM = 1000
    }
}
