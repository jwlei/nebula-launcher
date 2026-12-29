package com.jwlei.nebula.ui.theme

import com.jwlei.nebula.data.ColorPrefs
import com.jwlei.nebula.data.LauncherPrefs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

// A colour is picked for the mode it is picked in: the other keeps its own.
class ModeColorsTest {

    private val red = ColorSpec(fixed = "#FF800000")
    private val white = ColorSpec(fixed = "#FFFFFFFF")

    private fun SurfaceStyle.pick(night: Boolean, change: (SurfaceStyle) -> SurfaceStyle) =
        editedIn(night, change(inMode(night)))

    private fun drawn(config: StyleConfig, night: Boolean): SurfaceStyle =
        MaterialSurfaces.drawn(
            config, LauncherPrefs(colors = ColorPrefs(styleConfig = config.encode())), night
        ).getValue(SurfaceId.DOCK)

    @Test
    fun aPickInOneModeLeavesTheOtherOnTheTheme() {
        listOf(true, false).forEach { night ->
            val style = SurfaceStyle().pick(night) { it.copy(surface = red) }

            assertEquals(red, style.inMode(night).surface)
            assertTrue(style.inMode(!night).isEmpty())
            assertFalse(style.isEmpty())
        }
    }

    @Test
    fun aColourFromBeforeIsForBothUntilOneIsChanged() {
        val before = SurfaceStyle(surface = white, text = red)
        assertEquals(before, before.inMode(true))
        assertEquals(before, before.inMode(false))

        val changed = before.pick(night = true) { it.copy(surface = red) }
        assertEquals(SurfaceStyle(surface = red, text = red), changed.inMode(true))
        assertEquals(before, changed.inMode(false))
    }

    // What the colour sheets save: a style with one set of colours keeps
    // one, so a colour picked by day is still there at night.
    @Test
    fun aPickOnOneSetOfColoursIsForBothModes() {
        listOf(true, false).forEach { night ->
            val style = SurfaceStyle().pickedIn(night, SurfaceStyle(surface = red, borderColor = "#FF00FF00"))

            assertNull(style.night)
            assertFalse(style.splitByMode)
            assertEquals(red, style.inMode(true).surface)
            assertEquals(red, style.inMode(false).surface)
        }
    }

    // A style with colours of its own by night (a preset's) is edited in the
    // mode showing, the other mode keeping its own.
    @Test
    fun aPickOnAStyleSplitByModeIsForTheModeShowing() {
        val split = SurfaceStyle(surface = white).editedIn(true, SurfaceStyle(surface = red))
        assertTrue(split.splitByMode)

        val picked = split.pickedIn(false, split.inMode(false).copy(text = red))

        assertEquals(SurfaceStyle(surface = white, text = red), picked.inMode(false))
        assertEquals(SurfaceStyle(surface = red), picked.inMode(true))
    }

    @Test
    fun opacityAndBorderWidthAreForBoth() {
        val style = SurfaceStyle().pick(night = true) {
            it.copy(alpha = 0.5f, borderWidth = 2, borderColor = "#FF00FF00")
        }

        assertEquals(SurfaceStyle(alpha = 0.5f, borderWidth = 2), style.inMode(false))
        assertEquals("#FF00FF00", style.inMode(true).borderColor)
    }

    @Test
    fun puttingTheDefaultBackLeavesNothingStored() {
        val picked = SurfaceStyle().pick(night = true) { it.copy(surface = red) }
        val back = picked.pick(night = true) { it.copy(surface = ColorSpec()) }

        assertNull(back.night)
        assertTrue(back.isEmpty())
    }

    @Test
    fun anOverriddenSurfaceIsDrawnInEachModesColours() {
        val style = SurfaceStyle().pick(night = true) { it.copy(surface = red) }
        val config = StyleConfig.EMPTY.withOwn(SurfaceId.DOCK, true).with(SurfaceId.DOCK, style)

        assertEquals(red, drawn(config, night = true).surface)
        assertTrue(drawn(config, night = false).surface.isDefault)
        assertEquals(config, StyleConfig.decode(config.encode()))
    }

    @Test
    fun overMaterialYouTheOtherModeStaysMaterials() {
        val material = StyleConfig(own = setOf(SurfaceId.DOCK), material = true)
        val style = MaterialOverrides.edited(material, SurfaceId.DOCK).pick(night = true) { it.copy(surface = red) }
        val config = MaterialOverrides.withEdited(material, SurfaceId.DOCK, style)

        assertEquals(red, drawn(config, night = true).surface)
        assertEquals(drawn(material, night = false), drawn(config, night = false))
        assertTrue(MaterialOverrides.has(config, SurfaceId.DOCK, night = true))
        assertFalse(MaterialOverrides.has(config, SurfaceId.DOCK, night = false))
    }
}
