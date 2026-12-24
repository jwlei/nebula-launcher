package com.supernova.launcher.ui.settings

import kotlin.test.Test
import kotlin.test.assertEquals

// When a colour sheet saves an edit that is still going on, and that one only
// opened and closed saves nothing: a folder looked at follows the page still.
class PendingSaveTest {

    private var saves = 0
    private val posted = mutableListOf<Runnable>()
    private val saving = PendingSave({ posted += it }) { saves++ }

    private fun rest() = posted.forEach(Runnable::run)

    @Test
    fun aSheetClosedWithoutAPickSavesNothing() {
        saving.close()

        assertEquals(0, saves)
    }

    @Test
    fun anEditIsSavedOnceItRests() {
        saving.later()
        assertEquals(0, saves)

        rest()
        saving.close()
        assertEquals(1, saves)
    }

    @Test
    fun anEditStillToBeSavedIsSavedAsTheSheetCloses() {
        saving.later()
        saving.close()
        rest()

        assertEquals(1, saves)
    }

    @Test
    fun aPickThatIsDoneTakesThePlaceOfTheSaveStillToCome() {
        saving.later()
        saving.now()
        rest()
        saving.close()

        assertEquals(1, saves)
    }
}
