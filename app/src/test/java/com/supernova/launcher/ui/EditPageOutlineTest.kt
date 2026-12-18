package com.supernova.launcher.ui

import org.junit.Assert.assertEquals
import org.junit.Test

// Nebula: the line around the home page in edit mode (EditPageOutline) is drawn
// on the shrunk page, so its width is worked out for the page's scale.
class EditPageOutlineTest {

    @Test
    fun aLineOnAPageAtHalfSizeIsDrawnTwiceAsWide() {
        assertEquals(8, EditPageOutline.onScreen(px = 4f, scale = 0.5f))
    }

    @Test
    fun aLineOnAPageAtFullSizeKeepsItsWidth() {
        assertEquals(4, EditPageOutline.onScreen(px = 4f, scale = 1f))
    }

    // A hairline on a low-density screen would round to nothing.
    @Test
    fun aLineIsNeverThinnerThanOnePixel() {
        assertEquals(1, EditPageOutline.onScreen(px = 0.3f, scale = 1f))
    }

    // The page has not been measured yet: a scale of nothing draws no page, and must not divide by it.
    @Test
    fun aScaleOfNothingStillGivesAWidth() {
        assertEquals(40, EditPageOutline.onScreen(px = 4f, scale = 0f))
    }
}
