package com.supernova.launcher.ui.theme

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

class PlateContrastTest {

    private val white = 0xFFFFFFFF.toInt()
    private val black = 0xFF000000.toInt()

    // The default theme: white menus, and a white drawer.
    @Test
    fun aPlateOnItsOwnColourTakesSomeOfItsText() {
        assertEquals(0xFFE1E1E1.toInt(), PlateContrast.standOut(white, black, white))
        val night = 0xFF1A2230.toInt()
        assertNotEquals(night, PlateContrast.standOut(night, white, 0xFF1E2735.toInt()))
    }

    @Test
    fun aPlateThatAlreadyStandsOutStaysAsItIs() {
        assertEquals(white, PlateContrast.standOut(white, black, 0xFF336699.toInt()))
    }

    @Test
    fun itsOpacityStays() {
        assertEquals(0x80, PlateContrast.standOut(0x80FFFFFF.toInt(), black, white) ushr 24)
    }
}
