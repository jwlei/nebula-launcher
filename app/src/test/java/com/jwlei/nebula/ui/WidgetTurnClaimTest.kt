package com.jwlei.nebula.ui

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

// An open folder's pages and the pages of the dock it is in.
class WidgetTurnClaimTest {

    private val claim = WidgetTurnClaim(slop = 10)

    @Test
    fun `on its first page the folder has the swipe left, the dock the one right`() {
        claim.down(left = true, right = false)
        assertTrue(claim.claims(-30f))
        claim.down(left = true, right = false)
        assertFalse(claim.claims(30f))
    }

    @Test
    fun `on its last page it is the other way round`() {
        claim.down(left = false, right = true)
        assertFalse(claim.claims(-30f))
        assertTrue(claim.claims(30f))
    }

    @Test
    fun `a swipe the folder has stays its own when the finger goes back`() {
        claim.down(left = true, right = false)
        assertTrue(claim.claims(-30f))
        assertTrue(claim.claims(30f))
        // Within the slop it is no swipe yet.
        claim.down(left = true, right = false)
        assertTrue(claim.claims(-5f))
        assertFalse(claim.claims(30f))
    }

    @Test
    fun `a press beside a folder leaves both ways to the dock`() {
        claim.down(left = true, right = true)
        assertTrue(claim.claims(-30f))
        claim.down(left = false, right = false)
        assertFalse(claim.claims(-30f))
        assertFalse(claim.claims(30f))
    }
}
