package com.supernova.launcher.ui

import com.supernova.launcher.gesture.Gesture
import com.supernova.launcher.gesture.GestureAction
import com.supernova.launcher.gesture.GestureBinding
import com.supernova.launcher.gesture.GestureDefaults
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class GestureHintsTest {

    private val all = GestureHint.entries.toList()

    @Test
    fun noTipInTheFirstReturnsHome() {
        (1 until GestureHints.FIRST_AT).forEach { assertNull(GestureHints.due(it, emptySet(), all)) }
        assertEquals(GestureHint.DRAWER, GestureHints.due(GestureHints.FIRST_AT, emptySet(), all))
    }

    @Test
    fun tipsAreSpacedOutAndToldOnce() {
        val next = GestureHints.FIRST_AT + GestureHints.EVERY
        assertNull(GestureHints.due(next - 1, setOf("DRAWER"), all))
        assertEquals(GestureHint.NOTIFICATIONS, GestureHints.due(next, setOf("DRAWER"), all))
        assertNull(GestureHints.due(next, all.map { it.name }.toSet(), all))
    }

    @Test
    fun onlyTipsForGesturesBoundAsTheySay() {
        assertEquals(all, GestureHints.offered(GestureDefaults.bindings, feedOn = true))
        val moved = GestureDefaults.bindings + (Gesture.SWIPE_UP to GestureBinding(GestureAction.OPEN_SEARCH))
        assertEquals(listOf(GestureHint.NOTIFICATIONS), GestureHints.offered(moved, feedOn = false))
    }

    @Test
    fun aGestureUsedNeedsNoTip() {
        assertEquals(GestureHint.DRAWER, GestureHints.madeNeedless(Gesture.SWIPE_UP))
        assertNull(GestureHints.madeNeedless(Gesture.PINCH_IN))
    }
}
