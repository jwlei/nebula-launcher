package com.supernova.launcher.onboarding

import com.supernova.launcher.data.DeviceProfile
import com.supernova.launcher.data.IconShape
import com.supernova.launcher.data.LauncherPreferences
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.data.PrefWrite
import com.supernova.launcher.onboarding.OnboardingChoices.Density
import com.supernova.launcher.onboarding.OnboardingChoices.Finish
import com.supernova.launcher.onboarding.OnboardingChoices.Names
import kotlin.test.Test
import kotlin.test.assertEquals

// Nebula: a named preset picked after a Shuffle takes back what Shuffle drew,
// and only that: what was picked by hand in between stays.
class ShufflePickTest {

    private val profile = DeviceProfile.PHONE
    private val fresh = LauncherPrefs()
    private val pick = ShufflePick()

    private fun LauncherPrefs.with(writes: List<PrefWrite<*>>) = LauncherPreferences.applied(this, writes)

    private fun LauncherPrefs.shuffledTo(
        shape: IconShape, finish: Finish, density: Density, names: Names
    ): LauncherPrefs {
        pick.shuffled(this, profile)
        val shaped = with(OnboardingChoices.shapeWrites(shape))
        return shaped.with(finish.writes(shaped, night = true) + density.writes(profile) + names.writes())
    }

    private fun LauncherPrefs.picked(writes: List<PrefWrite<*>>): LauncherPrefs {
        val now = with(writes)
        pick.picked(this, now, profile)
        return now
    }

    // The writes under a named preset's own.
    private fun LauncherPrefs.presetPicked(): LauncherPrefs = with(pick.left(this, profile, night = true))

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
}
