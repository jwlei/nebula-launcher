package com.supernova.launcher.ui.theme

import com.supernova.launcher.data.GlassPrefs
import com.supernova.launcher.data.IconGlass
import com.supernova.launcher.data.LauncherPreferences
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.modes.HomeScreens
import com.supernova.launcher.onboarding.OnboardingChoices
import com.supernova.launcher.onboarding.SystemColour
import com.supernova.launcher.ui.DockBgStyle
import com.supernova.launcher.ui.DockPill
import com.supernova.launcher.ui.backdrop.BackdropStrength
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ColorPresetsTest {

    private fun LauncherPrefs.wearing(preset: ColorPreset) =
        LauncherPreferences.applied(this, ColorPresets.writes(this, preset))

    private fun LauncherPrefs.styles() = StyleConfig.decode(styleConfig)

    // Nebula sets no colours for the search bars, so what it must do is take
    // the last preset's off them: its style, its blur and its glass.
    @Test
    fun nebulaLeavesNothingOfThePresetBeforeItOnTheSearchBars() {
        val fresh = LauncherPrefs().wearing(ColorPreset.DEFAULT)
        for (before in ColorPreset.entries) {
            val prefs = LauncherPrefs().wearing(before).wearing(ColorPreset.DEFAULT)
            assertEquals(fresh.searchBarConfig, prefs.searchBarConfig, "$before")
            for (bar in listOf(SurfaceId.SEARCH_BAR, SurfaceId.DRAWER_SEARCH_BAR)) {
                assertEquals(SurfaceStyle(), prefs.styles().effective(bar), "$before, $bar")
                assertEquals(0, BackdropStrength.of(prefs, bar), "$before, $bar")
            }
        }
    }

    // What keeps its bars from the themed icons' colours (ThemedColors.barStyle).
    @Test
    fun nebulaPickedIsToldFromAPhoneThatNeverPickedAPreset() {
        val picked = LauncherPrefs().wearing(ColorPreset.DEFAULT)

        assertFalse(PlainLook.isPicked(LauncherPrefs().styles()))
        assertTrue(PlainLook.isPicked(picked.styles()))
        // Only the one picked is Nebula on the Presets row: a phone from
        // before the presets wears no preset, and picking Nebula changes it.
        assertNull(ColorPresets.of(LauncherPrefs()))
        assertEquals(ColorPreset.DEFAULT, ColorPresets.of(picked))
        // Another preset takes its place, and Nebula picked again is picked.
        for (other in ColorPreset.entries.filter { it.theme != null }) {
            assertFalse(PlainLook.isPicked(picked.wearing(other).styles()), "$other")
            assertTrue(PlainLook.isPicked(picked.wearing(other).wearing(ColorPreset.DEFAULT).styles()), "$other")
        }
    }

    @Test
    fun resetAllColorsKeepsNebulaPickedAndAPhoneThatNeverPickedAsItWas() {
        val picked = LauncherPrefs().wearing(ColorPreset.DEFAULT)
        val coloured = picked.copy(
            styleConfig = picked.styles()
                .withGeneral(SurfaceGroup.BARS, SurfaceStyle(surface = ColorSpec(fixed = "#FF102030"))).encode()
        )

        val reset = LauncherPreferences.applied(coloured, ColorReset.writes(coloured))
        val never = LauncherPreferences.applied(LauncherPrefs(), ColorReset.writes(LauncherPrefs()))

        assertEquals(picked.styleConfig, reset.styleConfig)
        assertFalse(PlainLook.isPicked(never.styles()))
    }

    // From every preset to every other: nothing of the last one is left.
    @Test
    fun whatIsPickedIsWhatShowsWhateverWasWornBefore() {
        for (before in ColorPreset.entries) for (preset in ColorPreset.entries) {
            val prefs = LauncherPrefs().wearing(before).wearing(preset)
            assertEquals(preset, ColorPresets.of(prefs), "$before to $preset")
            assertTrue(ColorPresets.isUntouched(prefs), "$before to $preset")
            val frost = GlassPrefs.icons(LauncherPrefs().wearing(preset))?.frost
            assertEquals(frost, GlassPrefs.icons(prefs)?.frost, "$before to $preset")
        }
    }

    // An accent picked in Settings over a preset shows on its surfaces too:
    // the preset gives up the accents it brought, and keeps the rest.
    @Test
    fun anAccentPickedOverAPresetTakesThePresetsAccentsOff() {
        for (preset in ColorPreset.entries) {
            val worn = LauncherPrefs().wearing(preset)
            val picked = LauncherPreferences.applied(worn, ColorPresets.accentPicked(worn))
            val styles = picked.styles()
            val accents = styles.general.values
                .filterNot { it.accent.isDefault && it.night?.accent?.isDefault != false }
            assertEquals(emptyList(), accents, "$preset")
            // Settings' switches and sliders too, where a preset colours them.
            val settings = styles.styleFor(SurfaceId.SETTINGS)
            assertTrue(settings.accent.isDefault && settings.night?.accent?.isDefault != false, "$preset")
            assertEquals(ColorPresets.recolored(worn.styles()), styles, "$preset")
            // The preset stays the one worn (none for Nebula's own).
            assertEquals(ActingPreset.of(worn.styles()), ActingPreset.of(styles), "$preset")
            // A second pick has nothing left to take.
            assertTrue(ColorPresets.accentPicked(picked).isEmpty(), "$preset")
        }
        assertTrue(ColorPresets.accentPicked(LauncherPrefs()).isEmpty())
    }

    // Nebula after a preset with a rounded dock takes the dock off, changed
    // since or not.
    @Test
    fun nebulaTakesAPresetsDockOffEvenOnceItWasChanged() {
        val rounded = ColorPreset.entries.filter { LauncherPrefs().wearing(it).dockBgStyle == DockBgStyle.ROUNDED }
        for (preset in rounded) {
            val worn = LauncherPrefs().wearing(preset)
            val changed = worn.copy(
                styleConfig = worn.styles().withOwn(SurfaceId.POPUP, true)
                    .with(SurfaceId.POPUP, SurfaceStyle(surface = ColorSpec(fixed = "#FF112233"))).encode()
            )
            assertEquals(LauncherPrefs().dockBgStyle, changed.wearing(ColorPreset.DEFAULT).dockBgStyle, "$preset")
        }
    }

    // Nebula is the launcher as installed with its file's look over it
    // (PlainLook): the kinds' general styles and nothing else in the
    // styles, and the same whatever was worn before it.
    @Test
    fun nebulaIsItsFileOverTheLauncherAsInstalled() {
        assertNull(ColorPresets.of(LauncherPrefs()))
        val picked = LauncherPrefs().wearing(ColorPreset.DEFAULT)
        val back = LauncherPrefs().wearing(ColorPreset.CLEAR_GLASS).wearing(ColorPreset.DEFAULT)

        assertEquals(picked, back)
        assertEquals(PlainLook.theme.style.general, back.styles().general)
        // But for its name, kept so its bars stay its own (PlainLook.isPicked),
        // and no surface with a style of its own.
        assertEquals(
            StyleConfig.EMPTY.copy(own = emptySet()),
            back.styles().copy(preset = null, general = emptyMap(), spacing = emptyMap())
        )
    }

    // A folder's corners are its shape: set over Nebula, they leave Folders
    // on the Windows style, and Reset all colors keeps them.
    @Test
    fun aFolderCornerOverNebulaLeavesFoldersOnTheirKindsStyle() {
        val picked = LauncherPrefs().wearing(ColorPreset.DEFAULT)
        val config = picked.styles()
        val corners = List(4) { 9f }
        val cornered = config.with(SurfaceId.FOLDER, config.styleFor(SurfaceId.FOLDER).copy(cornerRadii = corners))
        assertFalse(cornered.isOwn(SurfaceId.FOLDER))

        val prefs = picked.copy(styleConfig = cornered.encode())
        val reset = LauncherPreferences.applied(prefs, ColorReset.writes(prefs)).styles()
        assertFalse(reset.isOwn(SurfaceId.FOLDER))
        assertEquals(corners, reset.styleFor(SurfaceId.FOLDER).cornerRadii)
    }

    // A colour set by hand outside the styles (a label's, a badge's) is lost
    // by the next preset too, so the look is no longer the preset's alone.
    @Test
    fun aLabelOrBadgeColourSetByHandIsNoLongerThePresetToTheLetter() {
        for (preset in ColorPreset.entries) {
            val worn = LauncherPrefs().wearing(preset)
            assertTrue(ColorPresets.isUntouched(worn), "$preset")
            assertFalse(ColorPresets.isUntouched(worn.copy(labelColor = "#FFFF0000")), "$preset")
            assertFalse(ColorPresets.isUntouched(worn.copy(badgeColor = "#FF00FF00")), "$preset")
        }
    }

    // So is the A-Z list's marked letter or its search button: the next
    // preset clears them, so the automatic backup must be written first.
    @Test
    fun aListColourSetByHandIsNoLongerThePresetToTheLetter() {
        val worn = LauncherPrefs().wearing(ColorPreset.entries.first())
        val marked = HomeScreens.withList(worn) { copy(letters = letters.copy(markColor = "#FFFF0000")) }
        val button = HomeScreens.withList(worn) { copy(search = search.copy(iconColor = "#FF00FF00")) }

        assertTrue(ColorPresets.isUntouched(worn))
        assertFalse(ColorPresets.isUntouched(marked))
        assertFalse(ColorPresets.isUntouched(button))
    }

    // Nebula (decision of 18 December): the Material presets take their
    // colours from the wallpaper, and are still told apart once worn.
    @Test
    fun theMaterialPresetsTakeTheWallpapersColours() {
        for (preset in listOf(ColorPreset.MATERIAL_SOLID, ColorPreset.MATERIAL_HAZE)) {
            val worn = LauncherPrefs().wearing(preset)
            assertEquals(PaletteSourceMode.WALLPAPER, worn.paletteSource, "$preset")
            assertTrue(MaterialSurfaces.on(worn), "$preset")
            assertEquals(preset, ColorPresets.of(worn), "$preset")
        }
    }

    @Test
    fun aChangedPresetIsTheUsersOwn() {
        val haze = LauncherPrefs().wearing(ColorPreset.MATERIAL_HAZE)
        val styles = haze.styles()
        val edited = styles.generalFor(SurfaceGroup.PANELS).copy(alpha = 0.2f)
        val changed = haze.copy(styleConfig = styles.withGeneral(SurfaceGroup.PANELS, edited).encode())

        assertNull(ColorPresets.of(changed))
        assertFalse(ColorPresets.isUntouched(changed))
    }

    // Any colour can be changed over any preset, Material You's too: the
    // look is then the user's own.
    @Test
    fun aColourPickedOverAnyPresetMakesItCustom() {
        val red = ColorSpec(fixed = "#FF800000")
        for (preset in ColorPreset.entries) {
            val worn = LauncherPrefs().wearing(preset)
            val config = worn.styles()
            val bars = MaterialOverrides.editedGeneral(config, SurfaceGroup.BARS)
            val picked = MaterialOverrides.withEditedGeneral(config, SurfaceGroup.BARS, bars.copy(surface = red))
            assertNull(ColorPresets.of(picked), "$preset")
            val drawn = MaterialSurfaces.drawn(picked, worn.copy(styleConfig = picked.encode()), night = false)
            assertEquals(red, drawn.getValue(SurfaceId.SEARCH_BAR).surface, "$preset")
        }
    }

    @Test
    fun aPresetShowsOnSurfacesThatHadTheirOwnStyle() {
        val red = SurfaceStyle(surface = ColorSpec(fixed = "#FF800000"))
        val own = StyleConfig(surfaces = mapOf(SurfaceId.DOCK to red), own = setOf(SurfaceId.DOCK))
        val prefs = LauncherPrefs(styleConfig = own.encode()).wearing(ColorPreset.BLACK_GRAPHITE)

        val panels = prefs.styles().generalFor(SurfaceGroup.PANELS).surface
        assertEquals(panels, prefs.styles().effective(SurfaceId.DOCK).surface)
        assertNotEquals(red.surface, panels)
        assertEquals(ColorPresets.onPlain(ColorPreset.BLACK_GRAPHITE).dockBgStyle, prefs.dockBgStyle)
    }

    // A preset's file may hold corners (the dock's, the drawer's search
    // bar's), which are its look and come with a pick. Reset all colors
    // promises to leave corners alone, so one changed since stays.
    @Test
    fun aPresetsCornersComeWithAPickAndStayThroughResetAllColors() {
        val shaped = ColorPreset.entries.filter { (it.theme ?: PlainLook.theme).corners != null }
        assertTrue(shaped.isNotEmpty())
        for (preset in shaped) {
            val corners = requireNotNull((preset.theme ?: PlainLook.theme).corners)
            val worn = LauncherPrefs().wearing(preset)
            assertEquals(corners.dock, DockPill.cornerDp(worn), "$preset")

            val mine = if (corners.dock == 7) 8 else 7
            val changed = LauncherPreferences.applied(worn, DockPill.cornerWrites(worn, mine))
            val reset = LauncherPreferences.applied(changed, ColorReset.writes(changed))
            assertEquals(mine, DockPill.cornerDp(reset), "$preset")
            assertEquals(preset, ColorPresets.of(reset), "$preset")
        }
    }

    // A folder's corners are its shape, not a look: changed over any preset,
    // the preset is still the one worn, and they stay through Reset all
    // colors and the next preset.
    @Test
    fun aFolderCornerStaysThroughResetAllColorsAndAnotherPreset() {
        val corners = List(4) { 9f }
        for (preset in ColorPreset.entries) {
            val worn = LauncherPrefs().wearing(preset)
            val config = worn.styles()
            val cornered = worn.copy(
                styleConfig = config.with(
                    SurfaceId.FOLDER, config.styleFor(SurfaceId.FOLDER).copy(cornerRadii = corners)
                ).encode()
            )
            assertEquals(preset, ColorPresets.of(cornered), "$preset")

            val reset = LauncherPreferences.applied(cornered, ColorReset.writes(cornered))
            assertEquals(corners, reset.styles().styleFor(SurfaceId.FOLDER).cornerRadii, "$preset")
            assertEquals(preset, ColorPresets.of(reset), "$preset")
            for (next in ColorPreset.entries) {
                val after = cornered.wearing(next).styles()
                assertEquals(corners, after.styleFor(SurfaceId.FOLDER).cornerRadii, "$preset to $next")
            }
        }
    }

    @Test
    fun blurredMaterialIsAThirdBlurredAndHalfClear() {
        val prefs = LauncherPrefs(folderGlass = IconGlass.CLEAR).wearing(ColorPreset.MATERIAL_HAZE)
        for (id in SurfaceGroup.entries.flatMap { it.surfaces } - SurfaceId.INDEX_TILE) {
            assertEquals(96, BackdropStrength.of(prefs, id), "$id")
            assertTrue(requireNotNull(prefs.styles().effective(id).alpha) in 0.4f..0.6f, "$id")
        }
        assertNull(GlassPrefs.folder(prefs))
    }

    // Clear blur has no colour of its own: neutral panes, frosted, over a
    // wallpaper left sharp.
    @Test
    fun clearBlurFrostsItsPanesAndLeavesTheWallpaperSharp() {
        val clear = LauncherPrefs().wearing(ColorPreset.SOFT_BLUR)
        assertEquals(0, BackdropStrength.of(clear, SurfaceId.HOME))
        assertEquals(PaletteSourceMode.SYSTEM, clear.paletteSource)
        for (id in listOf(SurfaceId.DOCK, SurfaceId.SEARCH_BAR, SurfaceId.POPUP, SurfaceId.DRAWER)) {
            assertNull(clear.styles().effective(id).surface.role, "$id")
            assertEquals(160, BackdropStrength.of(clear, id), "$id")
        }
        // A preset is the whole look: a blur set by hand goes with the rest.
        assertEquals(0, LauncherPrefs(homeBgBlur = 50).wearing(ColorPreset.SOFT_BLUR).homeBgBlur)
        // Nor does a surface overridden meanwhile leave it behind.
        val over = LauncherPrefs(homeBgBlur = 50, styleConfig = clear.styles().withOwn(SurfaceId.DOCK, true).encode())
        assertEquals(0, over.wearing(ColorPreset.BLACK_GRAPHITE).homeBgBlur)
    }

    // Nebula: a preset is written over a reset, so nothing set by hand
    // stands out of it: a surface's own blur and opacity, a label colour,
    // a surface with a style of its own.
    @Test
    fun aPresetLeavesNothingSetByHandStanding() {
        val styles = LauncherPrefs().styles().withOwn(SurfaceId.DRAWER_DOCK, true).withOwn(SurfaceId.POPUP, true)
        val mine = LauncherPrefs(
            styleConfig = styles.encode(), popupBgBlur = 40, dockBgOpacity = 0.12f, labelColor = "#FFFF0000",
            showLabels = false
        )
        val worn = mine.wearing(ColorPreset.BLACK_GRAPHITE)
        val plain = LauncherPrefs()
        assertEquals(plain.popupBgBlur, worn.popupBgBlur)
        assertEquals(plain.dockBgOpacity, worn.dockBgOpacity)
        assertEquals(plain.labelColor, worn.labelColor)
        assertEquals(false, worn.styles().isOwn(SurfaceId.DRAWER_DOCK))
        assertEquals(false, worn.styles().isOwn(SurfaceId.POPUP))
        // What is no colour stays.
        assertEquals(false, worn.showLabels)
    }

    // What is read from Clear blur reads over any wallpaper: dark text on its
    // light pane over a black one by day, white on its dark pane over a
    // white one by night, 4.5:1 at the least.
    @Test
    fun clearBlursWindowsReadOverAnyWallpaper() {
        val styles = LauncherPrefs().wearing(ColorPreset.SOFT_BLUR).styles()
        for (id in listOf(SurfaceId.DRAWER, SurfaceId.POPUP, SurfaceId.SEARCH_BAR)) for (night in listOf(false, true)) {
            val style = styles.effective(id).inMode(night)
            val alpha = requireNotNull(style.alpha)
            val plate = luminance(rgb(style.surface)) { over(it, alpha, if (night) 255 else 0) }
            val text = luminance(rgb(style.text)) { it }
            assertTrue(ratio(text, plate) >= 4.5, "$id night=$night: ${ratio(text, plate)}")
        }
    }

    private fun rgb(color: ColorSpec): Int = requireNotNull(HexColor.parse(requireNotNull(color.fixed))) and 0xFFFFFF

    // The first run's colour step comes after its preset.
    @Test
    fun aColourPickedOverAPresetKeepsIt() {
        for (preset in ColorPreset.entries - ColorPreset.DEFAULT) {
            val worn = LauncherPrefs().wearing(preset)
            val green = 0xFF2EAD5B.toInt()
            val writes = OnboardingChoices.accentWrites(worn, AccentColor.GREEN, green)
            val picked = LauncherPreferences.applied(worn, writes)
            assertEquals(preset, ColorPresets.of(picked), "$preset")
            assertTrue(picked.styles().generalFor(SurfaceGroup.WINDOWS).accent.isDefault, "$preset")

            val system = LauncherPreferences.applied(worn, SystemColour.writes(worn))
            assertEquals(preset, ColorPresets.of(system), "$preset")
            assertTrue(SystemColour.isChosen(system, offered = true), "$preset")
        }
    }

    // 4.5:1, over a white wallpaper and over a black one, wherever a page
    // of names or a menu is read.
    @Test
    fun theDrawerAndMenusReadOnAnyWallpaper() {
        val surfaces = listOf(SurfaceId.DRAWER, SurfaceId.POPUP)
        for (preset in ColorPreset.entries) for (id in surfaces) for (night in listOf(false, true)) {
            val style = LauncherPrefs().wearing(preset).styles().effective(id).inMode(night)
            // The palette's tones are Material's, apart by design.
            val plate = style.surface.fixed?.let(HexColor::parse) ?: continue
            val ink = luminance(requireNotNull(style.text.fixed?.let(HexColor::parse))) { it }
            val worst = listOf(0, 255).minOf { wallpaper ->
                ratio(ink, luminance(plate) { over(it, style.alpha ?: 1f, wallpaper) })
            }
            assertTrue(worst >= 4.5, "$preset $id night=$night: $worst")
        }
    }

    private fun over(channel: Int, alpha: Float, under: Int) = (channel * alpha + under * (1 - alpha)).toInt()

    private fun luminance(color: Int, shown: (Int) -> Int): Double {
        fun linear(shift: Int): Double {
            val c = shown(color ushr shift and 0xFF) / 255.0
            return if (c <= 0.04045) c / 12.92 else Math.pow((c + 0.055) / 1.055, 2.4)
        }
        return 0.2126 * linear(16) + 0.7152 * linear(8) + 0.0722 * linear(0)
    }

    private fun ratio(a: Double, b: Double) = (maxOf(a, b) + 0.05) / (minOf(a, b) + 0.05)
}
