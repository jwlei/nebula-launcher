package com.supernova.launcher.ui.settings.preview

import com.supernova.launcher.data.WidgetUnits
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WidgetGridSampleTest {

    @Test
    fun wholeCellsPutTheSampleOnTheLines() {
        val span = WidgetGridSample.place(cols = 5, steps = WidgetUnits.Steps(1, 1))
        assertEquals(WidgetGridSample.Span(left = 0f, top = 0f, width = 3f, height = 2f), span)
    }

    @Test
    fun finerStepsMoveTheSampleBetweenTheLines() {
        val whole = WidgetGridSample.place(cols = 8, steps = WidgetUnits.Steps(1, 1))
        val eighths = WidgetGridSample.place(cols = 8, steps = WidgetUnits.Steps(8, 8))
        assertNotEquals(whole, eighths)
        assertEquals(3f / 8, eighths.left)
    }

    // Tall cells: a step down that differs from the step across.
    @Test
    fun eachAxisSnapsToItsOwnStep() {
        val span = WidgetGridSample.place(cols = 4, steps = WidgetUnits.Steps(2, 4))
        assertEquals(0.5f, span.left)
        assertEquals(0.5f, span.top)
    }

    @Test
    fun theSampleStaysOnTheShownRowsAndColumns() {
        listOf(1, 2, 3, 4, 6, 8).forEach { level ->
            listOf(3, 5, 8).forEach { cols ->
                val span = WidgetGridSample.place(cols, WidgetUnits.Steps(level, level))
                assertTrue(span.left >= 0f && span.left + span.width <= cols)
                assertTrue(span.top >= 0f && span.top + span.height <= WidgetGridSample.ROWS)
            }
        }
    }
}
