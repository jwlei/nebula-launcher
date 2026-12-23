package com.supernova.launcher.ui

import com.supernova.launcher.ui.SecondTap.Answer.ASK
import com.supernova.launcher.ui.SecondTap.Answer.DO
import com.supernova.launcher.ui.SecondTap.Answer.TOO_SOON
import com.supernova.launcher.ui.theme.Contrast
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SecondTapTest {

    private val taps = SecondTap()

    @Test
    fun theFirstTapOnlyAsks() {
        assertEquals(ASK, taps.tap(START))
        assertEquals(true, taps.asking)
    }

    @Test
    fun theSecondDoesItAndTheNextAsksAnew() {
        taps.tap(START)
        assertEquals(DO, taps.tap(START + SecondTap.DOUBLE_TAP_MS))
        assertEquals(false, taps.asking)
        assertEquals(ASK, taps.tap(START + 2 * SecondTap.DOUBLE_TAP_MS))
    }

    @Test
    fun aDoubleTapRemovesNothingAndTheQuestionStands() {
        taps.tap(START)
        assertEquals(TOO_SOON, taps.tap(START + SecondTap.DOUBLE_TAP_MS - 1))
        assertEquals(true, taps.asking)
        assertEquals(DO, taps.tap(START + SecondTap.DOUBLE_TAP_MS))
    }

    // Another page came into view, or edit mode closed.
    @Test
    fun aForgottenQuestionIsAskedAgain() {
        taps.tap(START)
        taps.forget()
        assertEquals(ASK, taps.tap(START + 2 * SecondTap.DOUBLE_TAP_MS))
    }

    // On a light menu a deep red, on a dark one a light red.
    @Test
    fun theRedStandsOutBesideTheMenusText() {
        val onLight = SecondTap.inkBeside(text = 0xFF1A1A1A.toInt())
        val onDark = SecondTap.inkBeside(text = 0xFFFFFFFF.toInt())
        assertTrue(Contrast.tone(onLight) < 50.0)
        assertTrue(Contrast.tone(onDark) > 50.0)
    }

    private companion object {
        const val START = 1_000L
    }
}
