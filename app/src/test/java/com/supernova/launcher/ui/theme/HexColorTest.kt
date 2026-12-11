package com.supernova.launcher.ui.theme

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HexColorTest {

    @Test
    fun sixDigitsAreSolidAndEightCarryTheirOpacity() {
        assertEquals(0xFF3F51B5.toInt(), HexColor.parse("#3F51B5"))
        assertEquals(0x803F51B5.toInt(), HexColor.parse("#803F51B5"))
        assertFalse(HexColor.hasAlpha("#3F51B5"))
        assertTrue(HexColor.hasAlpha("#803F51B5"))
    }

    @Test
    fun aPastedColourReadsWithoutItsHashOrWithSpaces() {
        assertEquals(0xFF3F51B5.toInt(), HexColor.parse("3f51b5"))
        assertEquals(0xFF3F51B5.toInt(), HexColor.parse("  #3F51B5\n"))
    }

    @Test
    fun anythingElseIsNoColour() {
        assertNull(HexColor.parse(""))
        assertNull(HexColor.parse("#FFF"))
        assertNull(HexColor.parse("#GG000000"))
        assertNull(HexColor.parse("red"))
    }

    @Test
    fun formatRoundTrips() {
        assertEquals("#803F51B5", HexColor.format(0x803F51B5.toInt()))
        assertEquals("#3F51B5", HexColor.format(0x803F51B5.toInt(), withAlpha = false))
        assertEquals(0x803F51B5.toInt(), HexColor.parse(HexColor.format(0x803F51B5.toInt())))
    }
}
