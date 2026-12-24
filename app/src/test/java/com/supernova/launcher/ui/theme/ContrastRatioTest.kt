package com.supernova.launcher.ui.theme

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ContrastRatioTest {

    private val white = 0xFFFFFFFF.toInt()
    private val black = 0xFF000000.toInt()

    @Test
    fun aColourIsLightOverHalfTheLuminance() {
        assertTrue(ContrastRatio.isLight(0xFFBCBCBC.toInt()))
        assertFalse(ContrastRatio.isLight(0xFFBBBBBB.toInt()))
        assertTrue(ContrastRatio.isLight(0x00FFFFFF))
    }

    @Test
    fun aMixRoundsEachChannelAndIsOpaque() {
        assertEquals(0xFF808080.toInt(), ContrastRatio.mix(0x00000000, 0x00FFFFFF, 0.5f))
        assertEquals(0xFF808080.toInt(), ContrastRatio.mix(white, black, 0.5f))
        assertEquals(0xFF402010.toInt(), ContrastRatio.mix(black, 0xFFFF8040.toInt(), 0.25f))
    }

    @Test
    fun aMixEndsAtEitherColour() {
        assertEquals(0xFF102030.toInt(), ContrastRatio.mix(0xFF102030.toInt(), white, 0f))
        assertEquals(0xFFA0B0C0.toInt(), ContrastRatio.mix(0xFF102030.toInt(), 0xFFA0B0C0.toInt(), 1f))
    }

    @Test
    fun theStrongerInkTurnsWhereBlackAndWhiteStandEquallyFar() {
        assertEquals(white, ContrastRatio.stronger(0xFF757575.toInt()))
        assertEquals(black, ContrastRatio.stronger(0xFF767676.toInt()))
    }

    // A dark ink short of black gives way to white a little sooner.
    @Test
    fun theDarkInkIsTheOneGiven() {
        assertEquals(white, ContrastRatio.stronger(0xFF767676.toInt(), Styles.DARK_TEXT))
        assertEquals(Styles.DARK_TEXT, ContrastRatio.stronger(0xFF808080.toInt(), Styles.DARK_TEXT))
    }

    @Test
    fun anInkStaysWhileItReads() {
        val reads = 0xFF949494.toInt()
        assertEquals(reads, ContrastRatio.readable(reads, white))
        assertEquals(black, ContrastRatio.readable(0xFF959595.toInt(), white))
        assertEquals(Styles.DARK_TEXT, ContrastRatio.readable(white, white, Styles.DARK_TEXT))
    }
}
