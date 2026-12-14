package com.supernova.launcher.ui.theme

import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.data.Pref
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

// Reset all colors clears every colour, and only those.
class ColorResetTest {

    private val red = ColorSpec(fixed = "#FF800000")
    private val night = ModeColors(surface = red)

    private fun cleared(config: StyleConfig): StyleConfig {
        val writes = ColorReset.writes(LauncherPrefs(styleConfig = config.encode()))
        return StyleConfig.decode(writes.single { it.spec == Pref.styleConfig }.value as String)
    }

    // A colour setting added later and left out of the reset fails here.
    @Test
    fun everyColourSettingIsReset() {
        val named = Regex("color|tint|accent|palette")
        val colours = Pref.all.filter { named.containsMatchIn(it.key.name) && it != Pref.folderMatchWindowColor }
        val reset = ColorReset.writes(LauncherPrefs()).map { it.spec }

        assertEquals(emptyList(), colours.filterNot(reset::contains).map { it.key.name })
    }

    @Test
    fun opacityBlurAndBordersStay() {
        val shape = SurfaceStyle(alpha = 0.5f, blur = 120, borderWidth = 2)
        val picked = shape.copy(surface = red, borderColor = "#FF00FF00", night = night)
        val config = StyleConfig(
            surfaces = mapOf(SurfaceId.DOCK to picked), general = mapOf(SurfaceGroup.WINDOWS to picked),
            own = setOf(SurfaceId.DOCK)
        )

        assertEquals(
            config.copy(
                surfaces = mapOf(SurfaceId.DOCK to shape), general = mapOf(SurfaceGroup.WINDOWS to shape)
            ),
            cleared(config)
        )
    }

    @Test
    fun thePaletteAndWhatWasPickedOverItGo() {
        val over = mapOf(SurfaceId.DOCK to SurfaceStyle(surface = red))
        val config = StyleConfig(
            own = setOf(SurfaceId.DOCK), material = true, over = over, folderIconOver = "#FF800000"
        )

        assertEquals(StyleConfig(own = setOf(SurfaceId.DOCK)), cleared(config))
    }

    @Test
    fun aSurfaceFromBeforeTheGeneralStylesKeepsItsOwn() {
        val old = StyleConfig(surfaces = mapOf(SurfaceId.DOCK to SurfaceStyle(surface = red)))

        assertTrue(cleared(old).isOwn(SurfaceId.DOCK))
        assertFalse(cleared(old).isOwn(SurfaceId.DRAWER))
        assertEquals(StyleConfig.EMPTY, cleared(StyleConfig.EMPTY))
    }

    @Test
    fun aHomeScreenTintLeavesNoVeil() {
        val tint = StyleConfig(surfaces = mapOf(SurfaceId.HOME to SurfaceStyle(surface = red, alpha = 0.3f)))

        assertEquals(SurfaceStyle(), cleared(tint).styleFor(SurfaceId.HOME))
    }
}
