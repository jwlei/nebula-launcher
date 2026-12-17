package com.supernova.launcher.ui

import kotlin.test.Test
import kotlin.test.assertEquals

// A widget laid out at its home-grid size, shrunk into the picker's box.
class WidgetPreviewFitTest {

    @Test
    fun shrinksByTheTighterSideSoTheShapeHolds() {
        // 1000x500 into 200x200: the width decides.
        assertEquals(0.2f, WidgetPreviews.fitScale(1000, 500, 200, 200))
        // 400x800 into 200x200: the height decides.
        assertEquals(0.25f, WidgetPreviews.fitScale(400, 800, 200, 200))
    }

    @Test
    fun neverGrows() {
        assertEquals(1f, WidgetPreviews.fitScale(100, 50, 400, 400))
    }

    @Test
    fun noSizeLeavesItAlone() {
        assertEquals(1f, WidgetPreviews.fitScale(0, 50, 200, 200))
    }
}
