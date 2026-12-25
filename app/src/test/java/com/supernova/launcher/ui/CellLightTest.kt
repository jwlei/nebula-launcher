package com.supernova.launcher.ui

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

// Edit mode's cell outlines: when each lights up, and how bright (EditCells).
class CellLightTest {

    private val light = CellLight { it }

    @Test
    fun theHeldCellIsFirstAndTheFarthestLast() {
        assertEquals(60f, CellLight.delay(0f, 1000f))
        assertEquals(125f, CellLight.delay(500f, 1000f))
        assertEquals(190f, CellLight.delay(1000f, 1000f))
        // On the page beside, farther than any of this one's.
        assertEquals(190f, CellLight.delay(1700f, 1000f))
        assertEquals(60f, CellLight.delay(0f, 0f))
    }

    @Test
    fun eachIsDarkUntilItsTurnAndLitAtTheEnd() {
        assertEquals(0f, light.lit(60f, 0f, 1000f))
        assertEquals(0.5f, light.lit(135f, 0f, 1000f), NEAR)
        assertEquals(1f, light.lit(210f, 0f, 1000f))
        assertEquals(0f, light.lit(190f, 1000f, 1000f))
        assertEquals(1f, light.lit(CellLight.TOTAL_MS, 1000f, 1000f))
    }

    @Test
    fun theFarthestCellIsMeasuredFromWhereItWasHeld() {
        assertEquals(500f, CellLight.reach(300f, 400f, 300f, 400f))
        assertEquals(1000f, CellLight.reach(0f, 0f, 600f, 800f))
    }

    @Test
    fun aDenseGridIsFainterDownToAPoint() {
        assertEquals(0.45f, CellLight.opacity(20))
        assertEquals(0.45f, CellLight.opacity(30))
        assertEquals(0.225f, CellLight.opacity(60), NEAR)
        assertEquals(0.18f, CellLight.opacity(240))
        assertTrue(CellLight.opacity(48) < CellLight.opacity(30))
    }

    @Test
    fun theyAreGoneHalfWayBackToTheHomeScreen() {
        assertEquals(1f, CellLight.leaving(1f))
        assertEquals(0.5f, CellLight.leaving(0.75f))
        assertEquals(0f, CellLight.leaving(0.5f))
        assertEquals(0f, CellLight.leaving(0f))
    }

    private companion object {
        const val NEAR = 0.0001f
    }
}
