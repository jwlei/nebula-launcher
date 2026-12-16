package com.supernova.launcher.ui.settings

import com.supernova.launcher.ui.settings.ThemeNameCheck.Problem
import com.supernova.launcher.ui.settings.ThemeNameCheck.Rule
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

// Naming a theme: an empty name is refused, a rename onto another theme's
// name too, and saving over a saved theme warns once before it goes ahead.
class ThemeNameCheckTest {

    private val save = Rule(listOf("Dusk", "Dawn"), replacing = true)
    private val rename = Rule(listOf("Dusk"), replacing = false)

    @Test
    fun anEmptyNameIsRefused() {
        assertEquals(Problem.EMPTY, ThemeNameCheck.problem("", save, warned = null))
    }

    @Test
    fun aRenameOntoAnotherThemesNameIsRefused() {
        assertEquals(Problem.TAKEN, ThemeNameCheck.problem("Dusk", rename, warned = "Dusk"))
    }

    @Test
    fun savingOverASavedThemeWarnsFirstThenGoesAhead() {
        assertEquals(Problem.REPLACES, ThemeNameCheck.problem("Dusk", save, warned = null))
        assertNull(ThemeNameCheck.problem("Dusk", save, warned = "Dusk"))
    }

    @Test
    fun aWarningForOneNameDoesNotCoverAnother() {
        assertEquals(Problem.REPLACES, ThemeNameCheck.problem("Dawn", save, warned = "Dusk"))
    }

    @Test
    fun aFreeNameIsKept() {
        assertNull(ThemeNameCheck.problem("Noon", save, warned = null))
        assertNull(ThemeNameCheck.problem("Noon", rename, warned = null))
    }
}
