package com.supernova.launcher.ui

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

// Fan: when each app swings out, and how it stands on the way.
class FolderFanTest {

    private val times = FanTimes(::outCurve)

    @Test
    fun anAppStartsOnTheIconSmallClearAndTurned() {
        assertEquals(FanTimes.Pose(1f, 0f, -25f, 0.3f, 0f), FanTimes.pose(0f))
    }

    @Test
    fun itEndsUprightInItsPlace() {
        val end = FanTimes.pose(1f)
        assertEquals(0f, end.away)
        assertEquals(0f, end.arcDp, 0.001f)
        assertEquals(0f, end.turn, 0.001f)
        assertEquals(1f, end.scale)
        assertEquals(1f, end.alpha)
    }

    @Test
    fun itsArcIsWidestHalfway() {
        assertEquals(34f, FanTimes.pose(0.5f).arcDp, 0.001f)
        assertEquals(FanTimes.pose(0.25f).arcDp, FanTimes.pose(0.75f).arcDp, 0.001f)
        assertEquals(-12.5f, FanTimes.pose(0.5f).turn)
    }

    @Test
    fun eachLeavesSeventeenMsAfterTheOneBefore() {
        assertEquals(0f, times.app(17f, 1, 5))
        assertTrue(times.app(18f, 1, 5) > 0f)
        assertEquals(times.app(60f, 0, 5), times.app(94f, 2, 5), 0.001f)
        assertEquals(1f, times.app(180f, 0, 5))
    }

    // A screenful more than that leaves closer together, and is there with it.
    @Test
    fun manyAreAllThereAtTheEnd() {
        for (count in listOf(1, 9, 20, 35)) {
            assertEquals(1f, times.app(FanTimes.OPEN_MS.toFloat(), count - 1, count), "$count apps")
        }
    }

    @Test
    fun theCloseTakesThemAllBack() {
        assertEquals(1f, times.left(0f))
        assertEquals(0f, times.left(1f))
        assertEquals(1f, times.plate(150f))
    }
}
