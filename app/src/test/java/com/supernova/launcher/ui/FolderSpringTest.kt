package com.supernova.launcher.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FolderSpringTest {

    @Test
    fun `starts closed and settles open`() {
        assertEquals(0f, FolderSpring.at(0f), 0f)
        assertEquals(1f, FolderSpring.at(1f), 0f)
        // Nothing to jump as it ends.
        assertEquals(1f, FolderSpring.at(0.999f), 0.005f)
    }

    @Test
    fun `goes a little past the end, and only a little`() {
        val peak = (0..100).maxOf { FolderSpring.at(it / 100f) }
        assertTrue("peak $peak", peak > 1.005f && peak < 1.03f)
    }

    // What the card's arrow comes with (FolderReveal.onShaped), not the end.
    @Test
    fun `the card is taken as shaped little over a third through its time`() {
        val first = (0..100).first { FolderSpring.at(it / 100f) >= FolderReveal.SHAPED_AT }
        assertTrue("first at $first", first in 35..42)
    }

    @Test
    fun `is neither over at once nor slow to start`() {
        assertTrue(FolderSpring.at(0.1f) in 0.1f..0.3f)
        assertTrue(FolderSpring.at(0.25f) in 0.5f..0.75f)
    }
}
