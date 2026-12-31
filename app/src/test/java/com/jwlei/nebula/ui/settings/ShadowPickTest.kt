package com.jwlei.nebula.ui.settings

import com.jwlei.nebula.data.LabelPrefs
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.ui.LabelOverride
import com.jwlei.nebula.ui.LabelShadow
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

// Label shadow's switch and the strength beside it, where one could say
// something else than what the labels show.
class ShadowPickTest {

    private val none = LauncherPrefs(labels = LabelPrefs(labelShadow = true, labelShadowStrength = 0))

    @Test
    fun aStrengthOfNoneReadsAsOffAndTurnedOnThereIsAShadow() {
        for (pick in listOf(ShadowPick.shared(none), ShadowPick.of(LabelOverride(size = 12), none))) {
            assertFalse(pick.shown)
            val on = pick.switched(true)
            assertTrue(on.shown)
            assertEquals(LabelShadow.DEFAULT_STRENGTH, on.strength)
        }
        // One that has a strength keeps it, off and on again.
        val set = ShadowPick(on = true, color = "#FF112233", strength = 80)
        assertEquals(set, set.switched(false).switched(true))
    }

    // The bar taken down to 0 and up again is one drag: the labels' shadow with it.
    @Test
    fun theBarPassingNoneLeavesTheSwitch() {
        val pick = ShadowPick(on = true, color = "", strength = 40)
        assertTrue(pick.copy(strength = 0).copy(strength = 30).shown)
    }

    @Test
    fun aResetStrengthGivesNoShadowToLabelsThatHadNone() {
        assertEquals(ShadowPick(false, "", 50), ShadowPick.shared(none).strengthReset(50))
        assertTrue(ShadowPick(true, "", 80).strengthReset(50).shown)
    }

    @Test
    fun aPlaceHasWhatItSetsAndTheRestFromTheDefault() {
        val prefs = LauncherPrefs(
            labels = LabelPrefs(labelShadow = true, labelShadowColor = "#FF000011", labelShadowStrength = 30)
        )
        val own = LabelOverride(shadow = false, shadowStrength = 70)
        assertEquals(ShadowPick(false, "#FF000011", 70), ShadowPick.of(own, prefs))
        assertEquals(ShadowPick.of(own, prefs), ShadowPick.of(own.wearing(ShadowPick.of(own, prefs)), LauncherPrefs()))
    }
}
