package com.supernova.launcher.ui.backdrop

import com.supernova.launcher.data.Pref
import kotlin.test.Test
import kotlin.test.assertEquals

class BehindMenuTest {

    @Test
    fun theWindowsRadiusIsReadBackAsTheStrengthItWasSetFrom() {
        val density = 3f
        val widest = (Pref.BG_BLUR_MAX_DP * density).toInt()

        assertEquals(0, BehindMenu.strength(0, density))
        assertEquals(Pref.BG_BLUR_MAX / 2, BehindMenu.strength(widest / 2, density))
        assertEquals(Pref.BG_BLUR_MAX, BehindMenu.strength(widest, density))
        assertEquals(Pref.BG_BLUR_MAX, BehindMenu.strength(widest * 2, density))
    }
}
