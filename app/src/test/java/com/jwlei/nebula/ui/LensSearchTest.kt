package com.jwlei.nebula.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class LensSearchTest {

    private val answers = LensAnswers()

    private fun refused(door: Int, openForMs: Long, covered: Boolean = false) =
        answers.refused(door, openForMs, covered)

    @Test
    fun anAnswerStraightBackIsANoAndALaterOneIsNot() {
        assertEquals(true, refused(0, 100))
        assertEquals(false, refused(0, 5_000))
    }

    @Test
    fun aQuickBackFromAWayInThatCoveredTheLauncherIsNotANo() {
        assertEquals(false, refused(0, 600, covered = true))
    }

    @Test
    fun aWayInThatOnceStayedOpenIsNotDoubtedAgain() {
        assertEquals(false, refused(1, 3_000, covered = true))
        assertEquals(false, refused(1, 200))
        // The others still are.
        assertEquals(true, refused(0, 200))
    }

    // A no can take over a second while the Google app starts: the next tap
    // still goes on to the next way in.
    @Test
    fun aSlowNoIsNotTakenForAWayInThatWorks() {
        assertEquals(false, refused(0, 1_500))
        assertEquals(true, refused(0, 200))
    }
}
