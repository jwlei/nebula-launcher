package com.supernova.launcher.ui.settings

import com.supernova.launcher.modes.HomeList
import com.supernova.launcher.modes.LettersLook
import com.supernova.launcher.modes.SearchLook
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

// Letters and search button border is greyed while it would draw nothing.
class LettersBorderTest {

    private fun outlined(button: Boolean, plate: Boolean, hides: Boolean = false) = lettersOutlined(
        HomeList(letters = LettersLook(plate = plate, autoHide = hides), search = SearchLook(shown = button))
    )

    @Test
    fun theBorderGoesRoundTheButtonOrTheLettersBackground() {
        assertTrue(outlined(button = true, plate = false))
        assertTrue(outlined(button = false, plate = true))
        assertFalse(outlined(button = false, plate = false))
    }

    // Letters that hide have no background, whatever its switch says.
    @Test
    fun lettersThatHideHaveNothingToOutline() {
        assertFalse(outlined(button = false, plate = true, hides = true))
        assertTrue(outlined(button = true, plate = true, hides = true))
    }
}
