package com.supernova.launcher.ui.settings.color

import kotlin.test.Test
import kotlin.test.assertEquals

class PlaneStepTest {

    @Test
    fun saturationStepsMoveOnlySaturation() {
        assertEquals(0.6f, PlaneStep.MORE_SATURATED.saturation(0.5f), DELTA)
        assertEquals(0.5f, PlaneStep.MORE_SATURATED.brightness(0.5f), DELTA)
        assertEquals(0.4f, PlaneStep.LESS_SATURATED.saturation(0.5f), DELTA)
    }

    @Test
    fun brightnessStepsMoveOnlyBrightness() {
        assertEquals(0.6f, PlaneStep.BRIGHTER.brightness(0.5f), DELTA)
        assertEquals(0.5f, PlaneStep.BRIGHTER.saturation(0.5f), DELTA)
        assertEquals(0.4f, PlaneStep.DARKER.brightness(0.5f), DELTA)
    }

    @Test
    fun aStepStopsAtTheSquaresEdge() {
        assertEquals(1f, PlaneStep.MORE_SATURATED.saturation(0.95f))
        assertEquals(0f, PlaneStep.DARKER.brightness(0.05f))
    }

    private companion object {
        const val DELTA = 1e-4f
    }
}
