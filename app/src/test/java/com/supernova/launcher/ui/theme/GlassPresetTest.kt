package com.supernova.launcher.ui.theme

import com.supernova.launcher.data.Pref
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GlassPresetTest {

    @Test
    fun `every preset stays inside what the sheet's controls can hold`() {
        GlassPreset.entries.forEach { preset ->
            assertTrue("${preset.name} opacity", preset.opacity in 1..100)
            assertTrue("${preset.name} blur", preset.blur in 1..Pref.BG_BLUR_MAX)
            assertTrue("${preset.name} colour is RGB only", preset.color in 0..0xFFFFFF)
        }
    }

    @Test
    fun `the colour is stored opaque, as six hex digits`() {
        assertEquals("#0C0E16", GlassPreset.SMOKED.fixed)
        assertEquals("#FFFFFF", GlassPreset.LIGHT.fixed)
    }
}
