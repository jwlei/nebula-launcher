package com.supernova.launcher.ui.settings

import com.supernova.launcher.ui.theme.ColorSpec
import com.supernova.launcher.ui.theme.PaletteRole
import com.supernova.launcher.ui.theme.ResolvedSurface
import com.supernova.launcher.ui.theme.SurfaceStyle
import kotlin.test.Test
import kotlin.test.assertEquals

class StyleCopyTest {

    private val drawn = ResolvedSurface(0x80112233.toInt(), 0xFFEEEEEE.toInt(), 0xFF00FF00.toInt(), null)

    @Test
    fun aColourLeftToTheDefaultIsCopiedAsDrawn() {
        val copied = StyleCopy.colors(SurfaceStyle(), drawn)
        assertEquals("#112233", copied.surface.fixed)
        assertEquals("#EEEEEE", copied.text.fixed)
        assertEquals("#00FF00", copied.accent.fixed)
    }

    @Test
    fun aPaletteToneStaysOne() {
        val tone = ColorSpec(PaletteRole.PRIMARY, 40)
        assertEquals(tone, StyleCopy.colors(SurfaceStyle(surface = tone), drawn).surface)
    }

    @Test
    fun theBorderStaysTheSurfacesOwn() {
        val mine = SurfaceStyle(borderWidth = 2, borderType = "FADE")
        val copied = StyleCopy.Look(StyleCopy.colors(SurfaceStyle(borderWidth = 1), drawn), 50, 0).onto(mine)
        assertEquals(2, copied.borderWidth)
        assertEquals("FADE", copied.borderType)
        assertEquals("#112233", copied.surface.fixed)
    }
}
