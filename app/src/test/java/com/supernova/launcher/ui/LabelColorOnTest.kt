package com.supernova.launcher.ui

import kotlin.test.Test
import kotlin.test.assertEquals

// Nebula: one rule for an app label's colour on any surface (the drawer, its
// dock, search's tiles): the surface's text, a Label color over it, and a
// text colour the surface's style picked over both.
class LabelColorOnTest {

    private val surfaceText = 0xFF101014.toInt()

    @Test
    fun withNoLabelColorTheLabelTakesTheSurfacesText() {
        assertEquals(surfaceText, labelColorOn(surfaceText, textPicked = false, labelColor = ""))
    }

    @Test
    fun aTextColourTheSurfacesStylePickedWinsOverTheLabelColor() {
        assertEquals(surfaceText, labelColorOn(surfaceText, textPicked = true, labelColor = "#FFFF0000"))
    }
}
