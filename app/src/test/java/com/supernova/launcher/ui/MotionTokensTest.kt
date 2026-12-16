package com.supernova.launcher.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

// Nebula: the shared duration scale, and the folder's card on it. Only the
// const tokens are read (inlined), so Motion's interpolators, which need
// the Android runtime, are never built here.
class MotionTokensTest {

    @Test
    fun `the scale rises from short to long`() {
        assertTrue(Motion.SHORT_MS < Motion.MEDIUM_MS)
        assertTrue(Motion.MEDIUM_MS < Motion.LONG_MS)
    }

    @Test
    fun `the folder card opens and closes on the scale`() {
        assertEquals(Motion.LONG_MS, FolderReveal.OPEN_MS)
        assertEquals(Motion.MEDIUM_MS, FolderReveal.CLOSE_MS)
    }
}
