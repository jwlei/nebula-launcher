package com.supernova.launcher.ui.settings

import kotlin.test.Test
import kotlin.test.assertEquals

class ColorSheetPercentTest {

    @Test
    fun anAlphaJustUnderFullReadsAsFull() {
        assertEquals(100, ColorSheet.percent(0xFEFF0000.toInt()))
        assertEquals(50, ColorSheet.percent(0x80FF0000.toInt()))
        assertEquals(0, ColorSheet.percent(0x01FF0000))
    }

    @Test
    fun everyPercentComesBackAsItself() {
        for (percent in 0..100) {
            assertEquals(percent, ColorSheet.percent(ColorSheet.alpha(percent) shl 24))
        }
    }
}
