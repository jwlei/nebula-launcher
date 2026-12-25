package com.supernova.launcher.ui

import com.supernova.launcher.ui.UnrollMath.Shown
import kotlin.test.Test
import kotlin.test.assertEquals

class MenuUnrollTest {

    @Test
    fun itIsUncoveredFromItsArrowsEdge() {
        assertEquals(Shown(0, 40), UnrollMath.shown(0f, height = 240, least = 40, fromTop = true))
        assertEquals(Shown(0, 140), UnrollMath.shown(0.5f, height = 240, least = 40, fromTop = true))
        assertEquals(Shown(0, 240), UnrollMath.shown(1f, height = 240, least = 40, fromTop = true))
        assertEquals(Shown(200, 240), UnrollMath.shown(0f, height = 240, least = 40, fromTop = false))
        assertEquals(Shown(100, 240), UnrollMath.shown(0.5f, height = 240, least = 40, fromTop = false))
        assertEquals(Shown(0, 240), UnrollMath.shown(1f, height = 240, least = 40, fromTop = false))
    }

    @Test
    fun aMenuLowerThanTheStripShowsWhole() {
        assertEquals(Shown(0, 30), UnrollMath.shown(0f, height = 30, least = 40, fromTop = true))
        assertEquals(Shown(0, 30), UnrollMath.shown(0f, height = 30, least = 40, fromTop = false))
    }

    // On a faded border the rows stop short of the edge that moves.
    @Test
    fun rowsKeepInsideAFadedEdge() {
        assertEquals(Shown(0, 110), UnrollMath.rows(Shown(0, 140), height = 240, faded = 30, fromTop = true))
        assertEquals(Shown(130, 240), UnrollMath.rows(Shown(100, 240), height = 240, faded = 30, fromTop = false))
        assertEquals(Shown(0, 220), UnrollMath.rows(Shown(0, 230), height = 240, faded = 30, fromTop = true))
        assertEquals(Shown(0, 240), UnrollMath.rows(Shown(0, 240), height = 240, faded = 30, fromTop = true))
        assertEquals(Shown(0, 140), UnrollMath.rows(Shown(0, 140), height = 240, faded = 0, fromTop = true))
    }

    @Test
    fun itIsSolidAfterTheFirstFifth() {
        assertEquals(0f, UnrollMath.solid(0f))
        assertEquals(0.5f, UnrollMath.solid(0.1f))
        assertEquals(1f, UnrollMath.solid(0.2f))
        assertEquals(1f, UnrollMath.solid(1f))
    }

    // Separate pills are no one slab to unroll.
    @Test
    fun pillsCascadeWhereAPanelUnrolls() {
        assertEquals(MenuAnimation.ROWS, MenuAnimation.UNROLL.on(PopupMenuStyle.PILLS))
        assertEquals(MenuAnimation.UNROLL, MenuAnimation.UNROLL.on(PopupMenuStyle.BLOCK))
        assertEquals(MenuAnimation.UNROLL, MenuAnimation.UNROLL.on(PopupMenuStyle.ANDROID12))
        assertEquals(MenuAnimation.GROW, MenuAnimation.GROW.on(PopupMenuStyle.PILLS))
        assertEquals(MenuAnimation.ROWS, MenuAnimation.ROWS.on(PopupMenuStyle.PILLS))
    }
}
