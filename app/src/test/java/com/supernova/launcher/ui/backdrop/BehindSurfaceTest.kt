package com.supernova.launcher.ui.backdrop

import com.supernova.launcher.data.Pref
import com.supernova.launcher.ui.theme.StyleConfig
import kotlin.test.Test
import kotlin.test.assertEquals

class BehindSurfaceTest {

    @Test
    fun theWindowsRadiusIsReadBackAsTheStrengthItWasSetFrom() {
        val density = 3f
        val widest = (Pref.BG_BLUR_MAX_DP * density).toInt()

        assertEquals(0, BehindSurface.strength(0, density))
        assertEquals(Pref.BG_BLUR_MAX / 2, BehindSurface.strength(widest / 2, density))
        assertEquals(Pref.BG_BLUR_MAX, BehindSurface.strength(widest, density))
        assertEquals(Pref.BG_BLUR_MAX, BehindSurface.strength(widest * 2, density))
    }

    // Blur what's behind is always on now; a config that had it off for a
    // surface still reads, the rest of it as it was.
    @Test
    fun aConfigThatHadItOffStillReads() {
        val config = StyleConfig.decode("""{"wallpaperBlurOnly":["FOLDER","POPUP"],"material":true}""")
        assertEquals(true, config.material)
    }
}
