package com.supernova.launcher.ui.theme

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

// A surface's colour can be the wallpaper gradient (ColorSpec.gradient): it
// is a pick of its own, kept through the stored config.
class WallpaperGradientStyleTest {

    @Test
    fun theGradientIsAPickNotTheDefault() {
        assertFalse(ColorSpec(gradient = true).isDefault)
        assertTrue(ColorSpec().isDefault)
    }

    @Test
    fun aGradientSurfaceIsKeptThroughTheStoredConfig() {
        val dock = SurfaceStyle(surface = ColorSpec(gradient = true), alpha = 0.6f)
        val config = StyleConfig.EMPTY.with(SurfaceId.DOCK, dock)

        assertEquals(dock, StyleConfig.decode(config.encode()).effective(SurfaceId.DOCK))
    }
}
