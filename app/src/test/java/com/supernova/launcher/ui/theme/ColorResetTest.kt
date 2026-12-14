package com.supernova.launcher.ui.theme

import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.data.Pref
import com.supernova.launcher.ui.DesktopSearchBarConfig
import com.supernova.launcher.ui.SearchBarConfig
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

// Reset all colors clears every colour, opacity and blur, and only those.
class ColorResetTest {

    private val red = ColorSpec(fixed = "#FF800000")
    private val night = ModeColors(surface = red)

    private fun cleared(config: StyleConfig): StyleConfig {
        val writes = ColorReset.writes(LauncherPrefs(styleConfig = config.encode()))
        return StyleConfig.decode(writes.single { it.spec == Pref.styleConfig }.value as String)
    }

    // A setting of these kinds added later and left out of the reset fails here.
    @Test
    fun everyColourOpacityAndBlurSettingIsReset() {
        val named = Regex("color|tint|accent|palette|opacity|blur")
        val colours = Pref.all.filter { named.containsMatchIn(it.key.name) && it != Pref.folderMatchWindowColor }
        val reset = ColorReset.writes(LauncherPrefs()).map { it.spec }

        assertEquals(emptyList(), colours.filterNot(reset::contains).map { it.key.name })
    }

    @Test
    fun bordersAndCornersStay() {
        val shape = SurfaceStyle(cornerRadii = listOf(8f, 8f, 0f, 0f), borderWidth = 2)
        val picked = shape.copy(alpha = 0.5f, blur = 120, surface = red, borderColor = "#FF00FF00", night = night)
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

    // Only what the reset is for: the bar keeps its shape and its glass.
    @Test
    fun theSearchBarIsOpaqueAgain() {
        val bar = DesktopSearchBarConfig(radius = 12, glass = "CLEAR", glassFrost = 40)
        val thin = SearchBarConfig(desktop = bar.copy(alpha = 0.2f, glassTint = "#40FF0000"))
        val writes = ColorReset.writes(LauncherPrefs(searchBarConfig = thin.encode()))

        val after = writes.single { it.spec == Pref.searchBarConfig }.value as String
        assertEquals(SearchBarConfig(desktop = bar), SearchBarConfig.decode(after))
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
