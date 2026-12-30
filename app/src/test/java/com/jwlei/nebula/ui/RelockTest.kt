package com.jwlei.nebula.ui

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RelockTest {
    private val relock = Relock()

    @Test
    fun `nothing unlocked, nothing locks`() = assertFalse(relock.due())

    @Test
    fun `an unlock locks again once`() {
        relock.unlocked(relocks = true)
        assertTrue(relock.due())
        assertFalse(relock.due())
    }

    @Test
    fun `with Relock automatically off it stays unlocked`() {
        relock.unlocked(relocks = false)
        assertFalse(relock.due())
    }

    @Test
    fun `a lock set by hand is left as set`() {
        relock.unlocked(relocks = true)
        relock.setByHand()
        assertFalse(relock.due())
    }

    @Test
    fun `each lock has its own`() {
        val other = Relock()
        relock.unlocked(relocks = true)
        assertFalse(other.due())
        assertTrue(relock.due())
    }
}
