package com.jwlei.nebula.ui.theme

import com.jwlei.nebula.data.ColorPrefs
import com.jwlei.nebula.data.LauncherPreferences
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.Pref
import com.jwlei.nebula.data.withColors
import com.jwlei.nebula.data.withSearch
import com.jwlei.nebula.ui.DesktopSearchBarConfig
import com.jwlei.nebula.ui.SearchBarConfig
import com.jwlei.nebula.widget.WidgetShadow
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

// A surface's own shadow (StyleConfig.shadows): absent, every surface draws
// as before (the menu and a home bar with its old switch on keep their lift);
// set, each part is the surface's, a row's reset takes it back, Same look as
// passes it on, and Reset all colors and a preset take only its colour.
class SurfaceShadowTest {

    private val red = "#FFFF0000"
    private val none: (SurfaceId) -> Boolean = { false }
    private val menu: (SurfaceId) -> Boolean = { it == SurfaceId.POPUP }

    @Test
    fun aConfigFromBeforeReadsAndWritesAsItWas() {
        val raw = """{"surfaces":{"DOCK":{"borderWidth":2}},"borders":{"POPUP":{"width":1}}}"""
        val config = StyleConfig.decode(raw)

        assertEquals(emptyMap(), config.shadows)
        assertEquals(StyleConfig.decode(config.encode()), config)
        assertFalse(config.encode().contains("shadows"))
        assertEquals("", StyleConfig.EMPTY.encode())
    }

    @Test
    fun withNothingSetOnlyTheBuiltInShadowsAreCast() {
        val prefs = LauncherPrefs()

        val popup = SurfaceShadows.of(prefs, SurfaceId.POPUP)
        assertEquals(ShadowCast(WidgetShadow(strength = 50), builtIn = true), popup)
        for (id in listOf(SurfaceId.DOCK, SurfaceId.DRAWER_SEARCH_BAR, SurfaceId.DRAWER_DOCK, SurfaceId.SEARCH_BAR)) {
            assertNull(SurfaceShadows.of(prefs, id), "$id")
        }
        // The home bar's old Shadow switch is its default.
        val lifted = prefs.withSearch {
            copy(searchBarConfig = SearchBarConfig(desktop = DesktopSearchBarConfig(shadow = true)).encode())
        }
        val bar = SurfaceShadows.of(lifted, SurfaceId.SEARCH_BAR)
        assertEquals(ShadowCast(WidgetShadow(strength = 25), builtIn = true), bar)
        // Built in, it is drawn as before: nothing painted.
        assertNull(SurfaceShadows.painted(popup, 1f))
    }

    @Test
    fun aPartSetIsTheSurfacesAndTheRestItsDefault() {
        val config = StyleConfig.EMPTY.withShadow(SurfaceId.POPUP, SurfaceShadow(color = red))

        val cast = config.castOf(SurfaceId.POPUP, menu)
        assertEquals(ShadowCast(WidgetShadow(red, 50)), cast)
        // Any part set paints it.
        assertFalse(cast!!.builtIn)

        val dock = StyleConfig.EMPTY.withShadow(SurfaceId.DOCK, SurfaceShadow(on = true, strength = 500))
        val strongest = WidgetShadow(WidgetShadow.DEFAULT_COLOR, WidgetShadow.MAX)
        assertEquals(strongest, dock.castOf(SurfaceId.DOCK, none)?.look)
        // A colour or strength alone doesn't turn on one that has none.
        val colourOnly = StyleConfig.EMPTY.withShadow(SurfaceId.DOCK, SurfaceShadow(color = red))
        assertNull(colourOnly.castOf(SurfaceId.DOCK, none))
    }

    @Test
    fun theSwitchStoresOnlyWhatDiffersFromTheDefault() {
        val plain = StyleConfig.EMPTY

        assertEquals(true, plain.shadowSwitched(SurfaceId.DOCK, true, none).on)
        assertNull(plain.shadowSwitched(SurfaceId.DOCK, false, none).on)
        assertNull(plain.shadowSwitched(SurfaceId.POPUP, true, menu).on)
        val off = plain.withShadow(SurfaceId.POPUP, plain.shadowSwitched(SurfaceId.POPUP, false, menu))
        assertEquals(false, off.shadowOf(SurfaceId.POPUP)?.on)
        assertNull(off.castOf(SurfaceId.POPUP, menu))
        // On again is the built-in one, nothing of its own left.
        val on = off.withShadow(SurfaceId.POPUP, off.shadowSwitched(SurfaceId.POPUP, true, menu))
        assertEquals(StyleConfig.EMPTY, on)
    }

    @Test
    fun aResetTakesOnePartBack() {
        val config = StyleConfig.EMPTY.withShadow(SurfaceId.DOCK, SurfaceShadow(on = true, color = red, strength = 80))
        val reset = config.withShadow(SurfaceId.DOCK, ShadowPart.COLOR.copied(config.shadowOf(SurfaceId.DOCK)!!, null))

        assertEquals(SurfaceShadow(on = true, strength = 80), reset.shadowOf(SurfaceId.DOCK))
        assertEquals(red, ShadowPart.COLOR.of(config.shadowOf(SurfaceId.DOCK)))
        assertNull(ShadowPart.COLOR.of(reset.shadowOf(SurfaceId.DOCK)))
    }

    @Test
    fun aSurfaceDrawnAsAnotherTakesItsShadowButForWhatItSets() {
        val dock = StyleConfig.EMPTY.withShadow(SurfaceId.DOCK, SurfaceShadow(on = true, color = red, strength = 70))
        val drawnAs = dock.withSameAs(SurfaceId.DRAWER_DOCK, SurfaceId.DOCK)

        assertEquals(WidgetShadow(red, 70), drawnAs.castOf(SurfaceId.DRAWER_DOCK, none)?.look)
        val weaker = drawnAs.withShadow(SurfaceId.DRAWER_DOCK, SurfaceShadow(strength = 20))
        assertEquals(WidgetShadow(red, 20), weaker.castOf(SurfaceId.DRAWER_DOCK, none)?.look)
        // Following its own style again, it is its own.
        assertNull(dock.castOf(SurfaceId.DRAWER_DOCK, none))
    }

    @Test
    fun resetAllColorsAndAPresetTakeOnlyTheColour() {
        val config = StyleConfig.EMPTY
            .withShadow(SurfaceId.DOCK, SurfaceShadow(on = true, color = red, strength = 80))
            .withShadow(SurfaceId.SEARCH_BAR, SurfaceShadow(color = red))
        val prefs = LauncherPrefs(colors = ColorPrefs(styleConfig = config.encode()))

        assertEquals(mapOf(SurfaceId.DOCK to SurfaceShadow(on = true, strength = 80)), config.withoutColors().shadows)
        for (preset in ColorPreset.entries) {
            val worn = LauncherPreferences.applied(prefs, ColorPresets.writes(prefs, preset))
            assertEquals(
                mapOf(SurfaceId.DOCK to SurfaceShadow(on = true, strength = 80)),
                StyleConfig.decode(worn.colors.styleConfig).shadows,
                "$preset"
            )
        }
        // A shadow doesn't make the preset worn another.
        val fresh = LauncherPrefs()
        val nebula = LauncherPreferences.applied(fresh, ColorPresets.writes(fresh, ColorPreset.DEFAULT))
        val shaded = StyleConfig.decode(nebula.colors.styleConfig).withShadow(SurfaceId.DOCK, SurfaceShadow(on = true))
        assertEquals(ColorPreset.DEFAULT, ColorPresets.of(nebula.withColors { copy(styleConfig = shaded.encode()) }))
        assertTrue(Pref.styleConfig in ColorPresets.writes(prefs, ColorPreset.DEFAULT).map { it.spec })
    }

    @Test
    fun aThemeBringsItsShadowsAndKeepsThePhonesWhereItHasNone() {
        val phone = StyleConfig.EMPTY
            .withShadow(SurfaceId.DOCK, SurfaceShadow(on = true))
            .withShadow(SurfaceId.POPUP, SurfaceShadow(strength = 10))
        val prefs = LauncherPrefs(colors = ColorPrefs(styleConfig = phone.encode()))
        val style = StyleConfig.EMPTY.withShadow(SurfaceId.POPUP, SurfaceShadow(color = red))
        val theme = ThemeFile(nebulaTheme = 1, name = "Red", style = style)

        val worn = LauncherPreferences.applied(prefs, ThemeFiles.writes(prefs, theme))

        assertEquals(
            mapOf(SurfaceId.DOCK to SurfaceShadow(on = true), SurfaceId.POPUP to SurfaceShadow(color = red)),
            StyleConfig.decode(worn.colors.styleConfig).shadows
        )
    }

    @Test
    fun strongerIsLargerAndDarker() {
        val density = 2f
        val subtle = SurfaceShadows.painted(WidgetShadow(strength = 10), density)
        val usual = SurfaceShadows.painted(WidgetShadow(strength = 50), density)
        val strong = SurfaceShadows.painted(WidgetShadow(strength = WidgetShadow.MAX), density)

        // Half the widget lift's 16dp at 50, as large as the menu's old 8dp lift.
        assertEquals(WidgetShadow.BACK_MAX_DP / 2 * density, usual.blurPx)
        assertEquals(usual.blurPx * 0.35f, usual.dyPx)
        assertEquals(0f, usual.dxPx)
        assertTrue(subtle.blurPx < usual.blurPx && usual.blurPx < strong.blurPx)
        fun alpha(painted: SurfaceShadows.Painted) = painted.color ushr 24
        assertTrue(alpha(subtle) < alpha(usual) && alpha(usual) < alpha(strong))
        // At full strength the colour's own alpha, its colour kept.
        assertEquals(WidgetShadow().argb(), strong.color)
        val tinted = SurfaceShadows.painted(WidgetShadow("#80FF0000", 50), density)
        assertEquals(0xFF0000, tinted.color and 0xFFFFFF)
        assertEquals(0x80 * 3 / 4, alpha(tinted))
    }

    @Test
    fun aShadowFallsTheWayItIsSet() {
        val density = 2f
        val look = WidgetShadow(strength = 50)
        val down = SurfaceShadows.painted(look, density)
        // To a side: as far as it dropped, across.
        val right = SurfaceShadows.painted(look, density, ShadowDirection.RIGHT)
        assertEquals(down.dyPx, right.dxPx)
        assertEquals(0f, right.dyPx)
        val up = SurfaceShadows.painted(look, density, ShadowDirection.UP)
        assertEquals(-down.dyPx, up.dyPx)
        // To a corner: the same distance, shared between the two ways.
        val corner = SurfaceShadows.painted(look, density, ShadowDirection.UP_LEFT)
        assertTrue(corner.dxPx < 0f && corner.dyPx < 0f)
        assertEquals(down.dyPx, kotlin.math.hypot(corner.dxPx, corner.dyPx), 0.001f)
        // All round: under the shape, and reaching only as far as it blurs.
        val around = SurfaceShadows.painted(look, density, ShadowDirection.AROUND)
        assertEquals(0f, around.dxPx)
        assertEquals(0f, around.dyPx)
        // A blur shows well past its radius: the room kept for it is that far.
        assertTrue(around.reachPx > around.blurPx * 1.5f)
        assertEquals(around.reachPx + down.dyPx, down.reachPx, 0.001f)
    }

    @Test
    fun aDirectionIsItsOwnPartAndMakesTheShadowPainted() {
        val builtIn: (SurfaceId) -> Boolean = { it == SurfaceId.POPUP }
        // Unset, or a name this build doesn't know: down.
        assertEquals(ShadowDirection.DOWN, StyleConfig.EMPTY.castOf(SurfaceId.POPUP, builtIn)?.direction)
        assertEquals(ShadowDirection.DOWN, ShadowDirection.of("SIDEWAYS"))
        val set = StyleConfig.EMPTY.withShadow(SurfaceId.POPUP, SurfaceShadow(direction = ShadowDirection.LEFT.name))
        val cast = set.castOf(SurfaceId.POPUP, builtIn)
        assertEquals(ShadowDirection.LEFT, cast?.direction)
        // No longer the lift it had: a lift only falls down.
        assertFalse(cast!!.builtIn)
        // Kept with the style, and reset on its own.
        assertEquals(set, StyleConfig.decode(set.encode()))
        val reset = ShadowPart.DIRECTION.copied(set.shadowOf(SurfaceId.POPUP)!!, null)
        assertTrue(reset.isEmpty())
    }

    @Test
    fun pickingTheWayASurfaceAlreadyHasStoresNothing() {
        val config = StyleConfig()
        val none = SurfaceShadow.NONE
        assertEquals(none, config.directed(SurfaceId.POPUP, none, ShadowDirection.DOWN))
        assertEquals("UP", config.directed(SurfaceId.POPUP, none, ShadowDirection.UP).direction)
        val up = none.copy(direction = "UP")
        assertEquals(null, config.directed(SurfaceId.POPUP, up, ShadowDirection.DOWN).direction)
    }

    // The picker's 3 by 3 grid: each way sits where it points.
    @Test
    fun theCompassListsEachWayWhereItPoints() {
        val compass = ShadowDirection.COMPASS
        assertEquals(ShadowDirection.entries.toSet(), compass.toSet())
        compass.forEachIndexed { index, way ->
            assertEquals(index % 3 - 1, way.x)
            assertEquals(index / 3 - 1, way.y)
        }
        assertEquals(ShadowDirection.AROUND, compass[4])
    }

    // A widget's shadow falls the way a surface's does: down with none set
    // (a look saved before it had one), and as far to a corner as to a side.
    @Test
    fun aWidgetShadowFallsDownUntilAWayIsSet() {
        assertEquals(ShadowDirection.DOWN, WidgetShadow(strength = 40).way)
        assertEquals(ShadowDirection.UP_LEFT, WidgetShadow(strength = 40, direction = "UP_LEFT").way)

        assertEquals(0f, ShadowDirection.DOWN.across(10f))
        assertEquals(10f, ShadowDirection.DOWN.down(10f))
        assertEquals(0f, ShadowDirection.AROUND.down(10f))
        val corner = ShadowDirection.UP_LEFT
        assertEquals(10f, kotlin.math.hypot(corner.across(10f), corner.down(10f)), 0.001f)
        assertTrue(corner.across(10f) < 0f && corner.down(10f) < 0f)
    }
}
