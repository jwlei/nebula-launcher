package com.supernova.launcher.onboarding

import com.supernova.launcher.R
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

// Nebula: the first run's last step after a no to the home-app question, and
// tile names that are drawn smaller rather than broken inside a word.
class LastStepTest {

    @Test
    fun theStepSaysNothingBeforeTheQuestionIsAsked() {
        assertEquals(emptyList(), HomeAsk.lines(declined = false, noQuestion = false))
    }

    @Test
    fun aNoIsToldAndTheButtonThenLeadsToTheListOfHomeApps() {
        assertEquals(
            listOf(R.string.onboarding_home_declined, R.string.onboarding_home_hint_list),
            HomeAsk.lines(declined = true, noQuestion = false)
        )
    }

    @Test
    fun whereAndroidHasNoQuestionTheStepSaysWhichRowToTapFromTheStart() {
        assertEquals(
            listOf(R.string.onboarding_home_hint_default_apps),
            HomeAsk.lines(declined = false, noQuestion = true)
        )
        assertEquals(
            listOf(R.string.onboarding_home_declined, R.string.onboarding_home_hint_default_apps),
            HomeAsk.lines(declined = true, noQuestion = true)
        )
    }

    // A word of five letters, each as wide as the size and set on a whole
    // pixel, as Android sets them.
    private fun word(size: Float): Float = LETTERS * kotlin.math.ceil(size)

    @Test
    fun aWordThatFitsKeepsItsSize() {
        assertEquals(26f, WordFitText.fitted(full = 26f, room = 130, widthAt = ::word))
    }

    @Test
    fun aWordWiderThanItsTileIsDrawnSmallerUntilItReallyFits() {
        val size = WordFitText.fitted(full = 26f, room = 99, widthAt = ::word)
        // 19.8 by the sum alone, where the letters still take 100.
        assertTrue(word(size) <= 99f, "the word at $size is ${word(size)} wide")
        assertTrue(size > 18f, "and no smaller than it has to be: $size")
    }

    @Test
    fun aNameNeverGoesUnderHalfItsSize() {
        assertEquals(13f, WordFitText.fitted(full = 26f, room = 20, widthAt = ::word))
    }

    private companion object {
        const val LETTERS = 5
    }
}
