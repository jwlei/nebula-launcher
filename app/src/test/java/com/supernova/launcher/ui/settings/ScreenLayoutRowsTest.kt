package com.supernova.launcher.ui.settings

import com.supernova.launcher.ui.HomeOrientation
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

// Nebula: Separate home screen in landscape is greyed while the home screen
// never turns (ScreenLayoutRows.staysUpright), and the one for the unfolded
// screen on a phone without one (neverWide).
class ScreenLayoutRowsTest {

    private fun upright(orientation: HomeOrientation, wide: Boolean = false, systemTurns: Boolean = false) =
        ScreenLayoutRows.staysUpright(orientation, wide, systemTurns)

    @Test
    fun aPhoneStaysUprightByDefault() {
        assertTrue(upright(HomeOrientation.DEFAULT))
        assertTrue(upright(HomeOrientation.PORTRAIT))
        assertFalse(upright(HomeOrientation.AUTO_ROTATE))
        assertFalse(upright(HomeOrientation.LANDSCAPE))
    }

    @Test
    fun aWideScreenTurnsByDefault() {
        assertFalse(upright(HomeOrientation.DEFAULT, wide = true))
        assertTrue(upright(HomeOrientation.PORTRAIT, wide = true))
    }

    // From Android 16 the system turns a wide screen whatever is set, and a
    // phone as before.
    @Test
    fun theSystemTurnsAWideScreenHeldUpright() {
        assertEquals(
            listOf(false, true),
            listOf(true, false).map { upright(HomeOrientation.PORTRAIT, wide = it, systemTurns = true) }
        )
    }

    // Folded or not, a foldable has it, and so does whatever is wide now.
    @Test
    fun onlyAPhoneThatNeverUnfoldsHasNoUnfoldedScreen() {
        assertTrue(ScreenLayoutRows.neverWide(wide = false, hinged = false, on = false))
        assertFalse(ScreenLayoutRows.neverWide(wide = false, hinged = true, on = false))
        assertFalse(ScreenLayoutRows.neverWide(wide = true, hinged = false, on = false))
        assertFalse(ScreenLayoutRows.neverWide(wide = false, hinged = false, on = true))
    }
}
