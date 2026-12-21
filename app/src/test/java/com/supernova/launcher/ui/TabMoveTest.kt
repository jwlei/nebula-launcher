package com.supernova.launcher.ui

import org.junit.Assert.assertEquals
import org.junit.Test

// An app moved between drawer tabs leaves the group tab it was in and joins
// the one it went to; All is no group, so it takes or gives nothing.
class TabMoveTest {

    @Test
    fun aMoveBetweenGroupTabsLeavesOneAndJoinsTheOther() {
        assertEquals(mapOf("games" to false, "travel" to true), TabMove.moves("games", "travel"))
    }

    @Test
    fun fromAllItOnlyJoins() {
        assertEquals(mapOf("travel" to true), TabMove.moves(null, "travel"))
    }

    @Test
    fun toAllItOnlyLeaves() {
        assertEquals(mapOf("games" to false), TabMove.moves("games", null))
    }

    @Test
    fun stayingPutChangesNothing() {
        assertEquals(emptyMap<String, Boolean>(), TabMove.moves("games", "games"))
        assertEquals(emptyMap<String, Boolean>(), TabMove.moves(null, null))
    }
}
