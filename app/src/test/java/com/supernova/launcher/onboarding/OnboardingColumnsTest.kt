package com.supernova.launcher.onboarding

import org.junit.Assert.assertEquals
import org.junit.Test

class OnboardingColumnsTest {

    @Test
    fun `the preview is beside the choices where the window is wide enough, else above them`() {
        fun check(window: String, widthDp: Int, heightDp: Int, beside: Boolean) =
            assertEquals(window, beside, OnboardingColumns.twoColumns(widthDp, heightDp))

        check("a phone turned sideways", 800, 360, beside = true)
        check("a tablet in landscape", 1280, 800, beside = true)
        check("a phone held upright", 411, 860, beside = false)
        check("a tablet held upright", 800, 1280, beside = false)
        check("wider than tall, but too narrow for the choices", 500, 300, beside = false)
    }

    // A phone's home stays upright when the phone is turned; a wide screen's
    // turns with it.
    @Test
    fun `the preview has the shape the home screen will have`() {
        fun check(window: String, width: Int, height: Int, wide: Boolean, home: Pair<Int, Int>) =
            assertEquals(window, home, OnboardingColumns.homeSize(width, height, wide))

        check("a phone turned sideways", 2340, 1080, wide = false, home = 1080 to 2340)
        check("a phone held upright", 1080, 2340, wide = false, home = 1080 to 2340)
        check("a wide screen", 2560, 1600, wide = true, home = 2560 to 1600)
    }
}
