package com.jwlei.nebula.ui.theme

import com.jwlei.nebula.data.ColorPrefs
import com.jwlei.nebula.data.IconPrefs
import com.jwlei.nebula.data.LabelPrefs
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.MenuPrefs
import com.jwlei.nebula.data.Pref
import com.jwlei.nebula.data.SearchPrefs
import com.jwlei.nebula.data.ThemedIconLook
import com.jwlei.nebula.data.withColors
import com.jwlei.nebula.data.withDrawer
import com.jwlei.nebula.data.withLabels
import com.jwlei.nebula.data.withMenu
import com.jwlei.nebula.modes.HomeScreens
import com.jwlei.nebula.ui.LabelConfig
import com.jwlei.nebula.ui.LabelOverride
import com.jwlei.nebula.ui.DesktopSearchBarConfig
import com.jwlei.nebula.ui.FolderBehindEffect
import com.jwlei.nebula.ui.FolderOver
import com.jwlei.nebula.ui.SearchBarConfig
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

// Reset all colors clears every colour, opacity and blur, and every override.
class ColorResetTest {

    private val red = ColorSpec(fixed = "#FF800000")
    private val night = ModeColors(surface = red)

    private fun cleared(config: StyleConfig): StyleConfig {
        val writes = ColorReset.writes(LauncherPrefs(colors = ColorPrefs(styleConfig = config.encode())))
        return StyleConfig.decode(writes.single { it.spec == Pref.styleConfig }.value as String)
    }

    // A setting of these kinds added later and left out of the reset fails here.
    @Test
    fun everyColourOpacityAndBlurSettingIsReset() {
        val named = Regex("color|tint|accent|palette|opacity|blur")
        // One holds a colour and doesn't say so in its name.
        val colours = Pref.all.filter { named.containsMatchIn(it.key.name) && it != Pref.folderMatchWindowColor } +
            Pref.themedIconLook
        val reset = ColorReset.writes(LauncherPrefs()).map { it.spec }

        assertEquals(emptyList(), colours.filterNot(reset::contains).map { it.key.name })
    }

    @Test
    fun overridesGoWithTheirBordersAndGeneralBordersAndCornersStay() {
        val corners = SurfaceStyle(cornerRadii = listOf(8f, 8f, 0f, 0f))
        val shape = corners.copy(borderWidth = 2)
        val picked = shape.copy(alpha = 0.5f, blur = 120, surface = red, borderColor = "#FF00FF00", night = night)
        val config = StyleConfig(
            surfaces = mapOf(SurfaceId.FOLDER to picked, SurfaceId.DOCK to SurfaceStyle(surface = red)),
            general = mapOf(SurfaceGroup.WINDOWS to picked),
            own = setOf(SurfaceId.FOLDER, SurfaceId.DOCK)
        )

        assertEquals(
            config.copy(
                surfaces = mapOf(SurfaceId.FOLDER to corners), general = mapOf(SurfaceGroup.WINDOWS to shape),
                own = emptySet()
            ),
            cleared(config)
        )
        // Its corners alone don't make the folder one with its own style.
        assertFalse(cleared(config).isOwn(SurfaceId.FOLDER))
    }

    // Only what the reset is for: the bar keeps its shape and its glass.
    @Test
    fun theSearchBarIsOpaqueAgain() {
        val bar = DesktopSearchBarConfig(radius = 12, glass = "CLEAR", glassFrost = 40)
        val thin = SearchBarConfig(desktop = bar.copy(alpha = 0.2f, glassTint = "#40FF0000"))
        val writes = ColorReset.writes(LauncherPrefs(search = SearchPrefs(searchBarConfig = thin.encode())))

        val after = writes.single { it.spec == Pref.searchBarConfig }.value as String
        assertEquals(SearchBarConfig(desktop = bar), SearchBarConfig.decode(after))
    }

    @Test
    fun thePaletteAndWhatWasPickedOverItGo() {
        val over = mapOf(SurfaceId.DOCK to SurfaceStyle(surface = red))
        val config = StyleConfig(
            own = setOf(SurfaceId.DOCK), material = true, over = over, folderIconOver = "#FF800000"
        )

        assertEquals(StyleConfig.EMPTY, cleared(config))
    }

    @Test
    fun aSurfaceFromBeforeTheGeneralStylesFollowsThemToo() {
        val old = StyleConfig(surfaces = mapOf(SurfaceId.DOCK to SurfaceStyle(surface = red)))

        assertTrue(old.isOwn(SurfaceId.DOCK))
        assertFalse(cleared(old).isOwn(SurfaceId.DOCK))
        assertEquals(StyleConfig.EMPTY, cleared(StyleConfig.EMPTY))
    }

    @Test
    fun theListsNamesAndLettersTakeTheLabelsColour() {
        val colored = HomeScreens.withList(LauncherPrefs()) {
            copy(
                columns = 5, appRows = appRows.copy(color = "#FF800000", gap = 20),
                letters = letters.copy(color = "#FF800000")
            )
        }
        val after = ColorReset.writes(colored).single { it.spec == Pref.homeScreens }.value as String

        val plain = HomeScreens.withList(LauncherPrefs()) { copy(columns = 5, appRows = appRows.copy(gap = 20)) }
        assertEquals(plain.home.homeScreens, after)
    }

    // Only their colours: with or without a plate is no colour.
    @Test
    fun theThemedIconsTakeTheThemesColoursAndKeepTheirPlate() {
        val picked = ThemedIconLook(ThemedIconLook.Source.OWN, seed = "#800000", plate = false)
        val writes = ColorReset.writes(LauncherPrefs(icons = IconPrefs(themedIconLook = picked.encode())))

        val after = writes.single { it.spec == Pref.themedIconLook }.value as String
        assertEquals(ThemedIconLook(plate = false), ThemedIconLook.decode(after))
    }

    @Test
    fun aHomeScreenTintLeavesNoVeil() {
        val tint = StyleConfig(surfaces = mapOf(SurfaceId.HOME to SurfaceStyle(surface = red, alpha = 0.3f)))

        assertEquals(SurfaceStyle(), cleared(tint).styleFor(SurfaceId.HOME))
    }

    // It is kept in DrawerExtras, with what is no colour (FolderBehindEffect).
    @Test
    fun theDrawersOwnBlurBehindAFolderGoesToo() {
        val applied = com.jwlei.nebula.data.LauncherPreferences::applied
        val worn = applied(LauncherPrefs(), PresetPick.writes(LauncherPrefs(), ColorPreset.BLACK_GRAPHITE))
        for (start in listOf(LauncherPrefs(), worn)) {
            val blurred = FolderBehindEffect.BLUR.set(start, FolderOver.DRAWER, 60)
            val reset = applied(blurred, ColorReset.writes(blurred))
            assertEquals(0, FolderBehindEffect.BLUR.shown(reset, FolderOver.DRAWER))
            val picked = applied(blurred, PresetPick.writes(blurred, ColorPreset.BLACK_GRAPHITE))
            assertEquals(0, FolderBehindEffect.BLUR.shown(picked, FolderOver.DRAWER))
        }
    }

    // Nebula: the reset goes back to the preset picked last, what was
    // changed of it since undone; with none, to Nebula's own. Nothing that
    // is no colour moves: labels stay shown or hidden.
    @Test
    fun theResetGoesBackToThePresetPickedAndLeavesTheLabelsAsTheyAre() {
        val applied = com.jwlei.nebula.data.LauncherPreferences::applied
        val worn = applied(LauncherPrefs(), ColorPresets.writes(LauncherPrefs(), ColorPreset.BLACK_GRAPHITE))
        val changed = worn
            .withMenu { copy(popupBgBlur = 40) }
            .withLabels { copy(labelColor = "#FFFF0000", showLabels = false) }
            .withDrawer { copy(drawerLabels = false) }
            .withColors {
                copy(styleConfig = StyleConfig.decode(worn.colors.styleConfig).withOwn(SurfaceId.POPUP, true).encode())
            }
        val reset = applied(changed, ColorReset.writes(changed))

        assertEquals(ColorPreset.BLACK_GRAPHITE, ColorPresets.of(reset))
        assertEquals(worn.colors.styleConfig, reset.colors.styleConfig)
        assertEquals(worn.menu.popupBgBlur, reset.menu.popupBgBlur)
        assertEquals(LauncherPrefs().labels.labelColor, reset.labels.labelColor)
        assertEquals(false, reset.labels.showLabels)
        assertEquals(false, reset.drawer.drawerLabels)

        val plain = LauncherPrefs(menu = MenuPrefs(popupBgBlur = 40), labels = LabelPrefs(showLabels = false))
        val bare = applied(plain, ColorReset.writes(plain))
        assertEquals(LauncherPrefs().menu.popupBgBlur, bare.menu.popupBgBlur)
        assertEquals(false, bare.labels.showLabels)
    }

    // The drawer's own label shadow follows the home screen's again; its size stays.
    @Test
    fun aPlacesOwnLabelShadowGoesToo() {
        val own = LabelOverride(size = 14, shadow = true, shadowColor = "#FFFF0000", shadowStrength = 90)
        val prefs = LauncherPrefs(labels = LabelPrefs(labelConfig = LabelConfig(drawer = own).encode()))
        val reset = com.jwlei.nebula.data.LauncherPreferences.applied(prefs, ColorReset.writes(prefs))
        assertEquals(LabelOverride(size = 14, shadow = true), LabelConfig.decode(reset.labels.labelConfig).drawer)
    }
}
