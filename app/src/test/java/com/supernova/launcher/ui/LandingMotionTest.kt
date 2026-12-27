package com.supernova.launcher.ui

import com.supernova.launcher.data.WorkspaceGeometry.CellRect
import kotlin.math.sqrt
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

// A dropped item's ring, and the icons round it that give way (SoftLanding).
class LandingMotionTest {

    // An icon landed in column 2, row 2.
    private val icon = CellRect(2f, 2f, 3f, 3f)

    private fun away(landed: CellRect, x: Float, y: Float, span: Float = 1f) =
        LandingMotion.away(landed, LandingMotion.Icon(x, y, span), 100f, 100f)

    @Test
    fun theRingGrowsToNearlyHalfAgainAndFades() {
        assertEquals(0f, LandingMotion.ringGrowth(0f))
        assertEquals(0.8f, LandingMotion.ringOpacity(0f))
        assertEquals(145f, LandingMotion.ringSide(100f, 100f, LandingMotion.ringGrowth(1f), 128f), NEAR)
        assertEquals(0f, LandingMotion.ringOpacity(1f), NEAR)
    }

    @Test
    fun roundALargeItemItSpreadsNoFartherThanRoundABigIcon() {
        val grown = LandingMotion.ringGrowth(1f)
        assertEquals(800f + 0.45f * 128f, LandingMotion.ringSide(800f, 400f, grown, 128f), NEAR)
        assertEquals(400f + 0.45f * 128f, LandingMotion.ringSide(400f, 400f, grown, 128f), NEAR)
    }

    @Test
    fun theNudgeGoesOutAndComesBackToNothing() {
        assertEquals(0f, LandingMotion.push(0f))
        assertEquals(1f, LandingMotion.push(0.5f), NEAR)
        assertEquals(0f, LandingMotion.push(1f))
        assertEquals(LandingMotion.push(0.25f), LandingMotion.push(0.75f), NEAR)
    }

    @Test
    fun theEightIconsRoundItGiveWayFromIt() {
        assertEquals(1f to 0f, away(icon, 3.5f, 2.5f))
        assertEquals(-1f to 0f, away(icon, 1.5f, 2.5f))
        assertEquals(0f to 1f, away(icon, 2.5f, 3.5f))
        val (x, y) = assertNotNull(away(icon, 1.5f, 1.5f))
        assertEquals(-1f / sqrt(2f), x, NEAR)
        assertEquals(-1f / sqrt(2f), y, NEAR)
    }

    @Test
    fun oneFartherOffOrUnderItStays() {
        assertNull(away(icon, 4.5f, 2.5f))
        assertNull(away(icon, 2.5f, 0.5f))
        // Half a cell between them.
        assertNull(away(icon, 4f, 2.5f))
        assertNull(away(icon, 2.5f, 2.5f))
    }

    // A large icon, two cells a side, landed on half cells or standing by.
    @Test
    fun largeIconsCountByTheirCells() {
        val large = CellRect(0.5f, 1.5f, 2.5f, 3.5f)
        assertEquals(1f to 0f, away(large, 3f, 2.5f))
        assertNull(away(large, 4f, 2.5f))
        assertEquals(1f to 0f, away(icon, 4f, 2.5f, span = 2f))
    }

    private companion object {
        const val NEAR = 0.001f
    }
}
