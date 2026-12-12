package com.supernova.launcher.ui.theme

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

// Material You surfaces (StyleConfig.material) fill in what a general style
// leaves unpicked, and nothing else.
class MaterialSurfacesTest {

    private val red = ColorSpec(fixed = "#FFFF0000")

    private fun fill(style: SurfaceStyle, night: Boolean = true, alpha: Float = 1f) =
        MaterialSurfaces.fill(style, SurfaceGroup.PANELS, night, alpha)

    @Test
    fun anUnpickedStyleTakesMaterialsTonesForItsMode() {
        val night = fill(SurfaceStyle())
        val day = fill(SurfaceStyle(), night = false)

        listOf(night, day).forEach {
            assertTrue(!it.surface.isDefault && !it.text.isDefault && !it.accent.isDefault)
        }
        assertNotEquals(night.surface, day.surface)
    }

    @Test
    fun aPickedBackgroundStaysWithTheTextWorkedOutForIt() {
        val filled = fill(SurfaceStyle(surface = red))

        assertEquals(red, filled.surface)
        assertTrue(filled.text.isDefault)
    }

    @Test
    fun pickedTextAccentAndOpacityStay() {
        val picked = SurfaceStyle(text = red, accent = red, alpha = 0.7f, blur = 40)
        val filled = fill(picked, alpha = 0.7f)

        assertEquals(picked, filled.copy(surface = ColorSpec()))
    }

    @Test
    fun aSeeThroughSurfaceKeepsItsOwnText() {
        assertTrue(fill(SurfaceStyle(), alpha = 0.3f).text.isDefault)
    }

    @Test
    fun theSwitchAloneIsStoredAndReadBack() {
        val on = StyleConfig.EMPTY.copy(material = true)

        assertTrue(StyleConfig.decode(on.encode()).material)
        assertEquals("", on.copy(material = false).encode())
    }
}
