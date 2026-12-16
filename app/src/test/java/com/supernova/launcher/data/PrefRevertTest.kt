package com.supernova.launcher.data

import com.supernova.launcher.ui.AnimationSpeed
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

// Undo of a look put on whole: the writes back bring every setting the look
// wrote to its value before, and touch nothing else.
class PrefRevertTest {

    private val before = LauncherPreferences.applied(
        LauncherPrefs(),
        listOf(PrefWrite(Pref.dockCount, 6), PrefWrite(Pref.animationSpeed, AnimationSpeed.FAST))
    )

    private val look = listOf(
        PrefWrite(Pref.dockCount, 4),
        PrefWrite(Pref.showLabels, !before.showLabels),
        PrefWrite(Pref.animationSpeed, AnimationSpeed.RELAXED)
    )

    @Test
    fun writingBackAfterALookGivesTheSettingsFromBefore() {
        val after = LauncherPreferences.applied(before, look)
        val back = PrefRevert.of(look, before)
        assertEquals(before, LauncherPreferences.applied(after, back))
    }

    @Test
    fun onlyTheSettingsTheLookWroteAreWrittenBack() {
        val back = PrefRevert.of(look, before)
        assertEquals(look.map { it.spec }, back.map { it.spec })
        assertTrue(back.any { it.spec == Pref.animationSpeed && it.value == AnimationSpeed.FAST })
    }

    @Test
    fun aSettingTheLookDidNotWriteStaysAsItIs() {
        val after = LauncherPreferences.applied(before, look + PrefWrite(Pref.disableAnimations, true))
        val undone = LauncherPreferences.applied(after, PrefRevert.of(look, before))
        assertTrue(undone.disableAnimations)
        assertEquals(before.dockCount, undone.dockCount)
    }
}
