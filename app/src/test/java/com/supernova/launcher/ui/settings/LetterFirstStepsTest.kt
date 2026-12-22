package com.supernova.launcher.ui.settings

import com.supernova.launcher.ui.LetterGroups
import kotlin.test.Test
import kotlin.test.assertEquals

// The Rows to put first bar: 1 to 5 of them, then All.
class LetterFirstStepsTest {

    @Test
    fun allIsTheLastStepAndTheOneItComesWith() {
        assertEquals(1..6, LetterFirstSteps.range)
        assertEquals(6, LetterFirstSteps.toStep(LetterGroups.ALL))
        assertEquals(LetterGroups.ALL, LetterFirstSteps.toFirst(6))
    }

    @Test
    fun everyStepReadsBack() {
        LetterFirstSteps.range.forEach { assertEquals(it, LetterFirstSteps.toStep(LetterFirstSteps.toFirst(it))) }
        assertEquals(1, LetterFirstSteps.toFirst(1))
        assertEquals(LetterGroups.MOST, LetterFirstSteps.toFirst(5))
    }

    // From a backup: more than the bar goes to is its most, not All.
    @Test
    fun aNumberPastTheBarStaysANumber() {
        assertEquals(5, LetterFirstSteps.toStep(40))
        assertEquals(1, LetterFirstSteps.toStep(-2))
    }
}
