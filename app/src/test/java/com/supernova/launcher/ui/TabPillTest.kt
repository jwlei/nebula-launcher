package com.supernova.launcher.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class TabPillTest {

    @Test
    fun `a pill keeps its inset in a bar of one row`() {
        assertEquals(6, TabPill.inset(height = 48, density = 1f))
        assertEquals(6, TabPill.inset(height = 36, density = 1f))
        assertEquals(18, TabPill.inset(height = 144, density = 3f))
    }

    @Test
    fun `a pill stays 24 dp tall in a lower row, so only the room between rows shrinks`() {
        assertEquals(2, TabPill.inset(height = 28, density = 1f))
        assertEquals(6, TabPill.inset(height = 84, density = 3f))
    }

    @Test
    fun `a pill fills a tab lower than itself`() {
        assertEquals(0, TabPill.inset(height = 20, density = 1f))
    }
}
