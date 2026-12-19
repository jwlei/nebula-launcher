package com.supernova.launcher.ui

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ListMoveActionsTest {

    private val keys = listOf("a", "b", "c")

    // A place over either way, the others closing up behind it.
    @Test
    fun aKeyMovesOnePlace() {
        assertEquals(listOf("b", "a", "c"), ListMoveActions.moved(keys, "a", 1))
        assertEquals(listOf("a", "c", "b"), ListMoveActions.moved(keys, "c", -1))
    }

    // Past either end, or for a key the list doesn't hold, there is no move.
    @Test
    fun noMovePastTheEndsOrForAnUnknownKey() {
        assertNull(ListMoveActions.moved(keys, "a", -1))
        assertNull(ListMoveActions.moved(keys, "c", 1))
        assertNull(ListMoveActions.moved(keys, "x", 1))
        assertNull(ListMoveActions.moved(keys, "b", 0))
    }
}
