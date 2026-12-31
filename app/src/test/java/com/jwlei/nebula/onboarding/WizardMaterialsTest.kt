package com.jwlei.nebula.onboarding

import com.jwlei.nebula.data.DeviceProfile
import com.jwlei.nebula.data.DrawerPrefs
import com.jwlei.nebula.data.FeedPrefs
import com.jwlei.nebula.data.GlassPrefs
import com.jwlei.nebula.data.IconGlass
import com.jwlei.nebula.data.LauncherPreferences
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.PrefWrite
import com.jwlei.nebula.data.withFolders
import com.jwlei.nebula.onboarding.OnboardingChoices.Finish
import com.jwlei.nebula.onboarding.OnboardingChoices.Look
import com.jwlei.nebula.ui.SearchBarConfig
import com.jwlei.nebula.ui.theme.AccentColor
import com.jwlei.nebula.ui.theme.ColorPreset
import com.jwlei.nebula.ui.theme.MaterialSurfaces
import com.jwlei.nebula.ui.theme.PaletteSourceMode
import com.jwlei.nebula.ui.theme.PresetPick
import com.jwlei.nebula.ui.theme.StyleConfig
import com.jwlei.nebula.ui.theme.SurfaceId
import com.jwlei.nebula.ui.theme.ThemedColors
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

// Nebula: the first run's System colour and Blurred finish, and what picking
// another choice takes off again.
class WizardMaterialsTest {

    private val accents = AccentColor.curated.associateWith { 0xFF2F7DE1.toInt() + it.ordinal }

    @Test
    fun systemFollowsThePhoneOnEverySurface() {
        val prefs = LauncherPrefs().with(SystemColour.writes(LauncherPrefs()))
        assertEquals(PaletteSourceMode.SYSTEM, prefs.colors.paletteSource)
        assertEquals(AccentColor.SYSTEM, prefs.colors.accentColor)
        assertTrue(MaterialSurfaces.on(prefs))
        assertTrue(SystemColour.isChosen(prefs, offered = true))
        assertFalse(SystemColour.isChosen(prefs, offered = false))
    }

    @Test
    fun anotherColourTakesMaterialYouOff() {
        val system = LauncherPrefs().with(SystemColour.writes(LauncherPrefs()))
        val green = accents.getValue(AccentColor.GREEN)
        val picked = system.with(OnboardingChoices.accentWrites(system, AccentColor.GREEN, green))
        assertFalse(MaterialSurfaces.on(picked))
        assertEquals(AccentColor.GREEN, OnboardingChoices.colourOf(picked, accents))

        val wallpaper = system.with(OnboardingChoices.wallpaperWrites(system, null, accents))
        assertFalse(MaterialSurfaces.on(wallpaper))
        assertFalse(SystemColour.isChosen(wallpaper, offered = true))
    }

    @Test
    fun aShuffleOverSystemColoursKeepsItsTintAndItsColour() {
        val system = LauncherPrefs().with(SystemColour.writes(LauncherPrefs()))
        val writes = OnboardingChoices.shuffleWrites(
            system, DeviceProfile.PHONE, night = true, accents, Random(1), listOf(Finish.TINTED)
        )
        val styles = StyleConfig.decode(system.with(writes).colors.styleConfig)
        assertFalse(styles.material)
        assertEquals(ThemedColors.bar(night = true), styles.styleFor(SurfaceId.SEARCH_BAR))
    }

    // The preset step's Shuffle: a preset, and over it a look drawn from
    // the finishes that preset leaves.
    @Test
    fun aShuffleStartsOnAPresetAndDrawsTheRestOverIt() {
        val fresh = LauncherPrefs()
        val mark = PrefWrite(com.jwlei.nebula.data.Pref.showLabels, false)
        for (seed in 0 until SEEDS) {
            var seen: Pair<LauncherPrefs, List<Finish>>? = null
            val writes = PresetStep.shuffleWrites(fresh, blurs = true, Random(seed)) { worn, finishes ->
                seen = worn to finishes
                listOf(mark)
            }
            val (worn, finishes) = seen!!
            assertEquals(PresetStep.finishes(worn, blurs = true), finishes, "seed $seed")
            assertEquals(mark, writes.last(), "seed $seed")
            assertEquals(worn, fresh.with(writes.dropLast(1)), "seed $seed")
            assertTrue(ColorPreset.entries.any { worn == fresh.with(PresetPick.writes(fresh, it)) }, "seed $seed")
        }
    }

    @Test
    fun blurredFrostsThePanesAndBlursWhatOpens() {
        val prefs = LauncherPrefs().with(Finish.BLURRED.writes(LauncherPrefs(), night = false))
        assertEquals(Finish.BLURRED, Finish.of(prefs))
        assertEquals(BlurredFinish.FROST, GlassPrefs.icons(prefs)?.frost)
        assertEquals(BlurredFinish.FROST, SearchBarConfig.decode(prefs.search.searchBarConfig).desktop.pane?.frost)
        assertEquals(BlurredFinish.BLUR, prefs.drawer.drawerBgBlur)
        assertEquals(BlurredFinish.DRAWER_OPACITY, prefs.drawer.drawerBgOpacity)
        assertEquals(BlurredFinish.BLUR, GlassPrefs.folderBlur(prefs))
        assertEquals(BlurredFinish.BLUR, prefs.feed.feedBgBlur)
    }

    @Test
    fun anotherFinishTakesTheBlurOffAgain() {
        val blurred = LauncherPrefs().with(Finish.BLURRED.writes(LauncherPrefs(), night = false))
        val glass = blurred.with(Finish.GLASS.writes(blurred, night = false))
        assertEquals(Finish.GLASS, Finish.of(glass))
        assertEquals(0, GlassPrefs.icons(glass)?.frost)

        val original = blurred.with(Finish.ORIGINAL.writes(blurred, night = false))
        assertNull(GlassPrefs.icons(original))
        assertEquals(0, original.drawer.drawerBgBlur)
        assertEquals(1f, original.drawer.drawerBgOpacity)
        assertNull(GlassPrefs.folder(original))
        assertEquals(0, original.feed.feedBgBlur)
    }

    @Test
    fun blurSetInSettingsStays() {
        val own = LauncherPrefs(
            drawer = DrawerPrefs(drawerBgBlur = 100, drawerBgOpacity = 0.5f), feed = FeedPrefs(feedBgBlur = 50)
        )
            .withFolders { copy(folderGlass = IconGlass.CLEAR, folderGlassBlur = 160) }
        val after = own.with(Finish.ORIGINAL.writes(own, night = false))
        assertEquals(100, after.drawer.drawerBgBlur)
        assertEquals(0.5f, after.drawer.drawerBgOpacity)
        assertEquals(50, after.feed.feedBgBlur)
        assertEquals(160, GlassPrefs.folderBlur(after))
    }

    @Test
    fun everyLookIsShownAsPickedOnceItIsAndBlurOnlyWhereThePhoneBlurs() {
        for (look in Look.entries) {
            val prefs = LauncherPrefs().with(look.writes(LauncherPrefs(), DeviceProfile.PHONE, night = false))
            assertEquals(look, Look.of(prefs, DeviceProfile.PHONE))
        }
        assertFalse(Look.BLUR in Look.offered(blurs = false))
        assertFalse(Finish.BLURRED in Finish.offered(blurs = false))
        assertEquals(Finish.entries.toList(), Finish.offered(blurs = true, tints = true))
    }

    // Nebula: before Android 13 no icon is tinted, so the tile is not shown
    // and Shuffle, which draws from the same list, never draws it.
    @Test
    fun tintedIsOnlyOfferedWhereThePhoneTintsIcons() {
        assertFalse(Finish.TINTED in Finish.offered(blurs = true, tints = false))
        assertTrue(Look.offered(blurs = true, tints = false).none { it.finish == Finish.TINTED })
        assertFalse(Finish.TINTED in PresetStep.finishes(LauncherPrefs(), blurs = true, tints = false))
        assertTrue(Finish.TINTED in PresetStep.finishes(LauncherPrefs(), blurs = true, tints = true))
    }

    // Nebula: a named preset picked after a Shuffle is that preset's look.
    @Test
    fun aPresetAfterAShuffleGetsBackTheShapeFinishGridAndLettering() {
        val fresh = LauncherPrefs()
        val before = BeforeShuffle.of(fresh, DeviceProfile.PHONE)
        for (seed in 0 until SEEDS) {
            val shuffled = fresh.with(
                OnboardingChoices.shuffleWrites(fresh, DeviceProfile.PHONE, night = true, accents, Random(seed))
            )
            val back = shuffled.with(before.writes(shuffled, DeviceProfile.PHONE, night = true))
            assertEquals(fresh.icons.iconShape, back.icons.iconShape, "seed $seed")
            assertEquals(Finish.of(fresh), Finish.of(back), "seed $seed")
            assertEquals(
                OnboardingChoices.Density.of(fresh, DeviceProfile.PHONE),
                OnboardingChoices.Density.of(back, DeviceProfile.PHONE),
                "seed $seed"
            )
            assertEquals(OnboardingChoices.Names.of(fresh), OnboardingChoices.Names.of(back), "seed $seed")
        }
        assertEquals(before, BeforeShuffle.decode(before.encode()))
        assertNull(BeforeShuffle.decode(null))
    }

    private fun LauncherPrefs.with(writes: List<PrefWrite<*>>) = LauncherPreferences.applied(this, writes)

    private companion object {
        const val SEEDS = 20
    }
}
