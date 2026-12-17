package com.supernova.launcher.ui.theme

import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals

class RampMendTest {

    private fun ramp(vararg rgb: Int) = IntArray(rgb.size) { rgb[it] or (0xFF shl 24) }

    // OxygenOS 17 under a red wallpaper: neutral2 from 1000 to 0.
    private val phone = ramp(
        0x000000, 0x171B27, 0x561D28, 0x72323E, 0x8E4954, 0xAC616C, 0xC97A85,
        0xE8949F, 0xFFB2BC, 0xFFD9DD, 0xFFECED, 0xFFFBFF, 0xFFFFFF
    )

    @Test
    fun theStepLeftNavyTakesItsNeighboursRed() {
        val mended = RampMend.mended(phone)

        assertEquals(0xFF2B0E14.toInt(), mended[1])
        assertContentEquals(phone.drop(2), mended.drop(2))
    }

    @Test
    fun aRampInOneHueIsLeftAlone() {
        val neutral = ramp(
            0x000000, 0x350E16, 0x4F222A, 0x6A3840, 0x854F57, 0xA1676F, 0xBE8088,
            0xDB9AA2, 0xFAB4BD, 0xFFD9DD, 0xFFECED, 0xFFFBFF, 0xFFFFFF
        )

        assertContentEquals(neutral, RampMend.mended(neutral))
        listOf(0xFF3366CC, 0xFFB3261E, 0xFF2E7D32, 0xFFFFC107).forEach {
            val seeded = PaletteFactory.fromSeed(it.toInt()).primary
            assertContentEquals(seeded, RampMend.mended(seeded))
        }
    }

    @Test
    fun navyInAGreyRampGoesGrey() {
        val grey = ramp(0x000000, 0x171B27, 0x303030, 0x474747)

        assertEquals(0xFF181818.toInt(), RampMend.mended(grey)[1])
    }

    @Test
    fun theFaintTintsOfAGreyRampAreNoStrays() {
        val nearGrey = ramp(0x000000, 0x1B1B1F, 0x31302F, 0x474649, 0x5E5E62)

        assertContentEquals(nearGrey, RampMend.mended(nearGrey))
    }
}
