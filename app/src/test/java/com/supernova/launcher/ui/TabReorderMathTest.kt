package com.supernova.launcher.ui

import com.supernova.launcher.data.AllTab
import com.supernova.launcher.data.DrawerGroup
import org.junit.Assert.assertEquals
import org.junit.Test

// A held drawer tab moved along the bar: which tabs can be, how far one goes
// and whose place it takes, left to right and mirrored, and the order it leaves.
class TabReorderMathTest {

    // Three 100-wide tabs, from 0 to 300 on screen. Mirrored, tab 0 is on
    // the right.
    private val lefts = listOf(0, 100, 200)
    private val rights = listOf(100, 200, 300)
    private val mirroredLefts = listOf(200, 100, 0)
    private val mirroredRights = listOf(300, 200, 100)

    private fun assertStep(offset: Float, target: Int, step: TabReorderMath.Step) {
        assertEquals(offset, step.offset, DELTA)
        assertEquals(target, step.target)
    }

    @Test
    fun leftToRightMovesAlongAndStopsAtTheLastTab() {
        assertStep(60f, 1, TabReorderMath.step(lefts, rights, 0, 60f, rtl = false))
        assertStep(200f, 2, TabReorderMath.step(lefts, rights, 0, 900f, rtl = false))
        assertStep(0f, 0, TabReorderMath.step(lefts, rights, 0, -50f, rtl = false))
    }

    @Test
    fun rightToLeftMovesTowardTheLeftWithoutCrashing() {
        assertStep(-60f, 1, TabReorderMath.step(mirroredLefts, mirroredRights, 0, -60f, rtl = true))
        assertStep(-200f, 2, TabReorderMath.step(mirroredLefts, mirroredRights, 0, -900f, rtl = true))
        assertStep(0f, 0, TabReorderMath.step(mirroredLefts, mirroredRights, 0, 50f, rtl = true))
    }

    @Test
    fun rightToLeftLastTabMovesBackToTheStart() {
        assertStep(200f, 0, TabReorderMath.step(mirroredLefts, mirroredRights, 2, 900f, rtl = true))
    }

    @Test
    fun aBarReadInTheWrongDirectionStillDoesNotCrash() {
        // A mirrored bar taken for a left-to-right one: the held tab stays put.
        val step = TabReorderMath.step(mirroredLefts, mirroredRights, 0, 60f, rtl = false)
        assertEquals(0f, step.offset, DELTA)
    }

    @Test
    fun allAndTheGroupTabsCanBeMovedAndWorkAndPrivateCannot() {
        val games = DrawerGroup("Games", emptySet(), id = "g1")
        val social = DrawerGroup("Social", emptySet(), id = "g2")
        // As DrawerController tags them: All's tag is null, Work's and
        // Private's are objects of their own.
        val bar = listOf(games, null, social, Any(), Any())

        assertEquals(listOf("g1", AllTab.ID, "g2", null, null), bar.map(TabReorderMath::idOf))
    }

    @Test
    fun aDropPutsTheHeldTabInTheTargetsPlace() {
        val bar = listOf(AllTab.ID, "games", "social")

        assertEquals(listOf("games", "social", AllTab.ID), TabReorderMath.moved(bar, from = 0, target = 2))
        assertEquals(listOf("games", AllTab.ID, "social"), TabReorderMath.moved(bar, from = 0, target = 1))
        assertEquals(listOf("social", AllTab.ID, "games"), TabReorderMath.moved(bar, from = 2, target = 0))
    }

    // What the drop reports is what the bar is built from again: All where it
    // was let go.
    @Test
    fun theOrderOfADropPutsAllWhereItWasLetGo() {
        val dropped = TabReorderMath.moved(listOf(AllTab.ID, "games", "social"), from = 0, target = 1)
        val all = AllTab().withOrder(dropped)

        assertEquals(1, all.placeAmong(AllTab.groupsIn(dropped)))
    }

    private companion object {
        const val DELTA = 0.001f
    }
}
