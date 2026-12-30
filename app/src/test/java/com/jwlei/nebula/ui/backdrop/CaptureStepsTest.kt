package com.jwlei.nebula.ui.backdrop

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CaptureStepsTest {

    private val steps = CaptureSteps()

    private fun allowed() {
        assertTrue(steps.ask())
        steps.allowed()
    }

    @Test
    fun aYesRunsUntilItIsStopped() {
        allowed()
        assertFalse(steps.running)
        assertTrue(steps.started(given = true, inFront = true))
        assertTrue(steps.running)
        assertTrue(steps.stop())
        assertFalse(steps.running)
        assertFalse(steps.stop())
    }

    @Test
    fun itIsAskedOnceUntilThereIsAnAnswer() {
        assertTrue(steps.ask())
        assertFalse(steps.ask())
        steps.declined()
        assertTrue(steps.ask())
        steps.forgetAsk()
        assertTrue(steps.ask())
    }

    // Android's own question takes the home screen out of the front, and a
    // stop then must not lose the answer.
    @Test
    fun aStopWhileAskingLeavesTheAnswerToCome() {
        assertTrue(steps.ask())
        assertFalse(steps.stop())
        steps.allowed()
        assertTrue(steps.started(given = true, inFront = true))
    }

    @Test
    fun leftBeforeItBeganItIsNotUsedButStopped() {
        allowed()
        assertFalse(steps.started(given = true, inFront = false))
        assertTrue(steps.stop())
        assertTrue(steps.ask())
    }

    @Test
    fun aStopWhileTheServiceStartsWaitsForIt() {
        allowed()
        assertFalse(steps.stop())
        assertFalse(steps.ask())
        assertFalse(steps.started(given = true, inFront = true))
        assertTrue(steps.stop())
    }

    @Test
    fun whereAndroidGaveNoneThereIsNothingToStopAndItMayAskAgain() {
        allowed()
        assertFalse(steps.started(given = false, inFront = true))
        assertFalse(steps.stop())
        assertTrue(steps.ask())
    }
}
