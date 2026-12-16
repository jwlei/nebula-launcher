package com.supernova.launcher.ui.backdrop

import org.junit.Assert.assertArrayEquals
import org.junit.Test

// Nebula: a blurred surface's shape, its corners grown by a fade's outset,
// made into one kept array on every frame (RoundCorners).
class RoundCornersTest {

    @Test
    fun oneRadiusGoesToEveryCorner() {
        val into = FloatArray(RoundCorners.COUNT)
        RoundCorners.grow(null, 10f, 2f, into)
        assertArrayEquals(FloatArray(RoundCorners.COUNT) { 12f }, into, 0f)
    }

    @Test
    fun eachCornerGrowsAndASquareOneStaysSquare() {
        val into = FloatArray(RoundCorners.COUNT)
        RoundCorners.grow(floatArrayOf(4f, 4f, 0f, 0f, 8f, 8f, 0f, 0f), 99f, 3f, into)
        assertArrayEquals(floatArrayOf(7f, 7f, 0f, 0f, 11f, 11f, 0f, 0f), into, 0f)
    }

    @Test
    fun theKeptArrayIsWrittenOverWhole() {
        val into = FloatArray(RoundCorners.COUNT) { -1f }
        RoundCorners.grow(null, 0f, 5f, into)
        assertArrayEquals(FloatArray(RoundCorners.COUNT), into, 0f)
    }
}
