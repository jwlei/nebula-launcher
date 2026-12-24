package com.supernova.launcher.widget

import com.supernova.launcher.ui.theme.GradientPick
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

// A widget look's background as a wallpaper gradient, and as none again.
class BlurPanelConfigTest {

    private val pick = GradientPick(2, light = 70, flip = true, angle = 90)
    private val look = BlurPanelConfig(color = "#80112233", blur = 30)

    @Test
    fun aGradientIsPutOnWholeAndChangesNothingElse() {
        val next = look.withGradient(pick)
        assertEquals(pick, next.gradientPick())
        assertEquals(
            look.copy(
                gradient = true, gradientIndex = 2, gradientLight = 70, gradientFlip = true, gradientAngle = 90
            ),
            next
        )
    }

    // Only the switch goes: what was picked stays stored.
    @Test
    fun noneTurnsItOffAndKeepsWhatWasPicked() {
        val worn = look.withGradient(pick)
        val off = worn.withGradient(null)
        assertNull(off.gradientPick())
        assertEquals(worn.copy(gradient = false), off)
    }
}
