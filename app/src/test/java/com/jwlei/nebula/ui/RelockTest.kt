package com.jwlei.nebula.ui

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RelockTest {
    private val relock = Relock()

    @Test
    fun `nothing unlocked, nothing locks`() = assertFalse(relock.due(relocks = true))

    @Test
    fun `an unlock locks again once`() {
        relock.unlocked()
        assertTrue(relock.due(relocks = true))
        assertFalse(relock.due(relocks = true))
    }

    @Test
    fun `Relock automatically counts as it is on leaving, off for good`() {
        relock.unlocked()
        assertFalse(relock.due(relocks = false))
        assertFalse(relock.due(relocks = true))
    }

    @Test
    fun `the padlock's tick counts over the setting, for that unlock`() {
        relock.unlocked(relocks = true)
        assertTrue(relock.due(relocks = false))
        relock.unlocked(relocks = false)
        assertFalse(relock.due(relocks = true))
        relock.unlocked()
        assertTrue(relock.due(relocks = true))
    }

    @Test
    fun `a lock set by hand is left as set`() {
        relock.unlocked()
        relock.setByHand()
        assertFalse(relock.due(relocks = true))
    }

    @Test
    fun `each lock has its own`() {
        val other = Relock()
        relock.unlocked()
        assertFalse(other.due(relocks = true))
        assertTrue(relock.due(relocks = true))
    }
}
