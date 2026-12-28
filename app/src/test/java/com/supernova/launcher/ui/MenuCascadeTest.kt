package com.supernova.launcher.ui

import com.supernova.launcher.ui.CascadeMath.Piece
import kotlin.test.Test
import kotlin.test.assertEquals

class MenuCascadeTest {

    private fun rows(count: Int) = List(count) { Piece(it * 40, it * 40 + 40) }

    @Test
    fun theRowNearestTheArrowIsFirst() {
        assertEquals(listOf(0, 1, 2, 3), CascadeMath.steps(rows(4), 0..160, fromTop = true))
        assertEquals(listOf(3, 2, 1, 0), CascadeMath.steps(rows(4), 0..160, fromTop = false))
    }

    @Test
    fun rowsPastTheSixthComeWithIt() {
        assertEquals(listOf(0, 1, 2, 3, 4, 5, 5, 5), CascadeMath.steps(rows(8), 0..320, fromTop = true))
        assertEquals(listOf(5, 5, 5, 4, 3, 2, 1, 0), CascadeMath.steps(rows(8), 0..320, fromTop = false))
    }

    // A line or a gap between two groups takes no step of its own.
    @Test
    fun aRuleComesWithTheRowAfterIt() {
        val menu = listOf(Piece(0, 40), Piece(40, 52, rule = true), Piece(52, 92), Piece(92, 132))
        assertEquals(listOf(0, 1, 1, 2), CascadeMath.steps(menu, 0..132, fromTop = true))
        assertEquals(listOf(2, 2, 1, 0), CascadeMath.steps(menu, 0..132, fromTop = false))
    }

    // Over its icon and too tall, the menu shows its first rows: the ones
    // nearest the arrow are scrolled out of sight.
    @Test
    fun theFirstRowInSightIsFirst() {
        assertEquals(listOf(3, 2, 1, 0, 0, 0), CascadeMath.steps(rows(6), 0..140, fromTop = false))
        assertEquals(listOf(0, 0, 1, 2), CascadeMath.steps(rows(4), 40..160, fromTop = true))
    }

    @Test
    fun aRowTakes120MsEach22AfterTheOneBefore() {
        assertEquals(14L, CascadeMath.startMs(0))
        assertEquals(36L, CascadeMath.startMs(1))
        assertEquals(200L, CascadeMath.lastsMs(listOf(0, 1, 2, 3)))
        assertEquals(244L, CascadeMath.lastsMs(listOf(5, 5, 4, 3, 2, 1, 0)))
        assertEquals(0f, CascadeMath.along(14f, 0))
        assertEquals(0.5f, CascadeMath.along(74f, 0))
        assertEquals(1f, CascadeMath.along(134f, 0))
        assertEquals(0f, CascadeMath.along(30f, 1))
        assertEquals(1f, CascadeMath.along(500f, 5))
    }
}
