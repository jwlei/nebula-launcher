package com.supernova.launcher.ui

import androidx.recyclerview.widget.RecyclerView.SCROLL_STATE_DRAGGING
import androidx.recyclerview.widget.RecyclerView.SCROLL_STATE_IDLE
import androidx.recyclerview.widget.RecyclerView.SCROLL_STATE_SETTLING
import org.junit.Assert.assertEquals
import org.junit.Test

class PageLandingTest {

    private fun letGo(vararg states: Int) = PageLanding.Release().let { release -> states.map(release::onState) }

    @Test
    fun aSlowReleaseIsWhereAFingerLeftThePages() {
        assertEquals(listOf(false, true), letGo(SCROLL_STATE_DRAGGING, SCROLL_STATE_IDLE))
    }

    @Test
    fun theEndOfASettleIsNot() {
        assertEquals(
            listOf(false, false, false),
            letGo(SCROLL_STATE_DRAGGING, SCROLL_STATE_SETTLING, SCROLL_STATE_IDLE)
        )
        assertEquals(listOf(false, false), letGo(SCROLL_STATE_SETTLING, SCROLL_STATE_IDLE))
    }

    @Test
    fun eachReleaseCountsOnce() {
        assertEquals(listOf(false, true, false), letGo(SCROLL_STATE_DRAGGING, SCROLL_STATE_IDLE, SCROLL_STATE_IDLE))
    }
}
