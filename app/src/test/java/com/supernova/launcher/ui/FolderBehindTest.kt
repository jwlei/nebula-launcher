package com.supernova.launcher.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class FolderBehindTest {

    // Until the shade is set, each way of opening keeps the one it had.
    @Test
    fun `an unset shade is the way of opening's own`() {
        assertEquals(0, FolderBehind.dimFor(FolderBehind.DIM_AUTO, fullScreen = false))
        assertEquals(FolderBehind.FULL_SCREEN_DIM, FolderBehind.dimFor(FolderBehind.DIM_AUTO, fullScreen = true))
    }

    // Set, it is the same for both, none included.
    @Test
    fun `a set shade holds for a window and for full screen`() {
        assertEquals(40, FolderBehind.dimFor(40, fullScreen = false))
        assertEquals(40, FolderBehind.dimFor(40, fullScreen = true))
        assertEquals(0, FolderBehind.dimFor(0, fullScreen = true))
    }

    @Test
    fun `the shade stops short of black`() {
        assertEquals(FolderBehind.DIM_MAX, FolderBehind.dimFor(100, fullScreen = false))
        assertEquals(0, FolderBehind.alphaOf(0))
        assertEquals(128, FolderBehind.alphaOf(50))
    }
}
