package com.supernova.launcher.widget.own

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

// When Nebula's own widgets take the system's Material You palette: in
// another launcher, on Android 12 and up, with no Nebula widget colours set.
class SystemLookTest {

    private val s = 31

    @Test
    fun anotherLauncherWithoutNebulaColoursTakesTheSystemPalette() {
        assertTrue(SystemLook.applies(s, styled = false) { false })
    }

    @Test
    fun nebulasHomeScreenKeepsItsOwnLook() {
        assertFalse(SystemLook.applies(s, styled = false) { true })
    }

    @Test
    fun nebulasColoursWinAndTheHostIsNotAsked() {
        assertFalse(SystemLook.applies(s, styled = true) { error("asked the widget service") })
    }

    @Test
    fun beforeAndroid12ThereIsNoSystemPalette() {
        assertFalse(SystemLook.applies(s - 1, styled = false) { false })
    }
}
