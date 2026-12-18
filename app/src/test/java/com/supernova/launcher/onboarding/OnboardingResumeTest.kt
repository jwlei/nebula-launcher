package com.supernova.launcher.onboarding

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

// Nebula: a first run left part way opens again on its step; a Quick start
// always starts at the beginning.
class OnboardingResumeTest {

    private val steps = 0..8

    @Test
    fun aFirstRunOpensOnTheStepItWasLeftOn() {
        assertEquals(5, OnboardingResume.openingStep(5, rerun = false, steps = steps))
        assertEquals(8, OnboardingResume.openingStep(8, rerun = false, steps = steps))
    }

    @Test
    fun aQuickStartIgnoresAKeptStep() {
        assertEquals(0, OnboardingResume.openingStep(5, rerun = true, steps = steps))
    }

    @Test
    fun aStepThatIsNoLongerOneStartsAtTheBeginning() {
        assertEquals(0, OnboardingResume.openingStep(9, rerun = false, steps = steps))
        assertEquals(0, OnboardingResume.openingStep(-1, rerun = false, steps = steps))
    }

    @Test
    fun onlyAChangedQuickStartLeftWithoutDoneTellsOfTheBackup() {
        assertTrue(OnboardingResume.tellsOfBackup(rerun = true, changed = true, done = false))
        assertFalse(OnboardingResume.tellsOfBackup(rerun = true, changed = true, done = true))
        assertFalse(OnboardingResume.tellsOfBackup(rerun = true, changed = false, done = false))
        assertFalse(OnboardingResume.tellsOfBackup(rerun = false, changed = true, done = false))
    }
}
