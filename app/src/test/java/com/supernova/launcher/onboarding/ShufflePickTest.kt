package com.supernova.launcher.onboarding

import com.supernova.launcher.data.DeviceProfile
import com.supernova.launcher.data.IconShape
import com.supernova.launcher.data.LauncherPreferences
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.data.LauncherModel
import com.supernova.launcher.data.PrefWrite
import com.supernova.launcher.modes.ScreenKind
import com.supernova.launcher.modes.ScreenSettings
import com.supernova.launcher.onboarding.OnboardingChoices.Density
import com.supernova.launcher.onboarding.OnboardingChoices.Finish
import com.supernova.launcher.onboarding.OnboardingChoices.Names
import kotlin.test.Test
import kotlin.test.assertEquals

// Nebula: a named preset picked after a Shuffle takes back what Shuffle drew,
// and only that: what was picked by hand in between stays.
class ShufflePickTest {

    private val profile = DeviceProfile.PHONE
    private val upright = SizedHome(ScreenKind.MAIN, profile)
    private val fresh = LauncherPrefs()
    private val pick = ShufflePick()

    private fun LauncherPrefs.with(writes: List<PrefWrite<*>>) = LauncherPreferences.applied(this, writes)

    private fun LauncherPrefs.shuffledTo(
        shape: IconShape, finish: Finish, density: Density, names: Names
    ): LauncherPrefs {
        pick.shuffled(this, upright)
        val shaped = with(OnboardingChoices.shapeWrites(shape))
        return shaped.with(finish.writes(shaped, night = true) + density.writes(profile) + names.writes())
    }

    private fun LauncherPrefs.picked(writes: List<PrefWrite<*>>): LauncherPrefs {
        val now = with(writes)
        pick.picked(this, now, upright)
        return now
    }

    // The writes under a named preset's own.
    private fun LauncherPrefs.presetPicked(): LauncherPrefs = with(pick.left(this, upright, night = true))

    @Test
    fun aShapeAndAGridPickedByHandOutliveTheShuffleBeforeThem() {
        val after = fresh.shuffledTo(IconShape.HEXAGON, Finish.GLASS, Density.PACKED, Names.HIDDEN)
            .picked(OnboardingChoices.shapeWrites(IconShape.CIRCLE))
            .picked(Density.ROOMY.writes(profile))
            .presetPicked()
        assertEquals(IconShape.CIRCLE, after.iconShape)
        assertEquals(Density.ROOMY, Density.of(after, profile))
        // Shuffle's own go, as before.
        assertEquals(Finish.of(fresh), Finish.of(after))
        assertEquals(Names.of(fresh), Names.of(after))
    }

    @Test
    fun aFinishAndALetteringPickedByHandOutliveItToo() {
        val shuffled = fresh.shuffledTo(IconShape.HEXAGON, Finish.GLASS, Density.PACKED, Names.HIDDEN)
        val after = shuffled
            .picked(Finish.TINTED.writes(shuffled, night = true))
            .picked(Names.SERIF.writes())
            .presetPicked()
        assertEquals(Finish.TINTED, Finish.of(after))
        assertEquals(Names.SERIF, Names.of(after))
        assertEquals(fresh.iconShape, after.iconShape)
        assertEquals(Density.of(fresh, profile), Density.of(after, profile))
    }

    @Test
    fun aSecondShuffleStillPutsBackThePickMadeByHandBeforeIt() {
        val after = fresh.shuffledTo(IconShape.HEXAGON, Finish.GLASS, Density.PACKED, Names.HIDDEN)
            .picked(OnboardingChoices.shapeWrites(IconShape.CIRCLE))
            .shuffledTo(IconShape.FLOWER, Finish.ORIGINAL, Density.ROOMY, Names.MONO)
            .presetPicked()
        assertEquals(IconShape.CIRCLE, after.iconShape)
        assertEquals(Density.of(fresh, profile), Density.of(after, profile))
        assertEquals(Names.of(fresh), Names.of(after))
    }

    // A foldable whose unfolded screen has a home screen of its own: Shuffle on
    // the one, folded or opened, then a named preset on the other.
    @Test
    fun aPresetOnTheOtherScreenLeavesItsGridAlone() {
        val both = ScreenSettings.edited(fresh.with(Density.ROOMY.writes(profile))) { copy(wide = true) }
        val inner = SizedHome(ScreenKind.WIDE, DeviceProfile.EXPANDED)
        assertGridStays(both, there = inner, here = upright)
        assertGridStays(both, there = upright, here = inner)
    }

    // Packed there, shuffled there, then a preset here. What is one setting for
    // both screens is as it stood.
    private fun assertGridStays(prefs: LauncherPrefs, there: SizedHome, here: SizedHome) {
        val model = LauncherModel()
        fun SizedHome.run() = RunHome(isRerun = true, wide = screen == ScreenKind.WIDE)
        fun LauncherPrefs.on(home: SizedHome, writes: List<PrefWrite<*>>) = with(home.run().writes(writes, this, model))
        val packed = prefs.on(there, Density.PACKED.writes(there.profile))
        pick.shuffled(there.run().shown(packed), there)
        val shuffled = packed.on(there, Density.BALANCED.writes(there.profile))
        val after = shuffled.on(here, pick.left(here.run().shown(shuffled), here, night = true))
        assertEquals(sizes(here.run().shown(shuffled)), sizes(here.run().shown(after)))
        assertEquals(packed.iconScale, after.iconScale)
        assertEquals(packed.drawerColumns, after.drawerColumns)
    }

    private fun sizes(prefs: LauncherPrefs) = Triple(prefs.gridCols, prefs.gridRows, prefs.dockCount)
}
