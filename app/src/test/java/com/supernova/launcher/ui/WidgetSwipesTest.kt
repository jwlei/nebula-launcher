package com.supernova.launcher.ui

import com.supernova.launcher.modes.HomePieces.Claims
import kotlin.test.Test
import kotlin.test.assertEquals

class WidgetSwipesTest {

    private fun kept(scrolls: Boolean, stack: Claims = Claims()): Set<String> {
        val claims = WidgetSwipes.kept(scrolls, stack)
        return setOfNotNull(
            "up".takeIf { claims.up }, "down".takeIf { claims.down }, "sideways".takeIf { claims.sideways }
        )
    }

    // The report: Swipe right did nothing over a calendar list on the first page.
    @Test
    fun aWidgetThatScrollsUpAndDownLeavesTheSidewaysSwipes() {
        assertEquals(setOf("up", "down"), kept(scrolls = true))
    }

    @Test
    fun aWidgetThatDoesNotScrollKeepsNone() {
        assertEquals(emptySet(), kept(scrolls = false))
    }

    @Test
    fun aStackKeepsTheSwipesThatTurnIt() {
        assertEquals(setOf("sideways"), kept(scrolls = false, stack = Claims(sideways = true)))
        assertEquals(setOf("up", "down"), kept(scrolls = false, stack = Claims(up = true, down = true)))
    }

    @Test
    fun aListInAStackThatTurnsSidewaysKeepsThemAll() {
        assertEquals(setOf("up", "down", "sideways"), kept(scrolls = true, stack = Claims(sideways = true)))
    }
}
