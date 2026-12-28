package com.supernova.launcher.ui

import kotlin.test.Test
import kotlin.test.assertEquals

// Two tabs with their middles at 100 and 300, and a line 24 long.
class TabLineTest {

    private fun ends(at: Float, from: Float = 100f, to: Float = 300f) = TabLine.ends(from, to, at, width = 24f)

    @Test
    fun atRestItIsUnderTheMiddleOfItsTab() {
        assertEquals(88f to 112f, ends(0f))
        assertEquals(288f to 312f, ends(1f))
    }

    @Test
    fun itReachesOverFirstAndThenLetsGo() {
        assertEquals(88f to 212f, ends(0.25f))
        assertEquals(88f to 312f, ends(0.5f))
        assertEquals(188f to 312f, ends(0.75f))
    }

    // To the tab before, which is on the right in a right-to-left language.
    @Test
    fun theOtherWayItIsTheSameMirrored() {
        assertEquals(288f to 312f, ends(0f, from = 300f, to = 100f))
        assertEquals(188f to 312f, ends(0.25f, from = 300f, to = 100f))
        assertEquals(88f to 312f, ends(0.5f, from = 300f, to = 100f))
    }

    @Test
    fun itNeverGoesPastEitherTab() {
        assertEquals(ends(0f), ends(-0.2f))
        assertEquals(ends(1f), ends(1.2f))
    }

    // Four tabs in the drawer's bar.
    private val middles = listOf(50f, 150f, 250f, 400f)

    private fun endsAt(point: Float, stood: Int, selected: Int) =
        TabLine.endsAt(point, middles, stood, selected, width = 24f)

    @Test
    fun underAFingerItReachesForTheNeighbour() {
        assertEquals(138f to 162f, endsAt(150f, stood = 1, selected = 1))
        assertEquals(138f to 262f, endsAt(200f, stood = 1, selected = 1))
        assertEquals(38f to 162f, endsAt(100f, stood = 1, selected = 1))
        assertEquals(238f to 262f, endsAt(250f, stood = 1, selected = 1))
    }

    @Test
    fun toATabTappedItReachesPastThoseBetween() {
        assertEquals(38f to 412f, endsAt(225f, stood = 0, selected = 3))
        assertEquals(388f to 412f, endsAt(400f, stood = 0, selected = 3))
    }

    @Test
    fun withNoTabToReachForItIsWhereItIsPut() {
        assertEquals(8f to 32f, TabLine.endsAt(20f, listOf(50f), stood = -1, selected = 0, width = 24f))
        assertEquals(-12f to 12f, TabLine.endsAt(0f, emptyList(), stood = -1, selected = -1, width = 24f))
    }
}
