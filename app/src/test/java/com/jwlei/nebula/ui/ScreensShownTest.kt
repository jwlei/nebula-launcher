package com.jwlei.nebula.ui

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

// When Nebula has been left for something else (NebulaLeft).
class ScreensShownTest {
    private val shown = ScreensShown().apply { started() }

    @Test
    fun `an app over the home screen is leaving`() = assertTrue(shown.stopped(remade = false))

    @Test
    fun `Settings and back is not, an app opened from there is`() {
        shown.started()
        assertFalse(shown.stopped(remade = false))
        assertTrue(shown.stopped(remade = false))
    }

    @Test
    fun `a screen made anew is not`() {
        assertFalse(shown.stopped(remade = true))
        shown.started()
        assertTrue(shown.stopped(remade = false))
    }
}
