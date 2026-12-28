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
}
