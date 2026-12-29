package com.jwlei.nebula.ui.theme

import com.jwlei.nebula.data.ColorPrefs
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.withColors
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

// Material You (StyleConfig.material) takes over the colours picked before
// it, and leaves what is no colour alone.
class MaterialSurfacesTest {

    private val red = ColorSpec(fixed = "#FFFF0000")
    private val picked = SurfaceStyle(
        surface = red, text = red, accent = red, alpha = 0.7f, blur = 40,
        borderWidth = 2, borderColor = "#FFFF0000", textAlpha = 0.5f
    )

    private fun dress(style: SurfaceStyle, night: Boolean = true, alpha: Float = 1f) =
        MaterialSurfaces.dress(style, SurfaceGroup.PANELS, night, alpha)

    private fun prefs(config: StyleConfig) = LauncherPrefs(colors = ColorPrefs(styleConfig = config.encode()))

    @Test
    fun aStyleTakesMaterialsTonesForItsMode() {
        assertNotEquals(dress(SurfaceStyle()).surface, dress(SurfaceStyle(), night = false).surface)
    }

    @Test
    fun coloursFromBeforeItGiveWayAndTheRestStays() {
        val config = StyleConfig(surfaces = mapOf(SurfaceId.DOCK to picked), material = true)
        val drawn = MaterialSurfaces.drawn(config, prefs(config), night = true).getValue(SurfaceId.DOCK)

        assertEquals(dress(SurfaceStyle()).copy(alpha = 0.7f, blur = 40, borderWidth = 2), drawn)
    }

    @Test
    fun aSeeThroughSurfaceKeepsItsOwnText() {
        assertTrue(dress(SurfaceStyle(), alpha = 0.3f).text.isDefault)
    }

    @Test
    fun everySurfaceOfAKindIsDressedItsOwnStyleOrNot() {
        val config = StyleConfig(surfaces = mapOf(SurfaceId.DOCK to picked, SurfaceId.INDEX to picked), material = true)
        val drawn = MaterialSurfaces.drawn(config, prefs(config), night = true)
        val kinds = SurfaceGroup.entries.flatMap { it.surfaces } + SurfaceId.INDEX

        kinds.forEach { assertTrue(drawn.getValue(it).surface.role != null, "$it") }
    }

    @Test
    fun opacityAndBlurSetWhileItIsOnAreDrawn() {
        val see = SurfaceStyle(alpha = 0.6f, blur = 80)
        val config = StyleConfig(
            surfaces = mapOf(SurfaceId.FOLDER to see), general = mapOf(SurfaceGroup.BARS to see),
            own = setOf(SurfaceId.FOLDER), material = true
        )
        val drawn = MaterialSurfaces.drawn(config, prefs(config), night = true)

        listOf(SurfaceId.FOLDER, SurfaceId.SEARCH_BAR, SurfaceId.DRAWER_SEARCH_BAR).forEach {
            assertEquals(0.6f, drawn.getValue(it).alpha, "$it")
            assertEquals(80, drawn.getValue(it).blur, "$it")
        }
    }

    @Test
    fun searchByIndexReadsItsTextOnTheDrawersOpacity() {
        val config = StyleConfig(
            surfaces = mapOf(SurfaceId.INDEX to SurfaceStyle(surface = red)),
            general = mapOf(SurfaceGroup.PANELS to SurfaceStyle(alpha = 0.2f)), own = setOf(SurfaceId.INDEX),
            material = true
        )

        val drawn = MaterialSurfaces.drawn(config, prefs(config), night = true)

        assertTrue(drawn.getValue(SurfaceId.INDEX).text.isDefault)
    }

    @Test
    fun switchedOffThePickedColoursAreBack() {
        val config = StyleConfig(surfaces = mapOf(SurfaceId.DOCK to picked), material = true)
        val off = config.copy(material = false)

        assertEquals(picked, MaterialSurfaces.drawn(off, prefs(off), night = true).getValue(SurfaceId.DOCK))
    }

    @Test
    fun theHomeScreensTintAndSettingsAreNotTheLaunchersSwitch() {
        val config = StyleConfig(
            surfaces = mapOf(SurfaceId.HOME to picked, SurfaceId.SETTINGS to picked), material = true
        )
        val drawn = MaterialSurfaces.drawn(config, prefs(config), night = true)

        assertEquals(picked, drawn.getValue(SurfaceId.HOME))
        assertEquals(picked, drawn.getValue(SurfaceId.SETTINGS))
    }

    @Test
    fun settingsInMaterialYouDropsItsOwnStyle() {
        val config = StyleConfig(surfaces = mapOf(SurfaceId.SETTINGS to picked))
        val prefs = prefs(config).withColors { copy(settingsColors = SettingsColors.SYSTEM) }

        assertTrue(MaterialSurfaces.drawn(config, prefs, night = true).getValue(SurfaceId.SETTINGS).isEmpty())
    }

    @Test
    fun underMaterialYouTheAccentIsThePalettesWhateverWasPicked() {
        val own = LauncherPrefs(colors = ColorPrefs(accentColor = AccentColor.RED))
        val on = own.withColors { copy(styleConfig = StyleConfig(material = true).encode()) }
        val fromPalette = MaterialSurfaces.Accent(AccentColor.CUSTOM, "", fromPalette = true)

        assertEquals(AccentColor.RED, MaterialSurfaces.accent(own, systemOffered = true).accent)
        // The phone's accent is its palette's accent tone already.
        assertEquals(AccentColor.SYSTEM, MaterialSurfaces.accent(on, systemOffered = true).accent)
        // Before Android 12, and for Wallpaper and One colour, it is read off
        // the palette the surfaces are drawn from, not the accent picked.
        assertEquals(fromPalette, MaterialSurfaces.accent(on, systemOffered = false))
        listOf(PaletteSourceMode.WALLPAPER, PaletteSourceMode.CUSTOM).forEach { source ->
            val seeded = on.withColors { copy(paletteSource = source, paletteSeed = "#336699") }
            assertEquals(fromPalette, MaterialSurfaces.accent(seeded, systemOffered = true))
        }
    }

    @Test
    fun theAccentToneIsTheOneTheSurfacesAreDressedIn() {
        val dressed = { night: Boolean ->
            MaterialSurfaces.dress(SurfaceStyle(), SurfaceGroup.PANELS, night, alpha = 1f).accent
        }
        listOf(true, false).forEach { night ->
            val tone = if (night) MaterialSurfaces.NIGHT_ACCENT else MaterialSurfaces.DAY_ACCENT
            assertEquals(ColorSpec(PaletteRole.PRIMARY, tone), dressed(night))
        }
    }

    @Test
    fun theSwitchAloneIsStoredAndReadBack() {
        val on = StyleConfig.EMPTY.copy(material = true)

        assertTrue(StyleConfig.decode(on.encode()).material)
        assertEquals("", on.copy(material = false).encode())
    }
}
