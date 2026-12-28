package com.supernova.launcher.data

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

// Nebula: an enlarged icon's art is asked for at the density its size needs.
class IconDensityTest {

    @Test
    fun anIconAtItsOwnSizeTakesTheScreensArt() = assertNull(IconDensity.forScale(420, 1f))

    @Test
    fun aLargerOneTakesTheNextDensityThatCoversIt() {
        assertEquals(480, IconDensity.forScale(420, 1.1f))
        assertEquals(640, IconDensity.forScale(420, 1.25f))
        assertEquals(480, IconDensity.forScale(320, 1.4f))
    }

    @Test
    fun pastTheDensestItTakesTheDensest() = assertEquals(640, IconDensity.forScale(420, 6f))

    @Test
    fun aScreenAsDenseAsTheDensestHasNothingSharperToAskFor() = assertNull(IconDensity.forScale(640, 3f))
}
